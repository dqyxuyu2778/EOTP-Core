package dev.eotp.core.integration.voidschool.client;

import java.io.IOException;
import java.nio.*;
import java.util.*;
import org.lwjgl.opengl.*;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import static org.lwjgl.opengl.GL32C.*;

/** Cast-local three-pass renderer. The shader and mesh are shared by all five worlds.
 * No native allocation, global post-chain replacement or texture upload occurs when inactive. */
final class StarfallRenderer implements AutoCloseable {
    private static final float[] BLACK={0,0,0,0}, FAR={1,1,1,1};
    private final float[] current=new float[StarfallScene.STRIDE];
    private final Deque<Runnable> cleanup=new ArrayDeque<>();
    private final StarfallScene scene;
    private final int width,height;
    private final boolean instanced;
    private final int[] terrain=new int[6];
    private final Program dragon,land,world,grade;
    private final int starNoise,stars,skin,model,empty,indices,geometry,colors,distances,hdr,pass;
    private final int indexCount;

    StarfallRenderer(StarfallScene.Resource data,int w,int h) throws IOException {
        width=w;height=h;
        instanced=GL.getCapabilities().OpenGL33 || GL.getCapabilities().GL_ARB_instanced_arrays;
        try(var scope=new StarfallGL()) {
            scene=new StarfallScene(data);
            cleanup.push(scene::close);
            dragon=new Program(data,"dragon","dragon","v","n","tex","flags","delta","dn","segment","membrane");
            land=new Program(data,"land","land","a","n","ctr","east","up","south","hue");
            world=new Program(data,"sky","world");
            grade=new Program(data,"sky","grade");
            dragon.sampler("skin",0);
            world.sampler("opaque",0);world.sampler("zOpaque",1);
            world.sampler("stars",2);world.sampler("vol",3);grade.sampler("image",0);
            empty=vao();
            int quads=scene.dragon.remaining()/(17*4*4);
            indexCount=6*quads;
            indices=buffer();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,indices);
            var ix=MemoryUtil.memAllocInt(indexCount);
            try {
                for(int i=0;i<4*quads;i+=4) ix.put(i).put(i+1).put(i+2).put(i).put(i+2).put(i+3);
                glBufferData(GL_ELEMENT_ARRAY_BUFFER,ix.flip(),GL_STATIC_DRAW);
            } finally { MemoryUtil.memFree(ix); }
            model=vao();
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,indices);
            array(scene.dragon,0,3,3,2,1,3,3,1,1);
            int cube=buffer();
            glBindBuffer(GL_ARRAY_BUFFER,cube);
            glBufferData(GL_ARRAY_BUFFER,scene.land,GL_STATIC_DRAW);
            for(int i=1;i<=5;i++) {
                terrain[i]=vao();
                glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,indices);
                glBindBuffer(GL_ARRAY_BUFFER,cube);
                attributes(0,3,3);
                if(instanced) {
                    array(scene.terrains[i],2,3,3,3,3,4);
                    for(int a=2;a<7;a++){
                        if(GL.getCapabilities().OpenGL33) GL33C.glVertexAttribDivisor(a,1);
                        else ARBInstancedArrays.glVertexAttribDivisorARB(a,1);
                    }
                }
            }
            skin=texture(scene.skinW,scene.skinH,GL_RGBA8,GL_RGBA,GL_NEAREST,GL_CLAMP_TO_EDGE,scene.skin);
            ByteBuffer scratch=MemoryUtil.memCalloc(4096*2048*4);
            try {
                scene.sky(scratch);
                stars=texture(4096,2048,GL_RGBA8,GL_RGBA,GL_LINEAR,GL_REPEAT,scratch);
                scratch.clear();
                scene.noise(scratch);
                glActiveTexture(GL_TEXTURE3);
                starNoise=newTexture(GL_TEXTURE_3D,GL_LINEAR,GL_REPEAT);
                glTexImage3D(GL_TEXTURE_3D,0,GL_RGBA8,128,128,128,0,GL_RGBA,GL_UNSIGNED_BYTE,scratch);
                glActiveTexture(GL_TEXTURE0);
            } finally { MemoryUtil.memFree(scratch); }
            colors=texture(w,h,GL_RGBA16F,GL_RGBA,GL_LINEAR,GL_REPEAT,null);
            distances=texture(w,h,GL_R16F,GL_RED,GL_LINEAR,GL_REPEAT,null);
            geometry=framebuffer(colors);
            glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT1,GL_TEXTURE_2D,distances,0);
            glDrawBuffers(new int[]{GL_COLOR_ATTACHMENT0,GL_COLOR_ATTACHMENT1});
            int depth=glGenRenderbuffers();cleanup.push(()->glDeleteRenderbuffers(depth));
            glBindRenderbuffer(GL_RENDERBUFFER,depth);
            glRenderbufferStorage(GL_RENDERBUFFER,GL_DEPTH_COMPONENT24,w,h);
            glFramebufferRenderbuffer(GL_DRAW_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_RENDERBUFFER,depth);
            checkTarget();
            hdr=texture(w,h,GL_RGBA16F,GL_RGBA,GL_LINEAR,GL_REPEAT,null);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAX_LEVEL,6);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
            glGenerateMipmap(GL_TEXTURE_2D);
            pass=framebuffer(hdr);
            checkTarget();
        } catch(IOException | RuntimeException error) {
            close();
            throw error;
        }
    }

    private int buffer(){
        int id=glGenBuffers();cleanup.push(()->glDeleteBuffers(id));return id;
    }
    private int vao(){
        int id=glGenVertexArrays();cleanup.push(()->glDeleteVertexArrays(id));
        glBindVertexArray(id);return id;
    }
    private void array(ByteBuffer data,int first,int... sizes) {
        glBindBuffer(GL_ARRAY_BUFFER,buffer());
        glBufferData(GL_ARRAY_BUFFER,data,GL_STATIC_DRAW);
        attributes(first,sizes);
    }
    private void attributes(int first,int... sizes) {
        int stride=Arrays.stream(sizes).sum()*4, offset=0;
        for(int n:sizes){
            glEnableVertexAttribArray(first);
            glVertexAttribPointer(first++,n,GL_FLOAT,false,stride,offset);
            offset+=n*4;
        }
    }
    private int newTexture(int target,int filter,int edge) {
        int name=glGenTextures();cleanup.push(()->glDeleteTextures(name));
        glBindTexture(target,name);
        glTexParameteri(target,GL_TEXTURE_MIN_FILTER,filter);
        glTexParameteri(target,GL_TEXTURE_MAG_FILTER,filter);
        glTexParameteri(target,GL_TEXTURE_WRAP_S,edge);
        glTexParameteri(target,GL_TEXTURE_WRAP_T,edge);
        if(target==GL_TEXTURE_3D) glTexParameteri(target,GL_TEXTURE_WRAP_R,edge);
        return name;
    }
    private int texture(int w,int h,int internal,int format,int filter,int edge,ByteBuffer bytes) {
        int id=newTexture(GL_TEXTURE_2D,filter,edge);
        glTexImage2D(GL_TEXTURE_2D,0,internal,w,h,0,format,GL_UNSIGNED_BYTE,bytes);
        return id;
    }
    private int framebuffer(int name) {
        int id=glGenFramebuffers();cleanup.push(()->glDeleteFramebuffers(id));
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,id);
        glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,name,0);
        glDrawBuffer(GL_COLOR_ATTACHMENT0);
        return id;
    }
    private static void checkTarget() throws IOException {
        int status=glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER);
        if(status!=GL_FRAMEBUFFER_COMPLETE) throw new IOException("Starfall target "+status);
    }
    @Override public void close() {
        while(!cleanup.isEmpty()) cleanup.pop().run();
    }

    private static void bind(int unit,int id) {
        glActiveTexture(GL_TEXTURE0+unit);
        glBindTexture(GL_TEXTURE_2D,id);
    }
    private void terrain(int realm) {
        land.use(realm);
        glBindVertexArray(terrain[realm]);
        var data=scene.terrains[realm];
        if(instanced) {
            glDrawElementsInstanced(GL_TRIANGLES,36,GL_UNSIGNED_INT,0L,data.remaining()/64);
            return;
        }
        // GL 3.2 without ARB_instanced_arrays.
        for(int i=0;i<data.limit();i+=64) {
            for(int j=0;j<4;j++) {
                int k=i+12*j;
                glVertexAttrib3f(j+2,data.getFloat(k),data.getFloat(k+4),data.getFloat(k+8));
            }
            glVertexAttrib4f(6,data.getFloat(i+48),data.getFloat(i+52),data.getFloat(i+56),data.getFloat(i+60));
            glDrawElements(GL_TRIANGLES,36,GL_UNSIGNED_INT,0L);
        }
    }
    void draw(int destination,float seconds) {
        try(var scope=new StarfallGL()) {
            scene.sample(seconds,current);
            int realm=current[0]==0 ? 5 : destination>=1 && destination<=4 ? destination : 0;
            glViewport(0,0,width,height);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,geometry);
            glClearBufferfv(GL_COLOR,0,BLACK);
            glClearBufferfv(GL_COLOR,1,BLACK);
            glClearBufferfv(GL_DEPTH,0,FAR);
            glEnable(GL_DEPTH_TEST);
            if (realm!=0 && current[3]>0f) terrain(realm);
            if (current[1]<=17.42f) {
                dragon.use(realm);
                glBindVertexArray(model);bind(0,skin);
                glDrawElements(GL_TRIANGLES,indexCount,GL_UNSIGNED_INT,0L);
            }
            glDisable(GL_DEPTH_TEST);glDepthMask(false);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,pass);
            glBindVertexArray(empty);
            bind(0,colors);bind(1,distances);bind(2,stars);
            glActiveTexture(GL_TEXTURE3);
            glBindTexture(GL_TEXTURE_3D,starNoise);
            world.use(realm);
            glDrawArrays(GL_TRIANGLES,0,3);
            scope.present();
            bind(0,hdr);
            glGenerateMipmap(GL_TEXTURE_2D);
            grade.use(realm);
            glDrawArrays(GL_TRIANGLES,0,3);
        }
    }
    private static int compile(int type,String source,String path) throws IOException {
        int shader=glCreateShader(type);
        glShaderSource(shader,source);
        glCompileShader(shader);
        if(glGetShaderi(shader,GL_COMPILE_STATUS)==0) {
            String log=glGetShaderInfoLog(shader);
            glDeleteShader(shader);
            throw new IOException(path+": "+log);
        }
        return shader;
    }
    private final class Program {
        final int id=glCreateProgram();
        final int[] scalars=new int[9],vectors=new int[5];
        final int shot,realm,basis,bones,wrists,tracks;
        Program(StarfallScene.Resource data,String vertex,String fragment,String... inputs) throws IOException {
            cleanup.push(()->glDeleteProgram(id));
            int v=0,f=0;
            try {
                v=compile(GL_VERTEX_SHADER,data.source(vertex+".vsh"),vertex+".vsh");
                f=compile(GL_FRAGMENT_SHADER,data.source(fragment+".fsh"),fragment+".fsh");
                glAttachShader(id,v);glAttachShader(id,f);
                for(int i=0;i<inputs.length;i++) glBindAttribLocation(id,i,inputs[i]);
                glBindFragDataLocation(id,0,"color");
                glBindFragDataLocation(id,1,"dist");
                glLinkProgram(id);
                if (glGetProgrami(id,GL_LINK_STATUS)==0) throw new IOException(fragment+": "+glGetProgramInfoLog(id));
            } finally { if(v!=0)glDeleteShader(v); if(f!=0)glDeleteShader(f); }
            glUseProgram(id);
            glUniform2f(loc("resolution"),width,height);
            String[] single={"time","lens","radius","spin","burn","breath","impulse","roar","rage"};
            String[] triple={"eye","planet","eventP","portal","mouth"};
            for(int i=0;i<single.length;i++) scalars[i]=loc(single[i]);
            for(int i=0;i<triple.length;i++) vectors[i]=loc(triple[i]);
            shot=loc("shot");realm=loc("realm");basis=loc("viewR");
            tracks=loc("tracks[0]");bones=loc("bones[0]");wrists=loc("wrists[0]");
        }
        int loc(String name){return glGetUniformLocation(id,name);}
        void sampler(String name,int unit){glUseProgram(id);glUniform1i(loc(name),unit);}
        void use(int worldId) {
            glUseProgram(id);
            glUniform1i(shot,(int)current[0]);
            glUniform1i(realm,worldId);
            for(int i=0;i<9;i++) if(scalars[i]>=0) glUniform1f(scalars[i],current[i+1]);
            for(int i=0;i<5;i++) if(vectors[i]>=0) {
                int k=10+i*3;glUniform3f(vectors[i],current[k],current[k+1],current[k+2]);
            }
            try(var stack=MemoryStack.stackPush()){
                if(basis>=0) glUniformMatrix3fv(basis,false,stack.mallocFloat(9).put(current,25,9).flip());
                if(tracks>=0) glUniform2fv(tracks,stack.mallocFloat(66).put(current,34,66).flip());
                if(bones>=0) glUniformMatrix4fv(bones,false,stack.mallocFloat(736).put(current,100,736).flip());
                if(wrists>=0) glUniformMatrix4fv(wrists,false,stack.mallocFloat(64).put(current,836,64).flip());
            }
        }
    }
}
