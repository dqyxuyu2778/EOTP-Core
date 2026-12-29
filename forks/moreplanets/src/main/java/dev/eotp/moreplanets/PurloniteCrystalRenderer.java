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
/** Original 36-spike crystal geometry/palette and deterministic position-based variation. */
@EventBusSubscriber(modid="moreplanets",bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class PurloniteCrystalRenderer implements BlockEntityRenderer<PurloniteCrystal.CrystalEntity>{
 static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("moreplanets","textures/model/infected_purlonite_crystal.png");
 static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("moreplanets","infected_purlonite_crystal"),"main");
 private final ModelPart model;
 public PurloniteCrystalRenderer(BlockEntityRendererProvider.Context context){model=context.bakeLayer(LAYER);}
 @SubscribeEvent public static void layer(EntityRenderersEvent.RegisterLayerDefinitions event){event.registerLayerDefinition(LAYER,()->{MeshDefinition mesh=new MeshDefinition();mesh.getRoot().addOrReplaceChild("crystal",CubeListBuilder.create().texOffs(0,0).addBox(-16,-16,0,16,16,16),PartPose.offsetAndRotation(0,32,0,.7071F,0,.7071F));return LayerDefinition.create(mesh,64,32);});}
 @SubscribeEvent public static void renderer(EntityRenderersEvent.RegisterRenderers event){event.registerBlockEntityRenderer(PurloniteCrystal.TYPE.get(),PurloniteCrystalRenderer::new);}
 @SubscribeEvent public static void item(RegisterClientExtensionsEvent event){event.registerItem(new IClientItemExtensions(){
 private final BlockEntityWithoutLevelRenderer renderer=new BlockEntityWithoutLevelRenderer(net.minecraft.client.Minecraft.getInstance().getBlockEntityRenderDispatcher(),net.minecraft.client.Minecraft.getInstance().getEntityModels()){
 @Override public void renderByItem(net.minecraft.world.item.ItemStack stack,net.minecraft.world.item.ItemDisplayContext display,PoseStack pose,MultiBufferSource buffers,int light,int overlay){var mc=net.minecraft.client.Minecraft.getInstance();draw(mc.getEntityModels().bakeLayer(LAYER),8,Direction.UP,mc.level==null?0:mc.level.getGameTime(),pose,buffers,light,overlay);}};
 @Override public BlockEntityWithoutLevelRenderer getCustomRenderer(){return renderer;}},MorePlanets.CONTENT.get("infected_purlonite_crystal").get().asItem());}
 @Override public void render(PurloniteCrystal.CrystalEntity entity,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){BlockPos pos=entity.getBlockPos();draw(model,pos.getX()+(long)pos.getY()*pos.getZ(),entity.getBlockState().getValue(AmethystClusterBlock.FACING),entity.getLevel()==null?0:entity.getLevel().getGameTime()+partial,pose,buffers,light,overlay);}
 static void draw(ModelPart model,long seed,Direction facing,float ticks,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
  java.util.Random random=new java.util.Random(seed);pose.pushPose();pose.translate(.5,.5,.5);pose.mulPose(facing.getRotation());pose.translate(0,-.8,0);
  for(int rgb:new int[]{0x9472d6,0x6a4ba5,0x7856bc,0x6f4eac,0x7050ae,0x523a80})for(int spike=0;spike<6;spike++){
   float angle1=random.nextInt(32)+72*spike,angle2=16+random.nextInt(16);
   float shade=(float)Math.sin((ticks+random.nextInt(20))/(16+random.nextFloat()))*.075F+.925F;
   pose.pushPose();pose.mulPose(new org.joml.Quaternionf().rotationAxis(angle1*net.minecraft.util.Mth.DEG_TO_RAD,new org.joml.Vector3f(.1F,1,0).normalize()));pose.mulPose(Axis.XP.rotationDegrees(angle2));pose.scale((.15F+random.nextFloat()*.075F)*1.15F,(.5F+random.nextFloat()*.1F)*1.15F,(.15F+random.nextFloat()*.05F)*1.15F);
   int r=Math.min(255,Math.round(((rgb>>16)&255)*(255F/220))),g=Math.min(255,Math.round(((rgb>>8)&255)*1.275F)),b=Math.min(255,Math.round((rgb&255)*1.275F));int color=0xff000000|r<<16|g<<8|b;
   model.render(pose,buffers.getBuffer(RenderType.entityTranslucent(TEXTURE)),LightTexture.pack(Math.min(15,Math.round(15.1875F*shade)),0),overlay,color);pose.popPose();
  }pose.popPose();
 }
}
