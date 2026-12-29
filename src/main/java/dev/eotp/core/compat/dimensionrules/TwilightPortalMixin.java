package dev.eotp.core.compat.dimensionrules;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "twilightforest.block.TFPortalBlock", remap = false)
abstract class TwilightPortalMixin {
    @Unique private static final ResourceLocation eotp$forest = ResourceLocation.fromNamespaceAndPath("twilightforest", "twilight_forest");

    @Inject(method = "tryToCreatePortal", at = @At("HEAD"), cancellable = true)
    private void eotp$blockEntranceCreation(Level level, BlockPos pos, ItemEntity catalyst, Player player,
                                             CallbackInfoReturnable<Boolean> cir) {
        if (!level.dimension().location().equals(eotp$forest)) cir.setReturnValue(false);
    }

    @Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
    private void eotp$blockEntranceContact(BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci) {
        if (!level.dimension().location().equals(eotp$forest)) ci.cancel();
    }
}
