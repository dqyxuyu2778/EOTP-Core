package dev.eotp.core.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

public final class AurorianPortalRule {
    private static final ResourceLocation DIMENSION = ResourceLocation.fromNamespaceAndPath("theaurorian", "the_aurorian");

    private AurorianPortalRule() {}

    public static boolean isReturnSide(Level level) {
        return level.dimension().location().equals(DIMENSION);
    }
}
