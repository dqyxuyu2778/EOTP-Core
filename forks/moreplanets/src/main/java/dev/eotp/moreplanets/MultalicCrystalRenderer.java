package dev.eotp.moreplanets;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.*;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.*;
/** Original 16-spike crystal geometry/palette and deterministic position-based variation. */
@EventBusSubscriber(modid="moreplanets",bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class MultalicCrystalRenderer implements BlockEntityRenderer<MultalicCrystal.CrystalEntity>{
 static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("moreplanets","textures/model/crystal.png");
 static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("moreplanets","multalic_crystal"),"main");
 private final ModelPart model;
 public MultalicCrystalRenderer(BlockEntityRendererProvider.Context context){model=context.bakeLayer(LAYER);}
 @SubscribeEvent public static void layer(EntityRenderersEvent.RegisterLayerDefinitions event){event.registerLayerDefinition(LAYER,()->{MeshDefinition mesh=new MeshDefinition();mesh.getRoot().addOrReplaceChild("crystal",CubeListBuilder.create().texOffs(0,0).addBox(-16,-16,0,16,16,16),PartPose.offsetAndRotation(0,32,0,.7071F,0,.7071F));return LayerDefinition.create(mesh,64,32);});}
 @SubscribeEvent public static void renderer(EntityRenderersEvent.RegisterRenderers event){event.registerBlockEntityRenderer(MultalicCrystal.TYPE.get(),MultalicCrystalRenderer::new);}
 @SubscribeEvent public static void item(RegisterClientExtensionsEvent event){event.registerItem(new IClientItemExtensions(){
 private final BlockEntityWithoutLevelRenderer renderer=new BlockEntityWithoutLevelRenderer(net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher(),net.minecraft.client.Minecraft.getInstance().getEntityModels()){
 @Override public void renderByItem(net.minecraft.world.item.ItemStack stack,net.minecraft.world.item.ItemDisplayContext display,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var mc=net.minecraft.client.Minecraft.getInstance();draw(mc.getEntityModels().bakeLayer(LAYER),8,Direction.UP,mc.level==null?0:mc.level.getGameTime(),pose,buffers,light,overlay);}};
 @Override public BlockEntityWithoutLevelRenderer getCustomRenderer(){return renderer;}},MorePlanets.CONTENT.get("multalic_crystal").get().asItem());}
 @Override public void render(MultalicCrystal.CrystalEntity entity,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){BlockPos pos=entity.getBlockPos();draw(model,pos.getX()+(long)pos.getY()*pos.getZ(),entity.getBlockState().getValue(AmethystClusterBlock.FACING),entity.getLevel()==null?0:entity.getLevel().getGameTime()+partial,pose,buffers,light,overlay);}
 static void draw(ModelPart model,long seed,Direction facing,float ticks,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
  java.util.Random random=new java.util.Random(seed);pose.pushPose();pose.translate(.5,.5,.5);pose.mulPose(facing.getRotation());pose.translate(0,-.8,0);
  for(int rgb:new int[]{0x4c84ff,0x3265ec,0x4b83ff,0x1c3c92})for(int group=0;group<2;group++)for(int spike=0;spike<2;spike++){
   float angle1=random.nextInt(group==0?16:74)+(group==0?160:232)*spike,angle2=(group==0?8:3)+random.nextInt(group==0?16:24);
   float shade=(float)Math.sin((ticks+random.nextInt(1))/(8+random.nextFloat()))*.2F+1;
   pose.pushPose();pose.mulPose(new org.joml.Quaternionf().rotationAxis(angle1*net.minecraft.util.Mth.DEG_TO_RAD,new org.joml.Vector3f(.1F,1,0).normalize()));pose.mulPose(Axis.XP.rotationDegrees(angle2));pose.scale((.15F+random.nextFloat()*.075F)*1.15F,(.5F+random.nextFloat()*.1F)*1.15F,(.15F+random.nextFloat()*.05F)*1.15F);
   int r=Math.min(255,Math.round(((rgb>>16)&255)*1.275F)),g=Math.min(255,Math.round(((rgb>>8)&255)*1.275F)),b=Math.min(255,Math.round((rgb&255)*1.275F));int color=0xbf000000|r<<16|g<<8|b;
   model.render(pose,buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)),LightTexture.pack(Math.min(15,Math.round(12.5F*shade)),0),overlay,color);pose.popPose();
  }pose.popPose();
 }
}
