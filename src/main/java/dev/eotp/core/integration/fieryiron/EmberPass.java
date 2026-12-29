package dev.eotp.core.integration.fieryiron;

import com.mojang.logging.LogUtils;
import dev.eotp.core.client.fx.EffectSurface;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.BufferUtils;
import java.nio.FloatBuffer;
import java.util.*;
import static java.lang.Math.*;
import static org.lwjgl.opengl.GL33C.*;

/** Local, depth-tested HDR traces. Bone channels and hit locations come from the same tick sample. */
final class EmberPass extends EmberTrails {
    private final EffectSurface gpu=new EffectSurface();
    private EffectSurface.Program trace;
    private EffectSurface.Mesh mesh;
    private int grain;
    private static EmberPass self;
    private static boolean failed;
    static boolean fallback(){return failed;}
    static void reset(){if(self!=null)self.gpu.close();self=null;failed=false;}
    private void init()throws java.io.IOException{
        gpu.prepare();
        trace=gpu.program("odachi",EffectSurface.read("odachi/trace.vert"),EffectSurface.read("odachi/trace.frag"));
        mesh=gpu.mesh(trace,new float[11],"point st fx misc",3,2,4,2);
        grain=gpu.noise(741);
    }
    static void render(RenderLevelStageEvent e,float partial,Set<FieryIronIgnis> set){
        var mc=Minecraft.getInstance();var surface=mc.getMainRenderTarget();
        if(failed||surface.width<1||surface.height<1||surface.getDepthTextureId()<=0)return;
        try(var previous=new EffectSurface.State()){
            for(var mob:set){
                if(mob.level()!=mc.level||mob.isRemoved()||!mob.isAlive()||mob.isInvisible()
                        ||mob.distanceToSqr(e.getCamera().getPosition())>110*110)continue;
                if(self==null){self=new EmberPass();self.init();}
                self.instance(e,partial,mob);
            }
        }catch(Exception ex){
            reset();failed=true;
            LogUtils.getLogger().error("Cannot render the incandescent odachi. Using legacy traces.",ex);
        }
    }
    private void instance(RenderLevelStageEvent e,float pt,FieryIronIgnis mob){
        actor=mob;move=mob.odachiMove();
        boolean special=move==null;
        if(special)move=OdachiMotion.FINALE;
        t=special?mob.barrageAge(pt):mob.odachiAge(pt);
        if(t<0||t>=move.duration())return;
        origin=special?mob.barrageOrigin():mob.getPosition(pt);
        angle=(float)toRadians(special?mob.yBodyRot:mob.odachiCast().getFloat("Yaw"));
        eye=local(e.getCamera().getPosition());
        var right=e.getCamera().getLeftVector();var up=e.getCamera().getUpVector();
        x=new Vec3(-right.x(),-right.y(),-right.z()).yRot(angle);
        y=new Vec3(up.x(),up.y(),up.z()).yRot(angle);
        view=x.cross(y);
        count=0;
        build();
        if(count==0)return;
        var offset=origin.subtract(e.getCamera().getPosition());
        var transform=new Matrix4f(e.getProjectionMatrix()).mul(e.getModelViewMatrix())
                .translate((float)offset.x,(float)offset.y,(float)offset.z).rotateY(-angle);
        var target=Minecraft.getInstance().getMainRenderTarget();
        gpu.start(target);
        glDepthFunc(GL_LEQUAL);glDepthMask(false);glEnable(GL_BLEND);
        glBlendEquation(GL_FUNC_ADD);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
        trace.start();trace.set("grain",1);trace.set("scene",10);trace.vec("eye",eye);
        trace.set("tick",(float)t);trace.matrix("proj",transform);EffectSurface.bind(1,grain);
        mesh.stream(sorted(),11);
        gpu.composite(target,null);
    }
}

/** Eleven floats per vertex matching trace.vert. Triangles are sorted stably back to front. */
class EmberBatch {
    private float[] data=new float[33*4096];
    private long[] order=new long[4096];
    private FloatBuffer staging;
    int count;
    Vec3 eye,x,y,view,origin;
    float angle;
    static final Vec3 Y=new Vec3(0,1,0),Z=new Vec3(0,0,1);
    Vec3 local(Vec3 p){return p.subtract(origin).yRot(angle);}
    static double sat(double v){return max(0,min(1,v));}
    static double step(double a,double b,double x){double f=sat((x-a)/(b-a));return f*f*(3-2*f);}
    static double rng(int i,int j){
        int z=i*0x6a09e667+j*0x2cf74357;
        z^=z>>>16;z*=0x7feb352d;z^=z>>>15;z*=0x846ca68b;z^=z>>>16;return (z&0x7fffffff)/2147483648.;
    }
    Vec3 cross(Vec3 a,Vec3 b){
        var v=b.subtract(a).cross(eye.subtract(a)).normalize();
        if(v.lengthSqr()<.01)v=b.subtract(a).cross(Y).normalize();
        return v;
    }
    private void vertex(Vec3 v,double u,double a,int k,double seed,double scale,double age,double op,double phase){
        data[count++]=(float)v.x;data[count++]=(float)v.y;data[count++]=(float)v.z;
        data[count++]=(float)u;data[count++]=(float)a;data[count++]=k;
        data[count++]=(float)seed;data[count++]=(float)scale;data[count++]=(float)age;
        data[count++]=(float)op;data[count++]=(float)phase;
    }
    void patch(Vec3 a,Vec3 b,Vec3 c,Vec3 d,double u0,double u1,double v0,double v1,
               int k,double seed,double sc,double ta,double tb,double power,double phase){
        if(power<.002||data.length>33*131072&&count+66>data.length)return;
        if(count+66>data.length)data=Arrays.copyOf(data,data.length*2);
        vertex(a,u0,v0,k,seed,sc,ta,power,phase);vertex(b,u1,v0,k,seed,sc,tb,power,phase);
        vertex(c,u1,v1,k,seed,sc,tb,power,phase);vertex(a,u0,v0,k,seed,sc,ta,power,phase);
        vertex(c,u1,v1,k,seed,sc,tb,power,phase);vertex(d,u0,v1,k,seed,sc,ta,power,phase);
    }
    FloatBuffer sorted(){
        int n=count/33;
        if(order.length<n)order=new long[data.length/33];
        for(int i=0;i<n;i++){
            int b=i*33;
            double depth=(data[b]+data[b+11]+data[b+22]-3*eye.x)*view.x
                    +(data[b+1]+data[b+12]+data[b+23]-3*eye.y)*view.y+(data[b+2]+data[b+13]+data[b+24]-3*eye.z)*view.z;
            order[i]=((long)(depth*65536)<<32)|i;
        }
        Arrays.sort(order,0,n);
        if(staging==null||staging.capacity()<count)staging=BufferUtils.createFloatBuffer(data.length);
        staging.clear();
        for(int i=0;i<n;i++)staging.put(data,((int)order[i])*33,33);
        return staging.flip();
    }
    void quad(Vec3 a,Vec3 b,Vec3 normal,int kind,double seed,double scale,double age,double power,double phase){
        patch(a.subtract(normal),b.subtract(normal),b.add(normal),a.add(normal),0,1,-1,1,kind,seed,scale,age,age,power,phase);
    }
    void jet(Vec3 a,Vec3 b,double width,int k,double seed,double age,double op,double phase){
        quad(a,b,cross(a,b).scale(width),k,seed,1,age,op,phase);
    }
    void ring(Vec3 center,double r,double w,double p,double op){
        if(op<.01||p>1||p<0)return;
        Vec3 prev=Z;
        for(int i=1;i<=64;i++){
            double q=PI*i/32;
            var next=new Vec3(sin(q),0,cos(q));
            patch(center.add(prev.scale(r-w)),center.add(next.scale(r-w)),center.add(next.scale(r+w)),
                    center.add(prev.scale(r+w)),(i-1)/64.,i/64.,-1,1,12,73,1,p,p,op,3*p);
            prev=next;
        }
    }
    void star(Vec3 a,double r,double age,double power,double theta){
        if(age<0||age>=1)return;
        Vec3 v=x.scale(cos(theta)).add(y.scale(sin(theta))),w=y.scale(cos(theta)).subtract(x.scale(sin(theta)));
        quad(a.subtract(v.scale(r)),a.add(v.scale(r)),w.scale(.87*r),9,3,1,age,power,0);
        v=v.subtract(w).scale(.43*r);w=x.add(y).scale(.36*r);
        quad(a.subtract(v),a.add(v),w,9,3,1,age,power*.48,0);
    }
    void rain(Vec3 start,double age,int s,double size,int n){
        if(age<0||age>20)return;
        for(int j=0;j<n;j++){
            int i=s+j;double a=age-rng(i,1)*1.78,p=a/(6+11*rng(i,2));
            if(p<=0||p>=1)continue;
            double th=rng(i,3)*2*PI;
            var dir=new Vec3(cos(th)*.75,.26+1.03*rng(i,4),sin(th)*.75).scale(size*(.18+.59*rng(i,5)));
            Vec3 q=start.add(dir.scale(5*log1p(a/5))).add(0,-size*a*a*.021,0);
            if(q.y<0)continue;
            var flight=dir.scale(1/(1+a/5)).add(0,-size*.04*a,0);
            jet(q,q.add(flight.scale(.22+rng(i,6))),size*(.018+.037*rng(i,7)),j%4==0?8:7,i,p,1-p*p,0);
        }
    }
    void blast(Vec3 start,double age,int seed,double size){
        if(age<0||age>=22)return;
        var p=new Vec3(start.x,max(.06,start.y),start.z);
        star(p,3.1*size,age/4.2,1.1,.053);
        ring(p,(1-exp(-age*.35))*size*4.25,.26*size,age/14.,1.1);
        rain(p,age,seed,size,91);
        for(int j=0;j<62;j++){
            int id=j+seed;
            double a=age-1.9*rng(id,2),f=a/(8+10*rng(id,3));
            if(f<=0||f>=1)continue;
            double th=rng(id,4)*PI*2;
            var d=new Vec3(cos(th),0,sin(th));
            var bottom=p.add(d.scale((.2+2.37*rng(id,5))*size*(1-exp(-a*.32))));
            var top=bottom.add(Y.scale(size*pow(sin(f*PI),.6)*(.65+2.8*rng(id,7)))).add(d.scale(.87*size));
            boolean smoke=j%3==1;
            jet(bottom,top,size*(smoke?1.12:.42),smoke?6:5,id,f,smoke?.66:1,a*.18);
        }
    }
}

