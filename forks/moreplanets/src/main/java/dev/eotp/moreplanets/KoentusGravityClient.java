package dev.eotp.moreplanets;
import com.mojang.blaze3d.vertex.PoseStack;import net.minecraft.client.renderer.*;import net.minecraft.client.renderer.entity.*;import net.minecraft.client.renderer.texture.*;import net.minecraft.resources.ResourceLocation;import net.neoforged.api.distmarker.Dist;import net.neoforged.bus.api.SubscribeEvent;import net.neoforged.fml.common.EventBusSubscriber;import net.neoforged.neoforge.client.event.EntityRenderersEvent;
@EventBusSubscriber(modid="moreplanets",value=Dist.CLIENT)
public final class KoentusGravityClient {
 @SubscribeEvent public static void particles(net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent e){e.registerSpriteSet(KoentusGravity.HARVEST_PARTICLE.get(),sprites->(type,world,x,y,z,vx,vy,vz)->{HarvestParticle p=new HarvestParticle(world,x,y,z,vy>0);p.pickSprite(sprites);return p;});}
 private static final class HarvestParticle extends net.minecraft.client.particle.TextureSheetParticle {
  private final double startX,startY,startZ;private final boolean upward;private final float originalSize;
  HarvestParticle(net.minecraft.client.multiplayer.ClientLevel level,double x,double y,double z,boolean up){super(level,x,y,z,0,0,0);setPos(x,y,z);startX=x;startY=y;startZ=z;upward=up;float brightness=random.nextFloat()*.6F+.4F;quadSize=(random.nextFloat()*.2F+.5F)*.1F;originalSize=quadSize;int color=random.nextInt(3)==0?0x585858:random.nextInt(2)==0?0xce690a:0x1088cf;setColor(((color>>16)&255)/255F*brightness,((color>>8)&255)/255F*brightness,(color&255)/255F*brightness);lifetime=120+random.nextInt(10);hasPhysics=false;}
  @Override public float getQuadSize(float partial){float f=1-(age+partial)/lifetime;return originalSize*(1-f*f);}
  @Override public void tick(){xo=x;yo=y;zo=z;float f=(float)age/lifetime;float factor=1-(-f+f*f*2);setPos(startX+xd*factor,startY+yd*factor+(upward?1+f:1-f),startZ+zd*factor);if(age++>=lifetime)remove();}
  @Override public net.minecraft.client.particle.ParticleRenderType getRenderType(){return net.minecraft.client.particle.ParticleRenderType.PARTICLE_SHEET_OPAQUE;}
 }

 @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(SpaceChestMinecart.TYPE.get(),c->new net.minecraft.client.renderer.entity.MinecartRenderer<>(c,net.minecraft.client.model.geom.ModelLayers.CHEST_MINECART));event.registerEntityRenderer(KoentusGravity.FLOATING.get(),context->new EntityRenderer<KoentusGravity.FloatingBlock>(context){
  @Override public ResourceLocation getTextureLocation(KoentusGravity.FloatingBlock e){return TextureAtlas.LOCATION_BLOCKS;}
  @Override public void render(KoentusGravity.FloatingBlock e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){pose.pushPose();pose.translate(-.5,0,-.5);context.getBlockRenderDispatcher().renderSingleBlock(e.state(),pose,buffers,light,OverlayTexture.NO_OVERLAY);pose.popPose();super.render(e,yaw,partial,pose,buffers,light);}
 });}
}
