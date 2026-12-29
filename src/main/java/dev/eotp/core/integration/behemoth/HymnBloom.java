package dev.eotp.core.integration.behemoth;

import com.mojang.logging.LogUtils;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.platform.GlStateManager;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.revelation.PillarLightRenderer;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/** Blur the visible emissive meshes independently of the arena, skin and HUD. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class HymnBloom {
    private record Part(ResourceLocation texture,float[] vertices,Matrix4f pose) {}
    private static final List<Part> parts=new ArrayList<>();
    private static PostChain chain;
    private static boolean failed;
    private static boolean collecting;
    private static int width,height;

    static void collect(ResourceLocation texture,float[] vertices,Matrix4f matrix) {
        if(collecting && !failed) parts.add(new Part(texture,vertices,new Matrix4f(matrix)));
    }

    @SubscribeEvent public static void frame(RenderLevelStageEvent event) {
        var stage=event.getStage();
        if(stage==RenderLevelStageEvent.Stage.AFTER_SKY) {
            parts.clear();collecting=true;
        }
        if(stage!=RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES)return;
        collecting=false;
        if(parts.isEmpty())return;
        var mc=Minecraft.getInstance();
        var target=mc.getMainRenderTarget();
        try {
            if(chain==null)chain=new PostChain(mc.getTextureManager(),mc.getResourceManager(),target,
                    EOTPCore.id("shaders/post/hymn_bloom.json"));
            if(target.width!=width||target.height!=height) {
                width=target.width;height=target.height;chain.resize(width,height);
            }
            var buffer=mc.renderBuffers().bufferSource();
            buffer.endBatch();
            var mask=chain.getTempTarget("emission");
            
            mask.setClearColor(0,0,0,0);
            mask.clear(Minecraft.ON_OSX);
            mask.copyDepthFrom(target);
            mask.bindWrite(true);
            for(var part:parts) {
                var out=buffer.getBuffer(PillarLightRenderer.altarSurface(part.texture,false));
                var a=part.vertices;
                for(int i=0;i<a.length;i+=8)
                    out.addVertex(part.pose,a[i],a[i+1],a[i+2]).setUv(a[i+3],a[i+4]).setColor(-1);
            }
            buffer.endBatch();
            chain.process(event.getPartialTick().getGameTimeDeltaPartialTick(false));
            // Composite only the blurred light. Vanilla sky can carry transparent RGB at the horizon.
            target.bindWrite(true);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE,GlStateManager.DestFactor.ONE);
            chain.getTempTarget("blury").blitToScreen(width,height,false);
        } catch(IOException | RuntimeException ex) {
            failed=true;LogUtils.getLogger().error("Could not render Hymn emission",ex);
        } finally {
            parts.clear();target.bindWrite(true);
            RenderSystem.defaultBlendFunc();RenderSystem.disableBlend();RenderSystem.enableDepthTest();
        }
    }

    @EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
    public static final class Resources {
        @SubscribeEvent public static void register(RegisterClientReloadListenersEvent event){
            event.registerReloadListener((ResourceManagerReloadListener)manager->{
                if(chain!=null)chain.close();
                chain=null;failed=false;width=height=0;parts.clear();
            });
        }
    }
}
