package dev.eotp.core.integration.revelation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class SingularityParticle extends Particle {
    private SingularityParticle(ClientLevel world,double x,double y,double z){
        super(world,x,y,z);
        lifetime=100;hasPhysics=false;setSize(3,3);
    }
    @SubscribeEvent public static void register(RegisterParticleProvidersEvent e){
        e.registerSpecial(EOTPCore.SINGULARITY.get(),(type,world,x,y,z,vx,vy,vz)->new SingularityParticle(world,x,y,z));
    }
    @Override public ParticleRenderType getRenderType(){return ParticleRenderType.CUSTOM;}
    @Override public void render(VertexConsumer unused,Camera camera,float partial){
        var pose=new PoseStack();var eye=camera.getPosition();
        pose.translate(x-eye.x,y-eye.y,z-eye.z);pose.scale(.125f,.125f,.125f);
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        AltarRig.draw("singularity",pose,buffers,(age+partial)/20.);buffers.endBatch();
    }
}

