package dev.eotp.moreplanets;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
@EventBusSubscriber(modid="moreplanets",bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class ExtraNibiruClient {
 private static final ModelLayerLocation SHLIME=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("moreplanets","shlime"),"main");
 private static final ModelLayerLocation ZERGIUS=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("moreplanets","zergius"),"main");
 static ResourceLocation texture(String name){return ResourceLocation.fromNamespaceAndPath("moreplanets","textures/entity/"+name+".png");}
 @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event){event.registerLayerDefinition(ZERGIUS,ZergiusModel::layer);event.registerLayerDefinition(SHLIME,ShlimeModel::layer);}
 @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){
 event.registerEntityRenderer(ExtraNibiruMobs.SHLIME.get(),ShlimeView::new);
 event.registerEntityRenderer(ExtraNibiruMobs.TERRASQUID.get(),TerrasquidView::new);
 event.registerEntityRenderer(ExtraNibiruMobs.GOLEM.get(),c->new IronGolemRenderer(c){ {layers.clear();shadowRadius=.5F;} @Override public ResourceLocation getTextureLocation(IronGolem entity){return texture("terrastone_golem");}@Override protected void scale(IronGolem entity,PoseStack pose,float partial){pose.scale(.85F,.85F,.85F);}});
 event.registerEntityRenderer(ExtraNibiruMobs.ZERGIUS.get(),ZergiusView::new);
 }
 private static final class ShlimeView extends MobRenderer<Shlime,ShlimeModel>{
  ShlimeView(EntityRendererProvider.Context context){super(context,new ShlimeModel(context.bakeLayer(SHLIME)),.3F);addLayer(new ShlimeFur(this,context));}
  @Override public ResourceLocation getTextureLocation(Shlime entity){return texture("shlime");}
  @Override protected void scale(Shlime entity,PoseStack pose,float partial){float f=net.minecraft.util.Mth.lerp(partial,entity.oldSquish,entity.squish)/1.5F,g=1/(f+1);pose.scale(g,1.5F/g,g);if(entity.isBaby()){pose.scale(.5F,.5F,.5F);pose.translate(0,1.5,0);}}
 }
 private static final class ShlimeFur extends net.minecraft.client.renderer.entity.layers.RenderLayer<Shlime,ShlimeModel>{
  private final ShlimeModel fur;
  ShlimeFur(ShlimeView view,EntityRendererProvider.Context context){super(view);fur=new ShlimeModel(context.bakeLayer(SHLIME));}
  @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,Shlime entity,float limb,float amount,float partial,float age,float yaw,float pitch){
   if(entity.isSheared()||entity.isInvisible())return;
   fur.prepareMobModel(entity,limb,amount,partial);int color=Sheep.getColor(entity.getColor());
   if(entity.hasCustomName()&&"jeb_".equals(entity.getName().getString())){int i=entity.tickCount/25+entity.getId();color=net.minecraft.util.FastColor.ARGB32.lerp((entity.tickCount%25+partial)/25F,Sheep.getColor(net.minecraft.world.item.DyeColor.byId(i%16)),Sheep.getColor(net.minecraft.world.item.DyeColor.byId((i+1)%16)));}
   var vertex=buffers.getBuffer(RenderType.entityCutoutNoCull(texture("shlime_fur")));int overlay=LivingEntityRenderer.getOverlayCoords(entity,0);
   ModelPart wool=fur.root().getChild("wool");wool.render(pose,vertex,light,overlay,color);wool.visible=false;fur.renderToBuffer(pose,vertex,light,overlay,-1);wool.visible=true;
  }
 }
 private static final class TerrasquidView extends SquidRenderer<Squid>{
  TerrasquidView(EntityRendererProvider.Context context){super(context,new SquidModel<>(context.bakeLayer(ModelLayers.SQUID)));addLayer(new SquidGlow(this,true));addLayer(new SquidGlow(this,false));}
  @Override public ResourceLocation getTextureLocation(Squid entity){return texture("terrasquid");}
 }
 private static final class SquidGlow extends net.minecraft.client.renderer.entity.layers.RenderLayer<Squid,SquidModel<Squid>>{
  private final boolean pulse;
  SquidGlow(TerrasquidView view,boolean pulse){super(view);this.pulse=pulse;}
  @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,Squid entity,float limb,float amount,float partial,float age,float yaw,float pitch){
   float value=pulse?Math.min(1,(net.minecraft.util.Mth.sin((entity.getId()+entity.tickCount+partial)/4F)+1)/2+.15F):1;
   int c=Math.round(value*255),color=(c<<24)|(c<<16)|(c<<8)|c;
   getParentModel().renderToBuffer(pose,buffers.getBuffer(RenderType.eyes(texture("terrasquid_glow_"+(pulse?"0":"1")))),LightTexture.FULL_BRIGHT,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,color);
  }
 }
 private static final class ZergiusView extends MobRenderer<Zergius,ZergiusModel>{
 ZergiusView(EntityRendererProvider.Context context){super(context,new ZergiusModel(context.bakeLayer(ZERGIUS)),.15F);addLayer(new EyesLayer<Zergius,ZergiusModel>(this){@Override public RenderType renderType(){return RenderType.eyes(texture("zergius_glow"));}});}
 @Override public ResourceLocation getTextureLocation(Zergius entity){return texture("zergius");}
 @Override public void render(Zergius entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){pose.pushPose();pose.translate(0,-.5,0);super.render(entity,yaw,partial,pose,buffers,light);pose.popPose();}
 @Override protected float getBob(Zergius entity,float partial){return ((float)Math.sin(net.minecraft.util.Mth.lerp(partial,entity.oFlap,entity.wingRotation))+.1F)*net.minecraft.util.Mth.lerp(partial,entity.oFlapSpeed,entity.destPos);}
 }
}
