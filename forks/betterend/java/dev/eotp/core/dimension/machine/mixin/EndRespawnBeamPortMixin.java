package dev.eotp.core.dimension.machine.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eotp.core.dimension.end.DragonArena;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.feature.SpikeFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets="net.minecraft.world.level.dimension.end.DragonRespawnAnimation$3")
abstract class EndRespawnBeamPortMixin {
    @ModifyExpressionValue(method="tick", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/level/levelgen/feature/SpikeFeature$EndSpike;getHeight()I"))
    private int eotp$crystalHeight(int height, @Local(argsOnly=true) ServerLevel world, @Local SpikeFeature.EndSpike spike) {
        if (!DragonArena.enabled(world) || spike.getRadius()<2 || spike.getRadius()>5) return height;
        return DragonArena.spikeGround(world,spike.getCenterX(),spike.getCenterZ()) + height - 54;
    }
}
