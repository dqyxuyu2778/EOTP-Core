package dev.eotp.core.botanical.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eotp.core.botanical.AlfheimFrame;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import velrondevs.botania.client.render.block_entity.AlfheimPortalBlockEntityRenderer;
import velrondevs.botania.common.block.block_entity.AlfheimPortalBlockEntity;

@Mixin(value=AlfheimPortalBlockEntityRenderer.class,remap=false)
abstract class AlfheimPortalRendererMixin {
    @ModifyExpressionValue(method="render(Lvelrondevs/botania/common/block/block_entity/AlfheimPortalBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            at=@At(value="FIELD",target="Lvelrondevs/botania/client/render/block_entity/AlfheimPortalBlockEntityRenderer;portalSprite:Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"),require=2)
    private TextureAtlasSprite eotp$swirl(TextureAtlasSprite nativeSprite, @Local(argsOnly=true) AlfheimPortalBlockEntity core) {
        var frame = ((AlfheimFrame.Access)core).eotp$currentFrame();
        if (frame == null) return nativeSprite;
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(frame.gate().swirl());
    }

    // The native 0.5 multiplier washes custom sprites out against daylight. Preserve the native
    // 60 tick fade-in, pulse and both faces while leaving ordinary livingwood unchanged.
    @ModifyConstant(method="render(Lvelrondevs/botania/common/block/block_entity/AlfheimPortalBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
            constant=@Constant(floatValue=0.5f), require=1, allow=1)
    private float eotp$frameOpacity(float base, @Local(argsOnly=true) AlfheimPortalBlockEntity core) {
        return ((AlfheimFrame.Access)core).eotp$currentFrame() == null ? base : .96f;
    }
}

