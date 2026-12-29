package dev.eotp.core.compat.edenring;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dimension check before either native downward block scan, on both logical sides. */
@Pseudo
@Mixin(targets = "paulevs.edenring.world.GravityController", remap = false)
public abstract class GravityDimensionMixin {
    @Unique
    private static final ResourceLocation eotp$edenDimension =
            ResourceLocation.fromNamespaceAndPath("edenring", "edenring");

    @Inject(method = {"getGraviliteMultiplier", "getCompressorMultiplier"},
            at = @At("HEAD"), cancellable = true)
    private static void eotp$onlyEden(Entity entity, CallbackInfoReturnable<Double> cir) {
        if (!eotp$edenDimension.equals(entity.level().dimension().location())) {
            cir.setReturnValue(1.0D);
        }
    }
}
