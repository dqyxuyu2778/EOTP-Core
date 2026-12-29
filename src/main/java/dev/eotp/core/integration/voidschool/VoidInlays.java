package dev.eotp.core.integration.voidschool;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** Original animated artwork, sampled on the same timebase as the orbit. Keep resource-pack overrides. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
final class VoidInlays {
    record Gate(ResourceLocation ink,int[] frames,int count) {}
    record Set(Gate[] gates,ResourceLocation[] runes,ResourceLocation[] glyphs){}
    record GateData(String texture,int[] frames,int frameCount){}
    record ArrayData(GateData[] portals,String[] runes){}
    private static Set set;
    private static ResourceLocation texture(String stem){return EOTPCore.id("textures/void/"+stem+".png");}
    @SubscribeEvent public static void hook(RegisterClientReloadListenersEvent event){
        event.registerReloadListener((ResourceManagerReloadListener)VoidInlays::load);
    }
    private static void load(ResourceManager rm){
        try(var file=rm.getResourceOrThrow(EOTPCore.id("void_array.json")).open();
            var reader=new InputStreamReader(file,StandardCharsets.UTF_8)){
            var data=new Gson().fromJson(reader,ArrayData.class);
            var portals=new Gate[data.portals.length];
            for(int i=0;i<portals.length;i++){
                GateData v=data.portals[i];
                portals[i]=new Gate(ResourceLocation.parse(v.texture),v.frames,v.frameCount);
            }
            var runes=java.util.Arrays.stream(data.runes).map(VoidInlays::texture).toArray(ResourceLocation[]::new);
            var glyphs=new ResourceLocation[]{texture("glyph_travel"),texture("glyph_space"),
                texture("glyph_direction"),texture("glyph_reality"),texture("glyph_power")};
            set=new Set(portals,runes,glyphs);
        }catch(IOException x){throw new UncheckedIOException(x);}
    }
    static void tile(PoseStack p,MultiBufferSource b,int layer,int id,double t,
                     double x,double y,double z,double r,double yaw){
        if(set==null)return;
        int frame=0,total=1;ResourceLocation tex;
        if(layer==2){
            Gate g=set.gates[id];frame=g.frames[Math.floorMod((int)(t*20.+.00001),g.frames.length)];
            total=g.count;tex=g.ink;
        }else tex=layer==1?set.runes[id]:set.glyphs[id];
        float u0=(float)frame/total,u1=(float)(frame+1)/total;
        double c=Math.cos(yaw)*r,s=Math.sin(yaw)*r;
        VertexConsumer v=b.getBuffer(VoidRingRenderTypes.fullbright(tex));
        vert(v,p,x-c+s,y-c-s,z,0,u0);
        vert(v,p,x-c-s,y+c-s,z,0,u1);
        vert(v,p,x+c-s,y+c+s,z,1,u1);
        vert(v,p,x+c+s,y-c+s,z,1,u0);
    }
    private static void vert(VertexConsumer v,PoseStack p,double x,double y,double z,float u,float w){
        v.addVertex(p.last(),(float)x,(float)y,(float)z).setColor(-1).setUv(u,w)
            .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xf000f0).setNormal(p.last(),0,0,1);
    }
}
