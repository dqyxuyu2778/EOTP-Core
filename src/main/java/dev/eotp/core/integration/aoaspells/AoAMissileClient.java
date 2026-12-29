package dev.eotp.core.integration.aoaspells;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class AoAMissileClient {
    static ShaderInstance fx;
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
        ScrollCue.receiver=ScrollFxClient::receive;
        e.registerEntityRenderer(AoAScrollProjectiles.MISSILE.get(),AoAMissileRenderer::new);
        e.registerEntityRenderer(AoAScrollProjectiles.SUN_TYPE.get(),AoAMissileRenderer::new);
        e.registerEntityRenderer(AoAScrollProjectiles.BOMB.get(),AoAMissileRenderer::new);
        e.registerEntityRenderer(AoAScrollProjectiles.GHOST.get(),AoAMissileRenderer::new);
        e.registerEntityRenderer(AoAScrollProjectiles.ROOT.get(),AoAMissileRenderer::new);
    }
    @SubscribeEvent public static void shaders(RegisterShadersEvent e)throws java.io.IOException{
        e.registerShader(new ShaderInstance(e.getResourceProvider(),EOTPCore.id("void_scroll"),DefaultVertexFormat.NEW_ENTITY),
                s->{fx=s;ScrollCue.visualsReady=true;});
    }
}
