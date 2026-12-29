package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.particle.UnstableEnderParticle;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class VoidArsenalClient {
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(VoidArsenalContent.IMPACT.get(),TrinityImpactRenderer::new);
        event.registerEntityRenderer(VoidArsenalContent.PORTAL.get(),VoidArsenalPortalRenderer::new);
        event.registerEntityRenderer(VoidArsenalContent.BLADE.get(),VoidArsenalBladeRenderer::new);
        event.registerEntityRenderer(VoidArsenalContent.ECHO.get(),NoopRenderer::new);
    }
    @SubscribeEvent public static void particles(RegisterParticleProvidersEvent event){
        event.registerSpriteSet(VoidArsenalContent.IMPACT_PARTICLE.get(), sprites ->
            (option, level, x, y, z, dx, dy, dz) -> new VoidArsenalImpactParticle(level,x,y,z,sprites,option));
        event.registerSpriteSet(VoidArsenalContent.ECHO_PARTICLE.get(),sprites->(options,level,x,y,z,dx,dy,dz)->{
            var particle=new UnstableEnderParticle(level,x,y,z,sprites,dx,dy,dz);
            float brightness=.4f+level.random.nextFloat()*.6f;
            particle.setColor(options.getRed()*brightness,options.getGreen()*brightness,options.getBlue()*brightness);
            return particle;
        });
    }
}
