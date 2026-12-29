package dev.eotp.core.integration.aurora;

import dev.eotp.core.client.fx.EffectSurface;
import dev.eotp.core.client.fx.EffectSurface.Mesh;
import dev.eotp.core.client.fx.EffectSurface.Program;
import it.unimi.dsi.fastutil.ints.IntArrays;
import java.io.DataInputStream;
import java.io.IOException;
import java.nio.FloatBuffer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.system.MemoryStack;

import static dev.eotp.core.integration.aurora.AuroraClips.*;
import static dev.eotp.core.integration.aurora.AuroraMotion.*;
import static org.lwjgl.opengl.GL33C.*;

/** Separate per-cast field transform; the spear and the caster keep their own heading. */
final class AuroraSkyfall {
    private final AuroraPass scene;
    private final EffectSurface gpu;
    private final Program crack,curtain,rock,dust,seal,pillar,lance,coil,flare,ripple;
    private final Mesh stone,fissure,light,spear,shell,rings;
    private final Mesh[] sparks=new Mesh[2];
    private final Clip clip=AuroraClips.of(SKYFALL);
    private final Matrix4f rod=new Matrix4f(),pattern=new Matrix4f();
    private final Quaternionf rot=new Quaternionf();
    private final int[] order=new int[BEAMS];
    private final double[] depth=new double[BEAMS];
    private final int floorTexture;
    private final float[] heights=new float[BEAMS];
    private int layout,active;
    private float time,turn,strength;
    private Vec3 fieldEye,jpos,jdir,jx,jy,heart,emit;
    private static String src(String id)throws IOException{return EffectSurface.read("aurora/skyfall/"+id);}
    private Program pair(String name,String shared)throws IOException{
        return gpu.program("skyfall/"+name,src(name+".vert").replace("#include_common",shared),
                src(name+".frag").replace("#include_common",shared));
    }
    private static float[] rows(DataInputStream in,int stride)throws IOException{
        int n=in.readInt();
        if(n<=0||n>100000)throw new IOException("Bad field geometry count "+n);
        return readFloats(in,n*stride);
    }
    AuroraSkyfall(AuroraPass scene)throws IOException{
        this.scene=scene;gpu=scene.gpu;
        String field=src("field.glsl");
        crack=pair("crack",field);curtain=pair("arise",field);
        rock=pair("basalt",field);dust=pair("glints",field);seal=pair("omens",field);
        pillar=pair("polar",field);lance=pair("lance",field);
        coil=pair("coils",field);flare=pair("flare",field);ripple=pair("ripple",field);
        try(var in=AuroraClips.open("skyfall/debris",0x46583033)){
            fissure=gpu.mesh(crack,rows(in,16),"aPath aTime bPath bTime",4,4,4,4).instanceData();
            light=gpu.mesh(curtain,rows(in,8),"guide key",4,4);
            stone=gpu.mesh(rock,rows(in,12),"base param prop",4,4,4).instanceData();
            for(int i=0;i<2;i++)sparks[i]=gpu.mesh(dust,rows(in,14),"base param prop stopAt beamIndex",4,4,4,1,1).instanceData();
            if(in.read()!=-1)throw new IOException("Extra skyfall geometry");
        }
        rings=gpu.mesh(seal,new float[STRIDE],"xyfw whpl extra",4,4,4).instanceData();
        shell=gpu.mesh(pillar,new float[STRIDE],"xyfw whpl extra",4,4,4).instanceData();
        spear=gpu.mesh(lance,SPEAR,"pos norm layers",3,3,3);
        floorTexture=gpu.texture();EffectSurface.bind(3,floorTexture);
        EffectSurface.sampler(GL_TEXTURE_2D,GL_NEAREST,GL_CLAMP_TO_EDGE);
        glTexImage2D(GL_TEXTURE_2D,0,GL_R32F,BEAMS,1,0,GL_RED,GL_FLOAT,0L);
    }
    private Vec3 rotate(Vec3 p){return local(p,turn);}
    void prepare(net.minecraft.nbt.CompoundTag state,float frame){
        active=0;
        time=frame/60F-LIFT/20F;
        turn=state.getFloat("fieldTurn");
        layout=state.getInt("layout")&1;
        strength=clip.blend(frame);
        pattern.set(scene.matrix).rotateY(-turn*Mth.DEG_TO_RAD);
        fieldEye=rotate(scene.eye);
        clip.matrix(clip.bones,clip.sample(frame),rod,rot);
        jpos=new Vec3(rod.m30(),rod.m31()+(strength-1)*clip.at(clip.sample(frame),1),rod.m32());
        jdir=new Vec3(rod.m20(),rod.m21(),rod.m22());
        jx=new Vec3(rod.m00(),rod.m01(),rod.m02());
        jy=new Vec3(rod.m10(),rod.m11(),rod.m12());
        heart=scene.rig.joint(11).add(0,.76,0);emit=scene.rig.joint(21);
        int[] ground=state.getIntArray("heights");
        for(int i=0;i<BEAMS;i++)heights[i]=ground.length==BEAMS?ground[i]/16F:ABSENT;
    }
    private void bind(Program p,boolean field){
        scene.common(p);
        p.set("T",Math.max(0,time));
        if(field){
            p.matrix("M",pattern);p.vec("eye",fieldEye);
            p.vec("jpos",rotate(jpos));p.vec("jdir",rotate(jdir));p.vec("jx",rotate(jx));p.vec("jy",rotate(jy));
            p.vec("heart",rotate(heart));p.vec("emit",rotate(emit));
        }else{
            p.vec("jpos",jpos);p.vec("jdir",jdir);p.vec("jx",jx);p.vec("jy",jy);
            p.vec("heart",heart);p.vec("emit",emit);
        }
    }
    float quill(){return .06F+.29F*smooth(.93F,1.35F,time)*(1-smooth(1.60F,2.30F,time));}
    void opaque(){
        glEnable(GL_DEPTH_TEST);glDepthMask(true);glDisable(GL_BLEND);
        if(time>1.251F&&time<8.64F){bind(rock,true);stone.instances(36);}
        if(time>-.27F&&time<8.54F){
            bind(lance,false);lance.set("gather",smooth(-.27F,0,time));spear.draw();
        }
    }
    private int upload(Mesh mesh,boolean live){
        Beam[] beams=beams(layout);
        int n=0;
        for(int i=0;i<BEAMS;i++){
            Beam b=beams[i];
            if(heights[i]<=ABSENT||!(live?b.live(time):b.announced(time)))continue;
            double x=b.x()-fieldEye.x,z=b.z()-fieldEye.z;
            depth[i]=x*x+z*z;
            order[n++]=i;
        }
        if(n==0)return 0;
        IntArrays.quickSort(order,0,n,(i,j)->Double.compare(depth[j],depth[i]));
        try(var stack=MemoryStack.stackPush()){
            FloatBuffer list=stack.mallocFloat(STRIDE*n);
            for(int k=0;k<n;k++){
                int id=order[k];
                list.put(beams[id].row());list.put(k*STRIDE+10,heights[id]);
            }
            mesh.upload(list.flip());
        }
        return n;
    }
    private void cylinder(int pass){
        int oldFront=glGetInteger(GL_FRONT_FACE),oldFace=glGetInteger(GL_CULL_FACE_MODE);
        glEnable(GL_CULL_FACE);glFrontFace(GL_CW);glCullFace(GL_BACK);
        try{pillar.set("mode",pass);shell.instances(6*40*11,active);}
        finally{glFrontFace(oldFront);glCullFace(oldFace);glDisable(GL_CULL_FACE);}
    }
    private void prepareShell(){
        bind(pillar,true);pillar.set("coreFraction",.345F);
    }
    void emit(){
        if(time<0||time>=8.7F)return;
        glDepthMask(false);glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
        if(time>1.24F&&time<8.67F){
            bind(crack,true);fissure.instances(6);
            bind(ripple,true);gpu.triangles(6,1);
            bind(curtain,true);light.draw();
        }
        int count=upload(rings,false);
        if(count!=0){bind(seal,true);rings.instances(6,count);}
        active=upload(shell,true);
        if(active!=0){
            prepareShell();pillar.set("mode",2);shell.instances(6*20,active);
            cylinder(0);
            pillar.set("mode",1);shell.instances(6*50*4,active);
            pillar.set("mode",3);shell.instances(6*40*3,active);
        }
        if(time<1.53F||time>7.81F){bind(coil,false);gpu.triangles(6*46,13);}
        EffectSurface.bind(3,floorTexture);
        glTexSubImage2D(GL_TEXTURE_2D,0,0,0,BEAMS,1,GL_RED,GL_FLOAT,heights);
        bind(dust,true);dust.set("groundOffsets",3);sparks[layout].instances(6);
        bind(flare,false);gpu.triangles(6,6);
    }
    boolean glowing(){return active>0;}
    void core(){
        glDisable(GL_BLEND);prepareShell();cylinder(4);
    }
}
