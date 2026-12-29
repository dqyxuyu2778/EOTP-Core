package dev.eotp.core.compat.dimensionrules;

import dev.eotp.core.compat.AurorianPortalRule;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "shiroroku.theaurorian.Blocks.AurorianPortalFrame", remap = false)
abstract class AurorianFrameMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void eotp$blockEntranceIgnition(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                             Player player, InteractionHand hand, BlockHitResult hit,
                                             CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (!AurorianPortalRule.isReturnSide(level)) cir.setReturnValue(ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION);
    }
}
