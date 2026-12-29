package dev.eotp.moreplanets.dungeon.client;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.resources.ResourceLocation;
import dev.eotp.moreplanets.dungeon.JuicerEgg;
public final class JuicerEggRenderer implements BlockEntityRenderer<JuicerEgg.Egg>{
 private final ModelPart egg;private final JuicerModel juicer;
 public JuicerEggRenderer(BlockEntityRendererProvider.Context context){egg=context.bakeLayer(DungeonClient.layer("juicer_egg"));juicer=new JuicerModel(context.bakeLayer(DungeonClient.layer("juicer")));}
 @Override public void render(JuicerEgg.Egg entity,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){draw(egg,juicer,entity.getBlockPos().asLong(),pose,buffers,light,overlay);}
 static void draw(ModelPart egg,JuicerModel juicer,long seed,PoseStack pose,MultiBufferSource buffers,int light,int overlay){pose.pushPose();pose.translate(.5,1.475,.5);pose.scale(-1,-1,1);pose.mulPose(Axis.YP.rotationDegrees(new java.util.Random(seed).nextInt(180)));pose.pushPose();pose.translate(0,1.2,0);juicer.root().render(pose,buffers.getBuffer(RenderType.entityCutout(DungeonClient.texture("juicer"))),light,overlay);pose.popPose();egg.render(pose,buffers.getBuffer(RenderType.entityTranslucent(ResourceLocation.fromNamespaceAndPath("moreplanets","textures/model/juicer_egg.png"))),light,overlay);pose.popPose();}
}
