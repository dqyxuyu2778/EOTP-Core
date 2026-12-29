package dev.eotp.moreplanets;
import com.mojang.blaze3d.vertex.PoseStack;import com.mojang.math.Axis;import net.minecraft.client.model.geom.*;import net.minecraft.client.model.geom.builders.*;import net.minecraft.client.renderer.*;import net.minecraft.client.renderer.entity.*;import net.minecraft.client.renderer.texture.OverlayTexture;import net.minecraft.resources.ResourceLocation;import net.minecraft.client.multiplayer.ClientLevel;import net.minecraft.client.particle.*;import net.minecraft.core.particles.SimpleParticleType;import net.neoforged.api.distmarker.Dist;import net.neoforged.bus.api.SubscribeEvent;import net.neoforged.fml.common.EventBusSubscriber;import net.neoforged.neoforge.client.event.*;
@EventBusSubscriber(modid="moreplanets",value=Dist.CLIENT)
public final class KoentusMeteorClient {
 private static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("moreplanets","koentus_meteor"),"main");
 private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("moreplanets","textures/model/koentus_meteor.png");
 @SubscribeEvent public static void layer(EntityRenderersEvent.RegisterLayerDefinitions event){event.registerLayerDefinition(LAYER,()->{var mesh=new MeshDefinition();
mesh.getRoot().addOrReplaceChild("part0",CubeListBuilder.create().texOffs(0,0).mirror().addBox(0F, -7F, -13F, 2, 4, 4),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part1",CubeListBuilder.create().texOffs(0,0).mirror().addBox(-10F, -10F, -10F, 20, 20, 20),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part2",CubeListBuilder.create().texOffs(0,0).mirror().addBox(-5F, -8F, -12F, 5, 9, 1),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part3",CubeListBuilder.create().texOffs(0,0).mirror().addBox(0F, -6F, 11F, 4, 13, 1),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part4",CubeListBuilder.create().texOffs(0,0).mirror().addBox(-9F, 10F, -9F, 18, 1, 18),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part5",CubeListBuilder.create().texOffs(0,0).mirror().addBox(11F, 3F, -8F, 1, 5, 5),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part6",CubeListBuilder.create().texOffs(0,0).mirror().addBox(-7F, -8F, 10F, 7, 12, 2),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part7",CubeListBuilder.create().texOffs(0,0).mirror().addBox(-9F, -9F, 10F, 18, 18, 1),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part8",CubeListBuilder.create().texOffs(0,0).mirror().addBox(-11F, -9F, -9F, 1, 18, 18),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part9",CubeListBuilder.create().texOffs(0,0).mirror().addBox(10F, -9F, -9F, 1, 18, 18),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part10",CubeListBuilder.create().texOffs(0,0).mirror().addBox(-9F, -9F, -11F, 18, 18, 1),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part11",CubeListBuilder.create().texOffs(0,0).mirror().addBox(-9F, -9F, -11F, 18, 18, 1),PartPose.ZERO);
mesh.getRoot().addOrReplaceChild("part12",CubeListBuilder.create().texOffs(0,0).mirror().addBox(-9F, -11F, -9F, 18, 1, 18),PartPose.ZERO);
 return LayerDefinition.create(mesh,128,64);});}
 @SubscribeEvent public static void renderer(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(KoentusMeteors.METEOR.get(),Renderer::new);}
 private static final class Renderer extends EntityRenderer<KoentusMeteors.Meteor>{private final ModelPart model;Renderer(EntityRendererProvider.Context context){super(context);model=context.bakeLayer(LAYER);shadowRadius=1;}@Override public ResourceLocation getTextureLocation(KoentusMeteors.Meteor meteor){return TEXTURE;}@Override public void render(KoentusMeteors.Meteor meteor,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(yaw));pose.mulPose(Axis.XP.rotationDegrees(yaw));float size=meteor.size()*.8F;pose.scale(size,size,size);model.render(pose,buffers.getBuffer(RenderType.entityCutout(TEXTURE)),light,OverlayTexture.NO_OVERLAY);pose.popPose();super.render(meteor,yaw,partial,pose,buffers,light);}}
 @SubscribeEvent public static void particles(RegisterParticleProvidersEvent event){event.registerSpriteSet(KoentusMeteors.SMOKE.get(),sprites->(type,level,x,y,z,vx,vy,vz)->new MeteorSmoke(level,x,y,z,sprites));}
 private static final class MeteorSmoke extends TextureSheetParticle {
  private final double startX,startY,startZ;private final float initialSize;
  MeteorSmoke(ClientLevel level,double x,double y,double z,SpriteSet sprites){super(level,x,y,z);startX=x;startY=y;startZ=z;xd=yd=zd=0;float f=random.nextFloat()*.6F+.4F;rCol=0;gCol=.4F*f;bCol=.75F*f;quadSize=initialSize=(random.nextFloat()*.2F+.5F)*.1F;lifetime=160+random.nextInt(10);hasPhysics=false;pickSprite(sprites);}
  @Override public ParticleRenderType getRenderType(){return ParticleRenderType.PARTICLE_SHEET_OPAQUE;}
  @Override public float getQuadSize(float partial){float f=1-(age+partial)/lifetime;return initialSize*(1-f*f);}
  @Override public int getLightColor(float partial){int light=super.getLightColor(partial);float f=(float)age/lifetime;f*=f;f*=f;return (light&255)|(Math.min(240,((light>>16)&255)+(int)(f*240))<<16);}
  @Override public void tick(){xo=x;yo=y;zo=z;float f=(float)age/lifetime;setPos(startX,startY+1+f,startZ);if(age++>=lifetime)remove();}
 }
}
