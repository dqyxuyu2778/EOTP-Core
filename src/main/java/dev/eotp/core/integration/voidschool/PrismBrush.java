package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.*;
import dev.eotp.core.EOTPCore;
import java.io.IOException;
import java.util.Arrays;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** The same vector brush and three passes as the offline twin-sword performance. */
final class PrismBrush extends RenderType implements VoidPrismField.Sink {
    private PrismBrush(){
        super("eotp_prism",DefaultVertexFormat.POSITION_TEX_COLOR,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});
    }
    private static ShaderInstance shader;
    static void register(RegisterShadersEvent e)throws IOException{
        e.registerShader(new ShaderInstance(e.getResourceProvider(),EOTPCore.id("void_prism"),
                DefaultVertexFormat.POSITION_TEX_COLOR),s->shader=s);
    }
    private static RenderType pass(int pass){
        return create("eotp_prism_"+pass,DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS,32768,false,false,
            CompositeState.builder().setShaderState(new ShaderStateShard(()->shader)).setCullState(NO_CULL)
              .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(pass==0?COLOR_DEPTH_WRITE:COLOR_WRITE)
              .setTransparencyState(pass==2?LIGHTNING_TRANSPARENCY:TRANSLUCENT_TRANSPARENCY)
              .createCompositeState(false));
    }
    private static final RenderType[] LAYERS={pass(0),pass(1),pass(2)};
    private static final PrismBrush INSTANCE=new PrismBrush();
    private final float[][] data={new float[6144],new float[3072],new float[3072]};
    private final int[] n=new int[3];
    static PrismBrush start(){
        Arrays.fill(INSTANCE.n,0);
        return INSTANCE;
    }
    @Override public void put(int pass,double x,double y,double z,int color,double u,double v){
        int i=n[pass];float[] a=data[pass];
        if(i+6>a.length)a=data[pass]=Arrays.copyOf(a,a.length*2);
        a[i]=(float)x;a[i+1]=(float)y;a[i+2]=(float)z;
        a[i+3]=(float)u;a[i+4]=(float)v;a[i+5]=Float.intBitsToFloat(color);
        n[pass]+=6;
    }
    void flush(PoseStack pose,MultiBufferSource buffers){
        if(shader==null)return;
        for(int pass=0;pass<3;pass++){
            if(n[pass]==0)continue;
            VertexConsumer out=buffers.getBuffer(LAYERS[pass]);
            float[] a=data[pass];var m=pose.last().pose();
            for(int i=0;i<n[pass];i+=6){
                out.addVertex(m,a[i],a[i+1],a[i+2]).setUv(a[i+3],a[i+4]).setColor(Float.floatToRawIntBits(a[i+5]));
            }
        }
    }
    static void arsenal(PoseStack pose,MultiBufferSource buffers,int realm,float t) {
        if(t<=3.65f||t>=14.45f)return;
        var brush=start();
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(-90));
        VoidPrismField.arsenal(realm,(t-3.65)/10.8,brush);
        brush.flush(pose,buffers);
        pose.popPose();
    }
}
