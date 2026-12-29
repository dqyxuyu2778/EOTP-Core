package dev.eotp.core.client.effect;

import com.mojang.blaze3d.vertex.*;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.renderer.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import java.io.IOException;

/** Each vertex carries its own effect clock, so batching never shares time between casts. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID, value=Dist.CLIENT, bus=EventBusSubscriber.Bus.MOD)
public final class LiveLight extends RenderType {
    private static ShaderInstance shader;
    public static final int FUSION=3, JET=4, COUNTERJET=5, HORIZON=6, UMBRA=7,
            ECLIPSE_DOME=8, VOID_RIFT=9, ECLIPSE_ORBS=10;
    public static final RenderType LIGHT=layer(false), OPAQUE=layer(true);
    private LiveLight(String name,VertexFormat format,VertexFormat.Mode mode,int size,boolean crumbling,
                      boolean sort,Runnable begin,Runnable end){super(name,format,mode,size,crumbling,sort,begin,end);}
    @SubscribeEvent public static void register(RegisterShadersEvent e)throws IOException {
        e.registerShader(new ShaderInstance(e.getResourceProvider(),EOTPCore.id("live_light"),
                DefaultVertexFormat.POSITION_TEX_COLOR), s->shader=s);
    }
    private static RenderType layer(boolean opaque){
        return create(opaque?"rift_interior":"live_spell_light",DefaultVertexFormat.POSITION_TEX_COLOR,
                VertexFormat.Mode.QUADS,2048,false,!opaque,CompositeState.builder()
                .setShaderState(new ShaderStateShard(()->shader)).setCullState(NO_CULL)
                .setTransparencyState(opaque?NO_TRANSPARENCY:TRANSLUCENT_TRANSPARENCY)
                .setWriteMaskState(opaque?COLOR_DEPTH_WRITE:COLOR_WRITE).createCompositeState(false));
    }
    public static int parameters(int kind,double seconds){
        int time=(int)Math.round(seconds*1024)&65535;
        return 0xff000000|(kind<<16)|time;
    }
    public static void vertex(VertexConsumer out,PoseStack pose,float x,float y,float z,float u,float v,int params){
        out.addVertex(pose.last(),x,y,z).setUv(u,v).setColor(params);
    }
    public static void quad(VertexConsumer out,PoseStack pose,int kind,double seconds,float left,float bottom,float right,float top){
        int params=parameters(kind,seconds);
        vertex(out,pose,left,top,0,0,0,params);vertex(out,pose,right,top,0,1,0,params);
        vertex(out,pose,right,bottom,0,1,1,params);vertex(out,pose,left,bottom,0,0,1,params);
    }
}
