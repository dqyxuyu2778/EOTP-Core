package dev.eotp.core.compat.dimensionrules;

import dev.eotp.core.compat.AurorianPortalRule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "shiroroku.theaurorian.Blocks.AurorianPortal", remap = false)
abstract class AurorianPortalMixin {
    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void eotp$blockEntranceContact(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!AurorianPortalRule.isReturnSide(level)) ci.cancel();
    }
}
