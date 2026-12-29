package dev.eotp.core.storage;

import appeng.api.behaviors.ExternalStorageStrategy;
import appeng.api.behaviors.GenericSlotCapacities;
import appeng.api.behaviors.StackExportStrategy;
import appeng.api.behaviors.StackImportStrategy;
import appeng.api.behaviors.StackTransferContext;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.MEStorage;
import appeng.api.storage.StorageHelper;
import com.google.common.util.concurrent.RateLimiter;
import com.miophas.singularity_iteration.core.api.energy.storage.EUApi;
import com.miophas.singularity_iteration.core.api.energy.storage.IEUEnergyStorage;
import com.mojang.logging.LogUtils;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;

import static appeng.api.config.Actionable.MODULATE;
import static appeng.api.config.Actionable.SIMULATE;

/** One AE key type with two isolated native EU capabilities. No FE fallback or exchange ratio. */
public final class EUTransport {
    private static final org.slf4j.Logger LOG = LogUtils.getLogger();
    private static final Map<EUKey, RateLimiter> IMPORT_ERRORS = refundLimiters();
    private static final Map<EUKey, RateLimiter> EXPORT_ERRORS = refundLimiters();

    private EUTransport() {}

    private static Map<EUKey, RateLimiter> refundLimiters() {
        return Map.of(EUKey.SI, RateLimiter.create(1.0 / 30), EUKey.MI, RateLimiter.create(1.0 / 30));
    }

    private static void checkRefund(EUKey key, boolean exporting, long extracted, long inserted, long refunded) {
        long lost = extracted - inserted - Math.clamp(refunded, 0L, extracted - inserted);
        if (lost > 0 && (exporting ? EXPORT_ERRORS : IMPORT_ERRORS).get(key).tryAcquire()) {
            LOG.error("EU {} {}: extracted={}, transferred={}, refunded={}, lost={}",
                    exporting ? "export (AE -> native)" : "import (native -> AE)", key.getId(),
                    extracted, inserted, refunded, lost);
        }
    }

    public static void register() {
        StackImportStrategy.register(EUKeyType.INSTANCE, (l, p, s) -> new Port(l, p, s)::importToGrid);
        StackExportStrategy.register(EUKeyType.INSTANCE, Port::new);
        ExternalStorageStrategy.register(EUKeyType.INSTANCE, (l, p, s) -> {
            var port = new Port(l, p, s);
            return port::wrapper;
        });
        GenericSlotCapacities.register(EUKeyType.INSTANCE, 1_048_576L);
        GenericSlotCapacities.register(BiomeKeyType.INSTANCE, 64L);
    }

    interface Endpoint {
        long stored();
        boolean canExtract();
        long take(long amount, boolean simulate);
        long put(long amount, boolean simulate);
        default long refund(long amount) { return put(amount, false); }
    }

    static Endpoint singularity(IEUEnergyStorage storage) {
        if (storage == null || storage == EUApi.EMPTY) return null;
        // The SI cable compatibility facade may wrap another mod's energy.
        if (storage.getClass().getName().startsWith("com.miophas.singularity_iteration.common.integration.")) return null;
        return new SIEndpoint(storage);
    }

    private record SIEndpoint(IEUEnergyStorage storage) implements Endpoint {
        public long stored() { return storage.getAmount(); }
        public boolean canExtract() { return storage.canExtract(); }
        public long take(long amount, boolean simulate) { return storage.extract(amount, simulate); }
        public long put(long amount, boolean simulate) { return storage.canReceive() ? storage.receive(amount, simulate) : 0; }
        public long refund(long amount) {
            try {
                return storage.generateEnergy(amount, false);
            } catch (UnsupportedOperationException unsupported) {
                // SI's default generateEnergy delegates to the optional setStored. Never retry a credit.
                return 0;
            }
        }
    }

    /** Kept separate so EU cells containing MI data remain readable without MI installed. */
    static final class Modern {
        private static final String FLUX_BRIDGE = "com.glodblock.github.appflux.xmod.mi.MIEnergyCap";

        static java.util.function.Supplier<Endpoint> lookup(ServerLevel level, BlockPos pos, Direction side) {
            var cache = BlockCapabilityCache.create(
                    aztech.modern_industrialization.api.energy.EnergyApi.SIDED, level, pos, side);
            return () -> nativeOnly(cache.getCapability());
        }

        static Endpoint nativeOnly(aztech.modern_industrialization.api.energy.MIEnergyStorage storage) {
            if (storage == null || storage == aztech.modern_industrialization.api.energy.EnergyApi.EMPTY) return null;
            // MI 2.5.x wraps arbitrary FE targets in one of these non-public adapters.
            // Applied Flux separately exposes its FE balance as an MI capability.
            for (Class<?> type = storage.getClass(); type != null; type = type.getSuperclass()) {
                if (type.getName().equals("aztech.modern_industrialization.api.energy.EnergyApi$WrappedExternalStorage")
                        || type.getName().equals(FLUX_BRIDGE)) return null;
            }
            return new MIEndpoint(storage);
        }

        private record MIEndpoint(aztech.modern_industrialization.api.energy.MIEnergyStorage storage) implements Endpoint {
            public long stored() { return storage.getAmount(); }
            public boolean canExtract() { return storage.canExtract(); }
            public long take(long amount, boolean simulate) { return storage.extract(amount, simulate); }
            public long put(long amount, boolean simulate) { return storage.canReceive() ? storage.receive(amount, simulate) : 0; }
        }
    }

    public static final class Port implements StackExportStrategy {
        private final Function<EUKey, Endpoint> lookup;
        private int next;

        public Port(ServerLevel level, BlockPos pos, Direction side) {
            var si = BlockCapabilityCache.create(EUApi.SIDED, level, pos, side);
            var mi = ModList.get().isLoaded("modern_industrialization") ? Modern.lookup(level, pos, side) : null;
            lookup = key -> {
                if (!level.hasChunkAt(pos)) return null;
                if (key == EUKey.SI) return singularity(si.getCapability());
                return key == EUKey.MI && mi != null ? mi.get() : null;
            };
        }

        Port(Function<EUKey, Endpoint> lookup) { this.lookup = lookup; }

        private static long put(Endpoint endpoint, long amount, Actionable mode) {
            if (endpoint == null || amount <= 0) return 0;
            return Math.clamp(endpoint.put(amount, mode == SIMULATE), 0L, amount);
        }

        private static long take(Endpoint endpoint, long amount, Actionable mode) {
            if (endpoint == null || amount <= 0 || !endpoint.canExtract()) return 0;
            return Math.clamp(endpoint.take(amount, mode == SIMULATE), 0L, amount);
        }

        @Override
        public long push(AEKey what, long amount, Actionable mode) {
            return what instanceof EUKey key ? put(lookup.apply(key), amount, mode) : 0;
        }

        @Override
        public long transfer(StackTransferContext context, AEKey what, long amount) {
            if (!(what instanceof EUKey key) || !context.isKeyTypeEnabled(EUKeyType.INSTANCE) || amount <= 0) return 0;
            var endpoint = lookup.apply(key);
            if (endpoint == null) return 0;
            var inventory = context.getInternalStorage().getInventory();
            var source = context.getActionSource();
            long available = StorageHelper.poweredExtraction(context.getEnergySource(), inventory, key, amount, source, SIMULATE);
            long accepted = put(endpoint, available, SIMULATE);
            if (accepted <= 0) return 0;
            long extracted = StorageHelper.poweredExtraction(context.getEnergySource(), inventory, key, accepted, source, MODULATE);
            long inserted = put(endpoint, extracted, MODULATE);
            if (inserted < extracted) {
                long refunded = inventory.insert(key, extracted - inserted, MODULATE, source);
                checkRefund(key, true, extracted, inserted, refunded);
            }
            return inserted;
        }

        public boolean importToGrid(StackTransferContext context) {
            if (!context.isKeyTypeEnabled(EUKeyType.INSTANCE)) return false;
            int size = EUKey.VALUES.size();
            int start = next;
            boolean moved = false;
            for (int i = 0; i < size && context.getOperationsRemaining() > 0; i++) {
                int index = (start + i) % size;
                EUKey key = EUKey.VALUES.get(index);
                if (context.isInFilter(key) == context.isInverted()) continue;
                var endpoint = lookup.apply(key);
                long perOp = key.getAmountPerOperation();
                long available = take(endpoint, context.getOperationsRemaining() * perOp, SIMULATE);
                if (available <= 0) continue;
                var inventory = context.getInternalStorage().getInventory();
                var source = context.getActionSource();
                long accepted = Math.clamp(inventory.insert(key, available, SIMULATE, source), 0L, available);
                long extracted = take(endpoint, accepted, MODULATE);
                if (extracted <= 0) continue;
                long inserted = Math.clamp(inventory.insert(key, extracted, MODULATE, source), 0L, extracted);
                if (inserted < extracted) {
                    long refunded = endpoint.refund(extracted - inserted);
                    checkRefund(key, false, extracted, inserted, refunded);
                }
                if (inserted > 0) {
                    context.reduceOperationsRemaining(Math.ceilDiv(inserted, perOp));
                    next = (index + 1) % size;
                    moved = true;
                }
            }
            return moved;
        }

        public MEStorage wrapper(boolean extractableOnly, Runnable changed) {
            if (EUKey.VALUES.stream().noneMatch(k -> lookup.apply(k) != null)) return null;
            return new MEStorage() {
                @Override public Component getDescription() { return EUKeyType.INSTANCE.getDescription(); }
                @Override public long insert(AEKey what, long amount, Actionable mode, IActionSource source) {
                    long n = push(what, amount, mode);
                    if (n > 0 && mode == MODULATE) changed.run();
                    return n;
                }
                @Override public long extract(AEKey what, long amount, Actionable mode, IActionSource source) {
                    long n = what instanceof EUKey key ? take(lookup.apply(key), amount, mode) : 0;
                    if (n > 0 && mode == MODULATE) changed.run();
                    return n;
                }
                @Override public void getAvailableStacks(KeyCounter out) {
                    for (var key : EUKey.VALUES) {
                        var endpoint = lookup.apply(key);
                        if (endpoint == null || extractableOnly && !endpoint.canExtract()) continue;
                        long amount = endpoint.stored();
                        if (amount > 0) out.add(key, amount);
                    }
                }
            };
        }
    }
}
