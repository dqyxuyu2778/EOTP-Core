package dev.eotp.core.optical.mixin.link;

import dev.eotp.core.optical.BeamRoutes;
import com.llamalad7.mixinextras.injector.wrapoperation.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity;
import net.minecraft.core.Vec3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value=GenericOpticalSourceBlockEntity.class, remap=false)
public abstract class BeamRouteMixin {
    @WrapOperation(method="propagate", at=@At(value="INVOKE",
            target="Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState eotp$stopAtUnloadedChunk(Level level, BlockPos pos, Operation<BlockState> original) {
        if (BeamRoutes.isRelay(this) && !level.hasChunkAt(pos))
            return Blocks.BARRIER.defaultBlockState();
        return original.call(level,pos);
    }

    // The native tracer returns false when a body intercepted the ray before the endpoint.
    @Inject(method="addSection",at=@At("RETURN"))
    private void eotp$acceptSection(Vec3i from, Vec3i to, BeamProperties beam, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) BeamRoutes.arrive(((GenericOpticalSourceBlockEntity)(Object)this).getLevel(),to,beam);
    }
}
