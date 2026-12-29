package dev.eotp.core.machine.hybrid;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEFluidKey;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.compat.aurora.AuroraKeys;
import dev.eotp.core.compat.emberae.EmberAmounts;
import dev.eotp.core.compat.emberae.EmberKey;
import dev.eotp.core.storage.EUKey;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.neoforged.fml.ModList;
import thaumicenergistics_ce.integration.ae2.AEssentiaKey;

/** Closed list of resources the ME provider may supply. Items and fluids never enter this path. */
public record HybridCost(Kind kind, Optional<ResourceLocation> id, long amount) {
    public enum Kind implements StringRepresentable {
        FE, SI_EU, MI_EU, EMBER, MANA, ASPECT, SOURCE, LUMEN, BREATH;

        @Override public String getSerializedName() { return name().toLowerCase(Locale.ROOT); }
        public boolean energyBar() { return barColor() >= 0; }
        public int barColor() { return switch (this) {
            case FE -> 0xc42a30;
            case SI_EU -> 0x278ed5;
            case MI_EU -> 0xdb1722;
            case EMBER -> 0xe67325;
            case MANA -> 0x0fc9dd;
            default -> -1;
        }; }
    }

    public static final Codec<HybridCost> CODEC = RecordCodecBuilder.<HybridCost>create(i -> i.group(
            StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(HybridCost::kind),
            ResourceLocation.CODEC.optionalFieldOf("id").forGetter(HybridCost::id),
            Codec.LONG.fieldOf("amount").forGetter(HybridCost::amount)
    ).apply(i, HybridCost::new)).validate(HybridCost::validate);

    private DataResult<HybridCost> validate() {
        if (amount<=0) return DataResult.error(() -> "Cost must be positive");
        if (kind.energyBar() == id.isPresent())
            return DataResult.error(() -> kind.getSerializedName() + (id.isPresent() ? " does not use id" : " needs an id"));
        if (kind == Kind.EMBER && amount > Long.MAX_VALUE / EmberAmounts.UNITS_PER_EMBER)
            return DataResult.error(() -> "Ember amount too large");
        if (kind == Kind.ASPECT && amount > Integer.MAX_VALUE / 2)
            return DataResult.error(() -> "Aspect amount too large");
        return DataResult.success(this);
    }

    /** Recipe and JEI numbers use whole Ember. Only the AE key uses thousandths. */
    public long units(long count) {
        return kind == Kind.EMBER ? Math.multiplyExact(count, EmberAmounts.UNITS_PER_EMBER) : count;
    }

    String displayDue(long units) {
        return kind==Kind.EMBER ? java.math.BigDecimal.valueOf(units,3).stripTrailingZeros().toPlainString()
                : Long.toString(units)+(kind==Kind.BREATH ? " mB" : "");
    }

    public AEKey key() {
        ResourceLocation name = id.orElse(null);
        return switch (kind) {
            case SI_EU -> EUKey.SI;
            case MI_EU -> EUKey.MI;
            case FE -> installed("appflux") ? OptionalKeys.fe() : null;
            case EMBER -> installed("embers") ? EmberKey.INSTANCE : null;
            case MANA -> installed("appliedbotanicalmachinery") ? OptionalKeys.mana() : null;
            case ASPECT -> AEssentiaKey.of(name);
            case SOURCE -> installed("arseng") ? OptionalKeys.source(name) : null;
            case LUMEN -> installed("appliedas") && installed("astralsorcery") ? OptionalKeys.lumen(name) : null;
            case BREATH -> installed("iceandfire") ? OptionalKeys.breath(name) : null;
        };
    }

    static boolean permitted(AEKey key) {
        return key != null && !(key instanceof AEItemKey) && !(key instanceof AEFluidKey);
    }

    private static boolean installed(String id) {
        return ModList.get() != null && ModList.get().isLoaded(id);
    }

    private static final class OptionalKeys {
        static AEKey fe() {
            return com.glodblock.github.appflux.common.me.key.FluxKey.of(
                    com.glodblock.github.appflux.common.me.key.type.EnergyType.FE);
        }
        static AEKey mana() { return appliedbotanicalmachinery.ae2.ManaKey.KEY; }
        static AEKey source(ResourceLocation name) { return AuroraKeys.byId(name); }
        static AEKey lumen(ResourceLocation name) {
            var registry = hellfirepvp.astralsorcery.common.lib.RegistriesAS.REGISTRY_LUMEN;
            return registry.containsKey(name) ? com.appliedastralsorcery.lumen.LumenKey.of(registry.get(name)) : null;
        }
        static AEKey breath(ResourceLocation name) {
            for (var breath : com.iafenvoy.iceandfire.compat.dragonlink.BreathKey.all())
                if (breath.getId().equals(name)) return breath;
            return null;
        }
    }
}
