package dev.eotp.core.integration.aurora;

import dev.eotp.core.client.fx.EffectSurface;
import dev.eotp.core.client.fx.EffectSurface.Mesh;
import dev.eotp.core.client.fx.EffectSurface.Program;
import java.io.IOException;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import static dev.eotp.core.integration.aurora.AuroraClips.smooth;
import static org.lwjgl.opengl.GL33C.*;

/** The hand, singularity and atmospheric pass share the 120 Hz palm socket and the same game clock. */
final class AuroraAscension {
    private final AuroraPass scene;
    private final EffectSurface gpu;
    private final Program currents,shards,fragments,fingers;
    private final Mesh palm;
    final Program lens;
    private final float[] joints=new float[13*16];
    private final Matrix4f digit=new Matrix4f();
    private final Quaternionf rotation=new Quaternionf();
    private final AuroraClips.Clip clip=AuroraClips.of(AuroraMotion.ASCEND);
    private Vec3 focus,axis;
    private float real,time,sample,twist,charge,fist,radius,flash;
    private static final float[][] SIZES={{.082F,.290F},{.084F,.315F},{.080F,.275F},{.103F,.266F}};
    private static final float[] LENGTH={.410F,.333F,.257F};
    private static final float[][] RIBBONS={
            {0,10,500,1},{.45F,2.052F,235,4},{1.46F,5.26F,394,6},{1.56F,5.26F,24,36},
            {5.49F,8.51F,940,6},{5.5F,7.51F,92,28},{8.026F,9,153,3},{1.26F,5.22F,192,5}
    };
    private static String src(String id)throws IOException{return EffectSurface.read("aurora/ascend/"+id);}
    private Program pair(String name,String shared) throws IOException{
        return gpu.program("ascend/"+name,src(name+".vert").replace("#include_common",shared),
                src(name+".frag").replace("#include_common",shared));
    }
    AuroraAscension(AuroraPass scene) throws IOException{
        this.scene=scene;
        gpu=scene.gpu;
        String field=src("field.glsl");
        currents=pair("currents",field);shards=pair("shards",field);
        fragments=pair("fragments",field);fingers=pair("fingers",field);
        lens=gpu.program("ascend/lens",EffectSurface.read("aurora/full.vert"),
                src("lens.frag").replace("#include_common",field)
                        .replace("#include_singularity",src("singularity.glsl"))
                        .replace("#include_shock",src("shock.glsl")));
        palm=gpu.mesh(fingers,box(),"point normal",3,3);
    }
    private static float[] box(){
        float[] v=new float[36*6];
        int idx=0;
        for(int i=0;i<3;i++)for(int s:new int[]{1,-1}){
            for(int k:new int[]{0,1,3,3,2,0}){
                v[idx+i]=s*.5F;
                v[idx+(i+1)%3]=s*((k&1)-.5F);
                v[idx+(i+2)%3]=(k>>1)-.5F;
                v[idx+3+i]=s;
                idx+=6;
            }
        }
        return v;
    }
    private static float bell(float t,float peak,float span){
        float d=(t-peak)/span;
        return (float)Math.exp(-d*d);
    }
    private static float hit(float t,float rise,float fall){
        return t<0?0:(float)((1-Math.exp(-t/rise))*Math.exp(-t/fall));
    }
    void pose(float frame){
        real=frame/60;time=AuroraClips.beat(real);
        sample=clip.sample(frame);focus=clip.vec(sample,3);radius=clip.at(sample,6);
        twist=(float)Math.toRadians(.62*clip.at(sample,7)-17*Math.cos(time*2.69));
        axis=new Vec3(-Math.sin(twist),Math.cos(twist),.183+.21*Math.sin(time*2.02)).normalize();
        charge=.62F*smooth(1.715F,2.32F,time)*(1-smooth(4.68F,5.188F,time))+.47F*bell(time,4.704F,.207F);
        fist=bell(time,5.231F,.041F)+.38F*bell(time,5.03F,.164F);
        flash=hit(real-5.90F,.017F,.212F)+.31F*hit(time-8.05F,.01F,.14F);
    }
    void reflected(Program p){
        p.vec("focus",focus);p.set("contactLight",.67F*charge+1.43F*fist);p.set("castLight",flash);
    }
    private void bind(Program p){
        scene.common(p);
        p.set("T",time);p.set("R",radius);p.set("hitClock",real);p.set("twist",twist);
        p.vec("focus",focus);p.vec("anchor",focus);p.vec("axisD",axis);
        p.vec("hip",scene.rig.joint(8));p.vec("left",scene.rig.joint(21));p.vec("right",scene.rig.joint(40));
        p.set("charge",charge);p.set("fist",fist);p.set("calm",scene.calm());
    }
    void hand(){
        float strength=clip.at(sample,8);
        if(strength<.001F)return;
        for(int i=0;i<13;i++){
            clip.matrix(clip.bones+i,sample,digit,rotation);
            if(i==0)digit.scale(.319F,.106F,.300F);
            else{
                int phalanx=(i-1)%3;
                float[] s=SIZES[(i-1)/3];
                digit.scale(s[0]*(1-.06F*phalanx),s[1]*LENGTH[phalanx]+.018F,s[0]*(1-.09F*phalanx));
            }
            digit.scale(strength).get(joints,i*16);
        }
        bind(fingers);fingers.matrices("fingers",joints,13);
        glEnable(GL_DEPTH_TEST);glDepthMask(true);glDisable(GL_BLEND);
        palm.instances(36,13);
    }
    void emit(){
        glEnable(GL_BLEND);glDepthMask(false);
        if((time>.36F&&time<2.2F)||(time>4.1F&&time<5.26F)||time>5.5F){
            glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
            bind(shards);gpu.triangles(24,570);
        }
        glBlendFunc(GL_ONE,GL_ONE);
        bind(currents);
        for(int i=0;i<RIBBONS.length;i++){
            float[] band=RIBBONS[i];
            if(time<band[0]||time>=band[1])continue;
            int n=(int)band[3];
            currents.set("kind",i);currents.set("subd",n);
            gpu.triangles(6*n,(int)band[2]);
        }
        bind(lens);
    }
    boolean fragmentsVisible(){return real>5.29F&&real<7.88F;}
    void afterLens(){
        glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        bind(fragments);
        fragments.set("pass",1);gpu.triangles(3,115);
        fragments.set("pass",0);gpu.triangles(6,128);
        fragments.set("pass",2);gpu.triangles(6,1740);
    }
}
