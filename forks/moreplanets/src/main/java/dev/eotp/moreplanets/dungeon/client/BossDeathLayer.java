package dev.eotp.moreplanets.dungeon.client;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.Mob;
import dev.eotp.moreplanets.dungeon.*;
/** Original More Planets seed, timing and boss colors, emitted through the native dragon ray render type. */
public final class BossDeathLayer<T extends Mob> extends RenderLayer<T,DungeonModel<T>> {
 public BossDeathLayer(MobRenderer<T,DungeonModel<T>> renderer){super(renderer);}
 @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,T entity,float swing,float amount,float partial,float age,float yaw,float pitch){
  if(entity.deathTime<=0||!(entity instanceof PurloniteBoss||entity instanceof CheeseBoss||entity instanceof VeinBoss))return;float f=(entity.deathTime+partial)/200F,fade=f>.8F?(f-.8F)/.2F:0;java.util.Random random=new java.util.Random(432);
  int rgb=entity instanceof CheeseBoss?0xffff64:entity instanceof PurloniteBoss?0x6464ff:0x6e3c0a;int color=((int)(255*(1-Math.min(1,fade)))<<24)|rgb;
  pose.pushPose();pose.translate(0,1,0);VertexConsumer consumer=buffers.getBuffer(RenderType.dragonRays());
  for(int i=0;i<(f+f*f)/2*60;i++){
   pose.mulPose(Axis.XP.rotationDegrees(random.nextFloat()*360));pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat()*360));pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat()*360));pose.mulPose(Axis.XP.rotationDegrees(random.nextFloat()*360));pose.mulPose(Axis.YP.rotationDegrees(random.nextFloat()*360));pose.mulPose(Axis.ZP.rotationDegrees(random.nextFloat()*360+f*90));
   float length=random.nextFloat()*20+5+fade*10,width=random.nextFloat()*2+1+fade*2;float[][] edge={{-.866F*width,length,-.5F*width},{.866F*width,length,-.5F*width},{0,length,width}};
   for(int j=0;j<3;j++){float[] a=edge[j],b=edge[(j+1)%3];consumer.addVertex(pose.last(),0,0,0).setColor(color);consumer.addVertex(pose.last(),a[0],a[1],a[2]).setColor(rgb);consumer.addVertex(pose.last(),b[0],b[1],b[2]).setColor(rgb);}
  }pose.popPose();
 }
}
