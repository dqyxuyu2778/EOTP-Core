package dev.eotp.core.compat.laserio;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.compat.laserio.LaserEndpoints.Family;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Quantity is measured in the native units of the family, never FE, mB or items. */
public record CardRule(int quantity, boolean allow, List<ResourceLocation> selection) {
    public static final int LIMIT = 256;
    public static final Codec<CardRule> CODEC = RecordCodecBuilder.create(i -> i.group(
        Codec.intRange(1, 1250).fieldOf("quantity").forGetter(CardRule::quantity),
        Codec.BOOL.fieldOf("allow").forGetter(CardRule::allow),
        ResourceLocation.CODEC.listOf(0, LIMIT).fieldOf("keys").forGetter(CardRule::selection)
    ).apply(i, CardRule::new));

    public CardRule {
        selection = List.copyOf(selection);
    }

    public static CardRule initial(Family family) {
        return new CardRule(base(family), false, List.of());
    }

    static int base(Family family) {
        return switch (family) {
            case SOURCE -> 250;
            case ESSENTIA -> 4;
            case LUMEN -> 50;
        };
    }

    static int max(Family family, int upgrades) {
        return base(family) * (1 + Math.clamp(upgrades, 0, 4));
    }

    static int minimumPeriod(int upgrades) {
        return Math.max(1, 20 - Math.clamp(upgrades, 0, 4) * 5);
    }

    public boolean accepts(ResourceLocation key) {
        return key != null && selection.contains(key) == allow;
    }

    /** Only the delivery path writes this component. It is never accepted from a settings packet. */
    public record Cargo(ResourceLocation key, int units) {
        static final Codec<Cargo> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("key").forGetter(Cargo::key),
            Codec.intRange(1, 1250).fieldOf("units").forGetter(Cargo::units)
        ).apply(i, Cargo::new));
    }
}