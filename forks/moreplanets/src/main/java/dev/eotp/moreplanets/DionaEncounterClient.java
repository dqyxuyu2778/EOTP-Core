package dev.eotp.moreplanets;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.particle.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
@EventBusSubscriber(modid="moreplanets",bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class DionaEncounterClient {
 private static final ModelLayerLocation MODEL=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("moreplanets","alien_miner"),"main");
 private static ResourceLocation texture(String name){return ResourceLocation.fromNamespaceAndPath("moreplanets","textures/entity/"+name+".png");}
 @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event){event.registerLayerDefinition(MODEL,AlienMinerModel::layer);}
 @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(DionaEncounters.MINER.get(),MinerRenderer::new);}
 @SubscribeEvent public static void particles(RegisterParticleProvidersEvent event){event.registerSpriteSet(DionaEncounters.SPARK.get(),sprites->(type,level,x,y,z,charge,dy,dz)->new Spark(level,x,y,z,(float)charge,sprites));}
 private static final class MinerRenderer extends MobRenderer<AlienMiner,AlienMinerModel>{
  MinerRenderer(EntityRendererProvider.Context context){super(context,new AlienMinerModel(context.bakeLayer(MODEL)),.4F);addLayer(new Glow(this));}
  @Override public ResourceLocation getTextureLocation(AlienMiner entity){return texture("alien_miner");}
  @Override protected void scale(AlienMiner entity,PoseStack pose,float partial){pose.translate(0,.5-entity.hover(partial),0);}
  @Override public void render(AlienMiner entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){super.render(entity,yaw,partial,pose,buffers,light);LivingEntity target=entity.beamTarget();if(target==null||entity.charged(partial)<=.925F)return;
   float eye=entity.getEyeHeight()-.25F+entity.hover(partial),time=entity.level().getGameTime()+partial;
   Vec3 delta=target.getPosition(partial).add(0,target.getBbHeight()*.5,0).subtract(entity.getPosition(partial).add(0,eye,0));float length=(float)delta.length();if(length<.001F)return;Vec3 normal=delta.normalize();
   pose.pushPose();pose.translate(0,eye,0);pose.mulPose(Axis.YP.rotation((float)(Math.PI/2-Math.atan2(normal.z,normal.x))));pose.mulPose(Axis.XP.rotation((float)Math.acos(normal.y)));
   var buffer=buffers.getBuffer(RenderType.entityCutoutNoCull(texture("alien_miner_beam")));double spin=time*.05*-1.5;float low=-1+(time*.5F%1),high=length*2.5F+low;
   for(int cross=0;cross<2;cross++){double angle=spin+cross*Math.PI/2;float x=(float)Math.cos(angle)*.2F,z=(float)Math.sin(angle)*.2F;vertex(buffer,pose,-x,length,-z,.4999F,high);vertex(buffer,pose,-x,0,-z,.4999F,low);vertex(buffer,pose,x,0,z,0,low);vertex(buffer,pose,x,length,z,0,high);}
   float offset=entity.tickCount%2==0?.5F:0;double[] angles={2.356194490192345,Math.PI/4,5.497787143782138,3.9269908169872414};float[][] uv={{.5F,offset+.5F},{1,offset+.5F},{1,offset},{.5F,offset}};for(int i=0;i<4;i++)vertex(buffer,pose,(float)Math.cos(spin+angles[i])*.282F,length,(float)Math.sin(spin+angles[i])*.282F,uv[i][0],uv[i][1]);pose.popPose();
  }
 }
 private static void vertex(VertexConsumer buffer,PoseStack pose,float x,float y,float z,float u,float v){buffer.addVertex(pose.last(),x,y,z).setColor(255,255,255,100).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(),0,1,0);}
 private static final class Glow extends RenderLayer<AlienMiner,AlienMinerModel>{
  Glow(MinerRenderer parent){super(parent);}
  @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,AlienMiner entity,float limb,float amount,float partial,float age,float yaw,float pitch){float time=entity.tickCount+partial;for(int i=0;i<5;i++){float brightness=switch(i){case 1->(net.minecraft.util.Mth.sin(time/4)+1)/2+.15F;case 2->(net.minecraft.util.Mth.sin(time/8)+1)/2+.15F;case 4->net.minecraft.util.Mth.sin(time/16)+1.15F;default->1;};int c=Math.round(Math.min(1,brightness)*255);getParentModel().renderToBuffer(pose,buffers.getBuffer(RenderType.eyes(texture("alien_miner_glow_"+i))),LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY,(c<<24)|(c<<16)|(c<<8)|c);}}
 }
 private static final class Spark extends TextureSheetParticle{
  private final SpriteSet sprites;private final float originalScale;
  Spark(ClientLevel level,double x,double y,double z,float charge,SpriteSet sprites){super(level,x,y,z,0,0,0);this.sprites=sprites;xd*=.10000000149;yd*=.10000000149;zd*=.10000000149;rCol=.85F;gCol=.95F;bCol=1;alpha=charge;quadSize*=.75F;originalScale=quadSize;lifetime=(int)(8/(random.nextDouble()*.8+.2));setSpriteFromAge(sprites);}
  @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;}
  @Override public int getLightColor(float partial){return (super.getLightColor(partial)&0xff0000)|240;}
  @Override public float getQuadSize(float partial){return originalScale*net.minecraft.util.Mth.clamp((age+partial)/lifetime*32,0,1);}
  @Override public void tick(){xo=x;yo=y;zo=z;if(age++>=lifetime){remove();return;}setSpriteFromAge(sprites);move(xd,yd,zd);if(y==yo){xd*=1.1;zd*=1.1;}xd*=.9599999785;yd-=.0025;zd*=.9599999785;if(onGround){xd*=.699999988;zd*=.699999988;}}
 }
}
