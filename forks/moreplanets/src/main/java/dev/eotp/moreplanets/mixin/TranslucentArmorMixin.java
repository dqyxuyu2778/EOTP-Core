package dev.eotp.moreplanets.mixin;
import com.mojang.blaze3d.vertex.*;import net.minecraft.client.model.Model;import net.minecraft.client.renderer.*;import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;import net.minecraft.resources.ResourceLocation;import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;
@Mixin(HumanoidArmorLayer.class)
public abstract class TranslucentArmorMixin {
 @Redirect(method="renderModel(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/model/Model;ILnet/minecraft/resources/ResourceLocation;)V",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/MultiBufferSource;getBuffer(Lnet/minecraft/client/renderer/RenderType;)Lcom/mojang/blaze3d/vertex/VertexConsumer;"))
 private VertexConsumer moreplanets$translucent(MultiBufferSource source,RenderType original,PoseStack pose,MultiBufferSource buffer,int light,Model model,int color,ResourceLocation texture){boolean own=texture.getNamespace().equals("moreplanets")&&(texture.getPath().contains("breathable_")||texture.getPath().contains("multalic_crystal"));return source.getBuffer(own?RenderType.entityTranslucent(texture):original);}
}
