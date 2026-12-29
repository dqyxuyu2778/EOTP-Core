package dev.eotp.core.integration.creeponia.fx;

import dev.eotp.core.client.fx.EffectSurface;
import java.io.IOException;
import java.nio.ByteBuffer;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL;

import static org.lwjgl.opengl.GL33C.*;
import static dev.eotp.core.integration.creeponia.fx.BlastMesh.*;

/**
 * One bounded, depth-aware lens tile, evaluated before translucent world particles.
 * The input and output never share an attachment. No screen readback or depth writes.
 */
final class HoleLens implements AutoCloseable {
    private int vao,program,buffer,color,width,height;
    private int uViewport,uVP,uInv,uCentre,uParams,uMode,uTime,uSeed,uHeight,uFront;
    private final float[] mat=new float[16];
    private final Matrix4f inverse=new Matrix4f();
    private final Vector4f clip=new Vector4f();
    private final int[] viewport=new int[4];

    private static int shader(String text,int type) throws IOException {
        int id=glCreateShader(type);
        glShaderSource(id,text); glCompileShader(id);
        if(glGetShaderi(id,GL_COMPILE_STATUS)==GL_TRUE)return id;
        String message=glGetShaderInfoLog(id);
        glDeleteShader(id);
        throw new IOException(message);
    }
    private void init() throws IOException {
        int vert=0,frag=0;
        try {
            vert=shader(EffectSurface.read("aurora/full.vert"),GL_VERTEX_SHADER);
            frag=shader(EffectSurface.read("creeponia/hole.frag"),GL_FRAGMENT_SHADER);
            program=glCreateProgram();
            glAttachShader(program,vert);glAttachShader(program,frag);glLinkProgram(program);
            if(glGetProgrami(program,GL_LINK_STATUS)!=GL_TRUE)throw new IOException(glGetProgramInfoLog(program));
        } finally {
            if(vert!=0)glDeleteShader(vert);
            if(frag!=0)glDeleteShader(frag);
        }
        vao=glGenVertexArrays();
        glUseProgram(program);
        glUniform1i(glGetUniformLocation(program,"scene"),0);
        glUniform1i(glGetUniformLocation(program,"sceneDepth"),1);
        uViewport=glGetUniformLocation(program,"viewport");
        uVP=glGetUniformLocation(program,"vp");
        uInv=glGetUniformLocation(program,"invVP");
        uCentre=glGetUniformLocation(program,"centre");
        uParams=glGetUniformLocation(program,"pulse");
        uMode=glGetUniformLocation(program,"kind");
        uTime=glGetUniformLocation(program,"age");
        uSeed=glGetUniformLocation(program,"seed");
        uHeight=glGetUniformLocation(program,"heightOverBase");
        uFront=glGetUniformLocation(program,"waveFront");
    }
    private void tile(int w,int h) throws IOException {
        if (buffer==0){buffer=glGenFramebuffers();color=glGenTextures();}
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,buffer);
        if(width>=w && height>=h)return;
        int x=(w+63)&~63,y=(h+63)&~63;
        if((long)Math.max(x,width)*Math.max(y,height)>4480000L){width=x;height=y;}
        else {width=Math.max(x,width);height=Math.max(y,height);}
        EffectSurface.bind(0,color);
        EffectSurface.sampler(GL_TEXTURE_2D,GL_NEAREST,GL_CLAMP_TO_EDGE);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,width,height,0,GL_RGBA,GL_UNSIGNED_BYTE,(ByteBuffer)null);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,color,0);
        if(glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IOException("Incomplete singularity tile");
    }
    private static boolean attached(int point,int expected) {
        return glGetFramebufferAttachmentParameteri(GL_DRAW_FRAMEBUFFER,point,GL_FRAMEBUFFER_ATTACHMENT_OBJECT_TYPE)==GL_TEXTURE &&
            glGetFramebufferAttachmentParameteri(GL_DRAW_FRAMEBUFFER,point,GL_FRAMEBUFFER_ATTACHMENT_OBJECT_NAME)==expected;
    }
    boolean draw(int target,int image,int depth,int w,int h,Matrix4f vp,P base,HolePulse event) throws IOException {
        if(target<=0 || image<=0 || depth<=0 || w<2 || h<2 || !GL.getCapabilities().OpenGL33)return false;
        P p=base.plus(event.core());
        int mode=event.kind()==Kind.BLACK_TNT?0:event.kind()==Kind.WHITE_TNT?1:2;
        if ((mode==1 && event.time()>=1.51) || (mode==2 && event.time()>=2.195)) return true;
        double front=mode==2?HolePulse.waveRadius(event.time()):0.;
        double strength=mode==2?HolePulse.waveStrength(event.time()):0.;
        double r=mode==2?6.5:(mode==0?5.26:6.28)*HolePulse.SCALE;
        if(p.dot(p)<2.25 || !vp.isFinite() || Math.abs(vp.determinant())<1e-9)return false;
        float l=1,b=1,right=-1,t=-1;
        clip.set((float)p.x(),(float)p.y(),(float)p.z(),1).mul(vp);
        if(clip.w<=.05 || h*r/clip.w<7)return false;
        // The plane and its basis must match hole.frag, including nearly vertical views.
        P n=p.unit().mul(-1);
        P dx=(Math.abs(n.y())>.99?new P(0,0,1):UP).cross(n).unit().mul(r),dy=n.cross(dx);
        for(int i=0;i<4;i++) {
            P q=p.plus(dx.mul((i&1)==0?-1:1)).plus(dy.mul((i&2)==0?-1:1));
            clip.set((float)q.x(),(float)q.y(),(float)q.z(),1).mul(vp);
            if(clip.w<=.01f){l=b=-1;right=t=1;break;}
            float a=clip.x/clip.w,c=clip.y/clip.w;
            l=Math.min(l,a);b=Math.min(b,c);right=Math.max(right,a);t=Math.max(t,c);
        }
        // The outer lens follows the true world-space shock, even inside the
        // radius. Reserve the final envelope once to avoid reallocating each tick.
        if (strength>0.) {
            double reach=HolePulse.ANNIHILATION_MAX_RADIUS+2.;
            for (int i=0;i<8;i++) {
                clip.set((float)(p.x()+((i&1)==0?-reach:reach)),
                        (float)(p.y()+((i&2)==0?-3.2:3.2)),
                        (float)(p.z()+((i&4)==0?-reach:reach)),1).mul(vp);
                if(clip.w<=.01f){l=b=-1;right=t=1;break;}
                float a=clip.x/clip.w,c=clip.y/clip.w;
                l=Math.min(l,a);b=Math.min(b,c);right=Math.max(right,a);t=Math.max(t,c);
            }
        }
        int x0=Math.max(0,(int)((.5+.5*l)*w)-1),y0=Math.max(0,(int)((.5+.5*b)*h)-1);
        int x1=Math.min(w,(int)((.5+.5*right)*w)+2),y1=Math.min(h,(int)((.5+.5*t)*h)+2);
        int tw=x1-x0,th=y1-y0;
        if(tw<2 || th<2 || (long)tw*th>4200000L || (long)((tw+63)&~63)*((th+63)&~63)>4480000L)return false;
        if(glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING)!=target || glGetInteger(GL_SAMPLES)>0 ||
                !attached(GL_COLOR_ATTACHMENT0,image) || !attached(GL_DEPTH_ATTACHMENT,depth))return false;
        glGetIntegerv(GL_VIEWPORT,viewport);
        if(viewport[0]!=0 || viewport[1]!=0 || viewport[2]!=w || viewport[3]!=h)return false;
        try(var ignored=new EffectSurface.State()){
            if(program==0)init();
            tile(tw,th);
            glViewport(0,0,tw,th);
            glDepthMask(false);
            glUseProgram(program);glBindVertexArray(vao);
            EffectSurface.bind(0,image);EffectSurface.bind(1,depth);
            glUniform4f(uViewport,x0,y0,w,h);
            glUniformMatrix4fv(uVP,false,vp.get(mat));
            glUniformMatrix4fv(uInv,false,inverse.set(vp).invert().get(mat));
            glUniform3f(uCentre,(float)p.x(),(float)p.y(),(float)p.z());
            glUniform4f(uParams,(float)event.radius(),(float)event.power(),(float)event.spin(),(float)r);
            glUniform4f(uFront,(float)front,(float)strength,
                    (float)(event.time()-HolePulse.DETONATION), (float)HolePulse.SCALE);
            glUniform1i(uMode,mode);glUniform1f(uTime,(float)event.time());glUniform1f(uSeed,(float)event.seed());
            glUniform1f(uHeight,(float)event.core().y()+(mode==2?.49f:.06125f));
            glDrawArrays(GL_TRIANGLES,0,3);
            glBindFramebuffer(GL_READ_FRAMEBUFFER,buffer);glBindFramebuffer(GL_DRAW_FRAMEBUFFER,target);
            glBlitFramebuffer(0,0,tw,th,x0,y0,x1,y1,GL_COLOR_BUFFER_BIT,GL_NEAREST);
        }
        return true;
    }
    int bytes(){return width*height*4;}
    void releaseTile(){
        if(color!=0)glDeleteTextures(color);
        if(buffer!=0)glDeleteFramebuffers(buffer);
        color=buffer=width=height=0;
    }
    @Override public void close(){
        if(vao!=0)glDeleteVertexArrays(vao);
        if(program!=0)glDeleteProgram(program);
        releaseTile();
        vao=program=0;
    }
}