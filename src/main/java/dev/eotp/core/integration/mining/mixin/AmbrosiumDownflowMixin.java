package dev.eotp.core.integration.mining.mixin;

import dev.eotp.core.integration.mining.base.AmbrosiumCooling;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FlowingFluid.class)
abstract class AmbrosiumDownflowMixin {
    @Inject(method = "spreadTo", at = @At("HEAD"), cancellable = true)
    private void eotp$coolFallingAmbrosium(LevelAccessor world, BlockPos pos, BlockState target,
                                          Direction direction, FluidState incoming, CallbackInfo ci) {
        if (direction == Direction.DOWN && world instanceof Level level
                && AmbrosiumCooling.coolBelow(level, pos, target, incoming)) ci.cancel();
    }
}
