package dev.eotp.core.compat.laserio;

import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaAccess;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaStorage;
import dev.eotp.core.compat.aurora.SourceNetworkIdentity;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.aurora.SpecialSourcePort;
import dev.eotp.core.compat.laserio.mixin.LumenContentsAccessor;
import hellfirepvp.astralsorcery.common.lib.LumenAS;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.lumen.ILumenHandler;
import hellfirepvp.astralsorcery.common.lumen.Lumen;
import hellfirepvp.astralsorcery.common.lumen.LumenStack;
import hellfirepvp.astralsorcery.common.lumen.capability.LumenHandlerView;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

/** Single server tick, sided block access. Instances must not be cached between dispatches. */
public final class LaserEndpoints {
    private LaserEndpoints() {}

    public enum Family {
        SOURCE("ars_nouveau"), ESSENTIA("thaumaturge"), LUMEN("astralsorcery");
        final String mod;
        Family(String mod) { this.mod = mod; }
        boolean present() { return ModList.get().isLoaded(mod); }
    }

    public interface Port {
        /** Different faces or positions may expose the same live inventory. Never cache the identity. */
        default boolean sameInventory(Port other) { return this == other; }
        List<ResourceLocation> keys();
        int available(ResourceLocation key, int max);
        int capacity(ResourceLocation key, int max);
        /** Returns actual delivery. The caller must persist any non-refundable remainder on the sending card. */
        int transferTo(Port target, ResourceLocation key, int max, IntConsumer pending);
        /** Re-submit existing in-flight stock. Subtract only the returned amount from that stock. */
        int deliver(ResourceLocation key, int max);
    }

    public static List<ResourceLocation> types(HolderLookup.Provider registries, Family family) {
        if (family == null || !family.present()) return List.of();
        return switch (family) {
            case SOURCE -> Source.types();
            case ESSENTIA -> Essentia.types(registries);
            case LUMEN -> Lumina.types();
        };
    }

    /** Native node connection rendering. No stock checks or transfers on the client. */
    public static boolean visible(Level level, BlockPos machinePos, Direction machineSide, Family family) {
        if (level == null || machinePos == null || machineSide == null || family == null ||
                !family.present() || !level.isLoaded(machinePos)) return false;
        return switch (family) {
            case SOURCE -> Source.visible(level, machinePos, machineSide);
            case ESSENTIA -> Essentia.visible(level, machinePos, machineSide);
            case LUMEN -> Lumina.visible(level, machinePos, machineSide);
        };
    }

    /** The side is the face of the machine, not the node. Never query an unsided fallback. */
    public static @Nullable Port find(ServerLevel level, BlockPos machinePos, Direction machineSide, Family family) {
        if (level == null || machinePos == null || machineSide == null || family == null ||
                !family.present() || !level.isLoaded(machinePos)) return null;
        BlockPos pos = machinePos.immutable();
        var entity = level.getBlockEntity(pos);
        var site = new Site(level.dimension(), pos, machineSide, () -> level.isLoaded(pos)
                && (entity == null || !entity.isRemoved()) && level.getBlockEntity(pos) == entity);
        return switch (family) {
            case SOURCE -> Source.find(level, site);
            case ESSENTIA -> Essentia.find(level, site);
            case LUMEN -> Lumina.find(level, site);
        };
    }

    record Site(ResourceKey<Level> dimension, BlockPos pos, Direction side, BooleanSupplier valid) {}

    // One dispatch at a time on this thread, including synchronous capability callbacks.
    private static final ThreadLocal<Boolean> BUSY = new ThreadLocal<>();

    static abstract class Endpoint implements Port {
        final Family family;
        final Site site;
        final Object storage;

        Endpoint(Family family, Site site, Object storage) {
            this.family = family;
            this.site = site;
            this.storage = storage;
        }

        abstract void candidates(Set<ResourceLocation> ids);
        abstract int move(ResourceLocation key, int max, boolean insert, boolean simulate);

        @Override public final boolean sameInventory(Port other) {
            if (!(other instanceof Endpoint dest) || family != dest.family ||
                    !site.dimension.equals(dest.site.dimension)) return false;
            if (storage == dest.storage || site.pos.equals(dest.site.pos)) return true;
            if (family != Family.SOURCE || !(storage instanceof SourceNetworkIdentity a) ||
                    !(dest.storage instanceof SourceNetworkIdentity b) ||
                    !site.valid.getAsBoolean() || !dest.site.valid.getAsBoolean()) return false;
            Object network = a.sourceNetworkIdentity();
            return network != null && network == b.sourceNetworkIdentity();
        }

        @Override public final List<ResourceLocation> keys() {
            if (!site.valid.getAsBoolean()) return List.of();
            var ids = new LinkedHashSet<ResourceLocation>();
            candidates(ids);
            ids.removeIf(key -> available(key, 1) == 0);
            return List.copyOf(ids);
        }

        private int checked(ResourceLocation key, int max, boolean insert, boolean simulate) {
            if (key == null || max <= 0 || !site.valid.getAsBoolean()) return 0;
            int amount = move(key, max, insert, simulate);
            if (amount >= 0 && amount <= max) return amount;
            if (simulate) return 0;
            throw new IllegalStateException("Invalid " + family + " capability receipt " + amount + "/" + max);
        }

        @Override public final int available(ResourceLocation key, int max) {
            return checked(key, max, false, true);
        }

        @Override public final int capacity(ResourceLocation key, int max) {
            return checked(key, max, true, true);
        }

        private int accept(ResourceLocation key, int max) {
            return checked(key, capacity(key, max), true, false);
        }

        @Override public final int deliver(ResourceLocation key, int max) {
            if (BUSY.get() != null) return 0;
            BUSY.set(true);
            try {
                return accept(key, max);
            } finally {
                BUSY.remove();
            }
        }

        @Override public final int transferTo(Port target, ResourceLocation key, int max, IntConsumer pending) {
            if (key == null || max <= 0 || pending == null || BUSY.get() != null ||
                    !(target instanceof Endpoint dest) || family != dest.family ||
                    !site.dimension.equals(dest.site.dimension)) return 0;
            BUSY.set(true);
            try {
                if (sameInventory(dest)) return 0;
                int agreed = dest.capacity(key, available(key, max));
                if (agreed == 0 || sameInventory(dest)) return 0;
                int taken = checked(key, agreed, false, false);
                if (taken == 0) return 0;
                int delivered = dest.accept(key, taken);
                int rest = taken - delivered;
                if (rest > 0) {
                    // Never bypass producer/output restrictions or force-set an inventory on rollback.
                    rest -= accept(key, rest);
                    if (rest > 0) pending.accept(rest);
                }
                return delivered;
            } finally {
                BUSY.remove();
            }
        }
    }

    static final class Source extends Endpoint {
        static final ResourceLocation ORDINARY = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "source");
        final ISourceCap cap;
        final @Nullable SpecialSourcePort typed;

        static boolean visible(Level level, BlockPos pos, Direction side) {
            return level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, side) != null;
        }

        static @Nullable Source find(ServerLevel level, Site site) {
            var cap = level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, site.pos, site.side);
            return cap == null ? null : new Source(site, cap);
        }

        Source(Site site, ISourceCap cap) {
            super(Family.SOURCE, site, cap);
            this.cap = cap;
            typed = cap instanceof SpecialSourcePort p ? p : null;
        }

        static List<ResourceLocation> types() {
            var result = new ArrayList<ResourceLocation>();
            result.add(ORDINARY);
            for (var kind : SpecialSource.all()) result.add(kind.id);
            return List.copyOf(result);
        }

        @Override void candidates(Set<ResourceLocation> ids) {
            ids.add(ORDINARY);
            if (typed != null) typed.forEachSpecial((kind, n) -> {
                if (kind != null && n > 0) ids.add(kind.id);
            });
        }

        @Override int move(ResourceLocation key, int max, boolean insert, boolean simulate) {
            if (ORDINARY.equals(key)) return insert ? cap.receiveSource(max, simulate) : cap.extractSource(max, simulate);
            if (typed == null) return 0;
            var kind = SpecialSource.byId(key);
            if (kind == null) return 0;
            return insert ? typed.insertExternal(kind, max, simulate) : typed.extract(kind, max, simulate);
        }
    }

    static final class Essentia extends Endpoint {
        final HolderLookup.RegistryLookup<IAspect> registry;
        final @Nullable IEssentiaConduit conduit;
        final @Nullable IEssentiaStorage store;

        static boolean visible(Level level, BlockPos pos, Direction side) {
            var conduit = EssentiaAccess.conduit(level, pos, side);
            return conduit != null ? conduit.connectsOn(side)
                    : level.getCapability(EssentiaCapabilities.STORAGE, pos, side) != null;
        }

        static @Nullable Essentia find(ServerLevel level, Site site) {
            var registry = level.registryAccess().lookup(IAspect.REGISTRY_KEY).orElse(null);
            if (registry == null) return null;
            var conduit = EssentiaAccess.conduit(level, site.pos, site.side);
            if (conduit != null && !conduit.connectsOn(site.side)) return null;
            var store = level.getCapability(EssentiaCapabilities.STORAGE, site.pos, site.side);
            return conduit == null && store == null ? null : new Essentia(site, registry, conduit, store);
        }

        Essentia(Site site, HolderLookup.RegistryLookup<IAspect> registry,
                @Nullable IEssentiaConduit conduit, @Nullable IEssentiaStorage store) {
            super(Family.ESSENTIA, site, conduit != null ? conduit : store);
            this.registry = registry;
            this.conduit = conduit;
            this.store = store;
        }

        static List<ResourceLocation> types(HolderLookup.Provider registries) {
            return registries.lookup(IAspect.REGISTRY_KEY).stream().flatMap(r -> r.listElementIds())
                    .map(ResourceKey::location).sorted(java.util.Comparator.comparing(ResourceLocation::toString)).toList();
        }

        @Override void candidates(Set<ResourceLocation> ids) {
            if (conduit != null) {
                if (!conduit.connectsOn(site.side) || !conduit.releasesOn(site.side)) return;
                var first = conduit.heldAspect(site.side);
                if (first != null) first.unwrapKey().ifPresent(k -> ids.add(k.location()));
                if (store == null && first != null) {
                    // MMCR multi-aspect reservoirs expose only their leading stock through heldAspect.
                    // Confirm other registered keys by sided simulation, never by reading private contents.
                    registry.listElementIds().forEach(k -> ids.add(k.location()));
                }
            }
            if (store != null) for (var entry : store.contents().entries()) {
                if (entry.amount() > 0) entry.aspect().unwrapKey().ifPresent(k -> ids.add(k.location()));
            }
        }

        @Override int move(ResourceLocation key, int max, boolean insert, boolean simulate) {
            Holder<IAspect> aspect = registry.get(ResourceKey.create(IAspect.REGISTRY_KEY, key)).orElse(null);
            if (aspect == null) return 0;
            Direction side = site.side;
            if (conduit != null) {
                if (!conduit.connectsOn(side)) return 0;
                if (insert) return conduit.receivesOn(side) ? conduit.insert(aspect, max, side, simulate) : 0;
                if (!conduit.releasesOn(side)) return 0;
            } else if (insert) {
                return store.insert(aspect, max, simulate);
            }
            int amount = extract(aspect, max, simulate);
            if (!simulate || amount != 0 || max == 1 || extract(aspect, 1, true) != 1) return amount;
            // Thaumaturge reservoirs are all-or-nothing for extraction. Probe the largest legal sub-batch.
            int lo = 1, hi = max;
            while (hi - lo > 1) {
                int mid = lo + (hi - lo) / 2;
                int result = extract(aspect, mid, true);
                if (result == mid) lo = mid;
                else if (result > 0 && result < mid) return result;
                else hi = mid;
            }
            return lo;
        }

        private int extract(Holder<IAspect> aspect, int max, boolean simulate) {
            return conduit != null ? conduit.extract(aspect, max, site.side, simulate)
                    : store.extract(aspect, max, simulate);
        }
    }

    static final class Lumina extends Endpoint {
        final ILumenHandler handler;

        static boolean visible(Level level, BlockPos pos, Direction side) {
            return level.getCapability(ILumenHandler.BLOCK, pos, side) != null;
        }

        static @Nullable Lumina find(ServerLevel level, Site site) {
            var handler = level.getCapability(ILumenHandler.BLOCK, site.pos, site.side);
            return handler == null ? null : new Lumina(site, handler);
        }

        Lumina(Site site, ILumenHandler handler) {
            super(Family.LUMEN, site, handler);
            this.handler = handler;
        }

        static List<ResourceLocation> types() {
            return RegistriesAS.REGISTRY_LUMEN.keySet().stream().filter(id -> lumen(id) != null).sorted(java.util.Comparator.comparing(ResourceLocation::toString)).toList();
        }

        static @Nullable Lumen lumen(ResourceLocation id) {
            var value = RegistriesAS.REGISTRY_LUMEN.get(id);
            return value == null || value == LumenAS.NONE.get() ||
                    !id.equals(RegistriesAS.REGISTRY_LUMEN.getKey(value)) ? null : value;
        }

        @Override void candidates(Set<ResourceLocation> ids) {
            for (var stack : handler.getContainedLumen()) {
                if (stack.isEmpty()) continue;
                var id = RegistriesAS.REGISTRY_LUMEN.getKey(stack.getLumen());
                if (id != null) ids.add(id);
            }
        }

        @Override int move(ResourceLocation key, int max, boolean insert, boolean simulate) {
            var lumen = lumen(key);
            if (lumen == null) return 0;
            var action = simulate ? ILumenHandler.Action.SIMULATE : ILumenHandler.Action.EXECUTE;
            if (insert) return handler.fill(lumen.stack(max), action);
            // AS 2.0.3.59 shrinks a COPY on drain. Empty copies become NONE, so setLumenStack
            // can remove the wrong key. Only trust the amount actually debited from native views.
            if (!simulate && handler instanceof LumenHandlerView view) return debit(view, lumen, max);
            var stack = handler.drain(lumen, max, action);
            return !stack.isEmpty() && stack.getLumen() == lumen ? stack.getAmount() : 0;
        }

        private static int count(LumenHandlerView view, Lumen kind) {
            return view.getContainedLumen(kind).map(LumenStack::getAmount).orElse(0);
        }

        private static int debit(LumenHandlerView view, Lumen kind, int max) {
            int before = count(view, kind);
            if (before <= 0) return 0;
            var access = view instanceof LumenContentsAccessor a ? a : null;
            var entries = access != null && before <= max ? access.eotp$laserContents().getModifiableLumenStacks() : null;
            LumenStack original = null;
            if (entries != null) for (var entry : entries) {
                if (entry.getLumen() != kind) continue;
                if (original != null || entry.getAmount() != before) return 0;
                original = entry;
            }
            var receipt = view.drain(kind, max, ILumenHandler.Action.EXECUTE);
            if (receipt.isEmpty() || receipt.getLumen() != kind) return 0;
            int after = count(view, kind);
            if (original != null && receipt.getAmount() == before && after == before &&
                    original.getAmount() == before && original.getLumen() == kind) {
                // A corrected upstream view or Core's ResonanceTank already removed this entry.
                // Never clear a multi-type list, touch a replacement, or bypass an extract filter.
                for (int i = 0; i < entries.size(); i++) {
                    if (entries.get(i) != original) continue;
                    entries.remove(i);
                    access.eotp$laserChanged(kind);
                    after = count(view, kind);
                    break;
                }
            }
            return Math.min(receipt.getAmount(), Math.max(0, before - after));
        }
    }
}
