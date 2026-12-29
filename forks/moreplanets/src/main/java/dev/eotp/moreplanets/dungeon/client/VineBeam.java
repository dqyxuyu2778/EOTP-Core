package dev.eotp.moreplanets.dungeon.client;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.*;
import dev.eotp.moreplanets.dungeon.VeinBoss;
/** Original rotating cross-beam and animated cap, using native entity buffers. */
public final class VineBeam {
 public static void render(VeinBoss boss,float partial,PoseStack pose,MultiBufferSource buffers){
  if(!boss.pulling())return;double eye=boss.mini()?boss.getEyeHeight()+.25:16.25;float time=boss.level().getGameTime()+partial;
  for(Player player:boss.level().getEntitiesOfClass(Player.class,new AABB(boss.position(),boss.position()).inflate(16),p->!p.isCreative()&&!p.isSpectator())){
   Vec3 delta=player.getPosition(partial).add(0,player.getBbHeight()*.5,0).subtract(boss.getPosition(partial).add(0,eye,0));float length=(float)delta.length();if(length<.001F)continue;Vec3 normal=delta.normalize();
   pose.pushPose();pose.translate(0,eye,0);pose.mulPose(Axis.YP.rotation((float)(Math.PI/2-Math.atan2(normal.z,normal.x))));pose.mulPose(Axis.XP.rotation((float)Math.acos(normal.y)));
   var buffer=buffers.getBuffer(RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath("moreplanets","textures/blocks/infected_vines.png")));double spin=time*.05*-1.5;float low=-1+(time*.5F%1),high=length*2.5F+low;
   for(int cross=0;cross<2;cross++){
    double angle=spin+cross*Math.PI/2;float x=(float)Math.cos(angle)*.2F,z=(float)Math.sin(angle)*.2F;
    vertex(buffer,pose,-x,length,-z,.4999F,high);vertex(buffer,pose,-x,0,-z,.4999F,low);vertex(buffer,pose,x,0,z,0,low);vertex(buffer,pose,x,length,z,0,high);
   }
   float offset=boss.tickCount%2==0?.5F:0;double[] angles={2.356194490192345,Math.PI/4,5.497787143782138,3.9269908169872414};float[][] uv={{.5F,offset+.5F},{1,offset+.5F},{1,offset},{.5F,offset}};
   for(int i=0;i<4;i++)vertex(buffer,pose,(float)Math.cos(spin+angles[i])*.282F,length,(float)Math.sin(spin+angles[i])*.282F,uv[i][0],uv[i][1]);pose.popPose();
  }
 }
 private static void vertex(VertexConsumer buffer,PoseStack pose,float x,float y,float z,float u,float v){buffer.addVertex(pose.last(),x,y,z).setColor(255,255,255,100).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(15728880).setNormal(pose.last(),0,1,0);}
}
