package dev.eotp.moreplanets.dungeon.client;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import dev.eotp.moreplanets.dungeon.DungeonHazards;
public final class EggRenderer implements BlockEntityRenderer<DungeonHazards.EggEntity> {
 private final ModelPart model;
 public EggRenderer(BlockEntityRendererProvider.Context context){model=context.bakeLayer(DungeonClient.layer("egg"));}
 @Override public void render(DungeonHazards.EggEntity egg,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){draw(model,egg.getLevel()==null?partial:egg.getLevel().getGameTime()+partial,pose,buffers,light,overlay);}
 static void draw(ModelPart model,float ticks,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
  pose.pushPose();pose.translate(.5,1.5,.5);pose.scale(-1,-1,1);
  model.render(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath("moreplanets","textures/model/zelius_egg.png"))),light,overlay);
  int glow=(int)(255*Mth.clamp((Mth.sin(ticks/3)+1)/2+.15F,0,1));
  model.render(pose,buffers.getBuffer(RenderType.eyes(ResourceLocation.fromNamespaceAndPath("moreplanets","textures/model/zelius_egg_glow.png"))),15728880,overlay,0xff000000|glow<<16|glow<<8|glow);pose.popPose();
 }
}
