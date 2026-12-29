package dev.eotp.core.botanical.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eotp.core.botanical.ManaDeviceClient;
import dev.eotp.core.botanical.UnderworldSpreaderBlock;
import net.minecraft.client.resources.model.BakedModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import velrondevs.botania.client.render.block_entity.ManaSpreaderBlockEntityRenderer;
import velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;
import velrondevs.botania.common.block.mana.ManaSpreaderBlock.Variant;

@Mixin(value = ManaSpreaderBlockEntityRenderer.class, remap = false)
abstract class UnderworldRendererMixin {
    // Suppress only Gaia's cycling tint. Rotation, lens, paddings, core and frame stay native.
    @ModifyExpressionValue(method = "render(Lvelrondevs/botania/common/block/block_entity/mana/ManaSpreaderBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at = @At(value = "INVOKE", target = "Lvelrondevs/botania/common/block/block_entity/mana/ManaSpreaderBlockEntity;getVariant()Lvelrondevs/botania/common/block/mana/ManaSpreaderBlock$Variant;"),
            require = 1, allow = 1)
    private Variant eotp$nativeTint(Variant variant, @Local(argsOnly = true) ManaSpreaderBlockEntity tile) {
        return tile.getBlockState().getBlock() instanceof UnderworldSpreaderBlock ? Variant.MANA : variant;
    }

    @Inject(method = "getCoreModel", at = @At("HEAD"), cancellable = true)
    private void eotp$core(ManaSpreaderBlockEntity tile, CallbackInfoReturnable<BakedModel> result) {
        if (tile.getBlockState().getBlock() instanceof UnderworldSpreaderBlock)
            result.setReturnValue(ManaDeviceClient.model(false));
    }

    @Inject(method = "getScaffoldingModel", at = @At("HEAD"), cancellable = true)
    private void eotp$frame(ManaSpreaderBlockEntity tile, CallbackInfoReturnable<BakedModel> result) {
        if (tile.getBlockState().getBlock() instanceof UnderworldSpreaderBlock)
            result.setReturnValue(ManaDeviceClient.model(true));
    }
}
