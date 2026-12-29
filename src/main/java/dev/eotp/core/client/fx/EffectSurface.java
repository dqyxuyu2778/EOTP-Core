package dev.eotp.core.client.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.lwjgl.opengl.GL33C.*;

/** A level effect owns its programs and geometry. Restore all modified GL state, even if a resource fails to load. */
public final class EffectSurface implements AutoCloseable {
    public static final class State implements AutoCloseable {
        private final int framebuffer=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING), read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        private final int program=glGetInteger(GL_CURRENT_PROGRAM),vao=glGetInteger(GL_VERTEX_ARRAY_BINDING),buffer=glGetInteger(GL_ARRAY_BUFFER_BINDING);
        private final int active=glGetInteger(GL_ACTIVE_TEXTURE),depthFunc=glGetInteger(GL_DEPTH_FUNC);
        private final boolean depthMask=glGetBoolean(GL_DEPTH_WRITEMASK);
        private final int src=glGetInteger(GL_BLEND_SRC_RGB),dst=glGetInteger(GL_BLEND_DST_RGB),sa=glGetInteger(GL_BLEND_SRC_ALPHA),da=glGetInteger(GL_BLEND_DST_ALPHA);
        private final int rgb=glGetInteger(GL_BLEND_EQUATION_RGB),alpha=glGetInteger(GL_BLEND_EQUATION_ALPHA);
        private final int[] targets={GL_CULL_FACE,GL_BLEND,GL_DEPTH_TEST,GL_SCISSOR_TEST,GL_FRAMEBUFFER_SRGB,GL_STENCIL_TEST,GL_POLYGON_OFFSET_FILL};
        private final boolean[] enabled=new boolean[targets.length];
        private final int[] tex=new int[12],vp=new int[4],mask=new int[4],ps={GL_UNPACK_ROW_LENGTH,GL_UNPACK_SKIP_PIXELS,GL_UNPACK_SKIP_ROWS,GL_UNPACK_IMAGE_HEIGHT,GL_UNPACK_SKIP_IMAGES};
        private final int[] store=new int[ps.length],samplers=new int[tex.length];
        private final int atlas;
        public State(){
            glGetIntegerv(GL_VIEWPORT,vp);glGetIntegerv(GL_COLOR_WRITEMASK,mask);
            for(int i=0;i<targets.length;i++){enabled[i]=glIsEnabled(targets[i]);glDisable(targets[i]);}
            for(int i=0;i<ps.length;i++){store[i]=glGetInteger(ps[i]);glPixelStorei(ps[i],0);}
            for(int i=0;i<tex.length;i++){
                glActiveTexture(GL_TEXTURE0+i);tex[i]=glGetInteger(GL_TEXTURE_BINDING_2D);
                samplers[i]=glGetInteger(GL_SAMPLER_BINDING);glBindSampler(i,0);
            }
            glActiveTexture(GL_TEXTURE0);atlas=glGetInteger(GL_TEXTURE_BINDING_2D_ARRAY);
            glColorMask(true,true,true,true);glDepthMask(true);glDepthFunc(GL_LEQUAL);glBlendEquation(GL_FUNC_ADD);
        }
        @Override public void close(){
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,framebuffer);glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
            glViewport(vp[0],vp[1],vp[2],vp[3]);
            glColorMask(mask[0]!=0,mask[1]!=0,mask[2]!=0,mask[3]!=0);
            glDepthFunc(depthFunc);glDepthMask(depthMask);glBlendFuncSeparate(src,dst,sa,da);glBlendEquationSeparate(rgb,alpha);
            glUseProgram(program);glBindVertexArray(vao);glBindBuffer(GL_ARRAY_BUFFER,buffer);
            for(int i=0;i<targets.length;i++){if(enabled[i])glEnable(targets[i]);else glDisable(targets[i]);}
            for(int i=0;i<ps.length;i++)glPixelStorei(ps[i],store[i]);
            for(int i=0;i<tex.length;i++){bind(i,tex[i]);glBindSampler(i,samplers[i]);}
            glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D_ARRAY,atlas);
            glActiveTexture(active);
        }
    }

    private final Deque<Runnable> free=new ArrayDeque<>();
    public static final class Program {
        final int id;
        private final Map<String,Integer> locations=new HashMap<>();
        private final float[] vals=new float[16];
        private Program(int id){this.id=id;}
        private int slot(String name){return locations.computeIfAbsent(name,k->glGetUniformLocation(id,k));}
        public Program start(){glUseProgram(id);return this;}
        public void set(String name,int v){glUniform1i(slot(name),v);}
        public void set(String name,float v){glUniform1f(slot(name),v);}
        public void pair(String name,float a,float b){glUniform2f(slot(name),a,b);}
        public void vec(String name,Vec3 v){glUniform3f(slot(name),(float)v.x,(float)v.y,(float)v.z);}
        public void triple(String name,float a,float b,float c){glUniform3f(slot(name),a,b,c);}
        public void bands(String name,float[] b){glUniform3fv(slot(name),b);}
        public void matrix(String name,Matrix4f m){glUniformMatrix4fv(slot(name),false,m.get(vals));}
        public void matrices(String name,float[] a,int n){
            int s=slot(name);
            if(s<0)return;
            try(var stack=org.lwjgl.system.MemoryStack.stackPush()){
                var t=stack.mallocFloat(n*16).put(a,0,n*16).flip();
                glUniformMatrix4fv(s,false,t);
            }
        }
    }
    public static String read(String path) throws IOException {
        try(var s=EffectSurface.class.getResourceAsStream("/assets/eotp_core/"+path)){
            if(s==null)throw new IOException("Missing "+path);
            return new String(s.readAllBytes(),StandardCharsets.UTF_8);
        }
    }
    private static int compile(String name,int stage,String text)throws IOException{
        int shader=glCreateShader(stage);
        glShaderSource(shader,text);glCompileShader(shader);
        if(glGetShaderi(shader,GL_COMPILE_STATUS)==GL_TRUE)return shader;
        String reason=glGetShaderInfoLog(shader);glDeleteShader(shader);
        throw new IOException(name+": "+reason);
    }
    public Program program(String name,String vert,String frag)throws IOException{
        int v=0,f=0;
        try{
            v=compile(name+".vert",GL_VERTEX_SHADER,vert);
            f=compile(name+".frag",GL_FRAGMENT_SHADER,frag);
            int id=glCreateProgram();
            free.push(()->glDeleteProgram(id));
            glAttachShader(id,v);glAttachShader(id,f);glLinkProgram(id);
            if(glGetProgrami(id,GL_LINK_STATUS)!=GL_TRUE)throw new IOException(name+" link "+glGetProgramInfoLog(id));
            return new Program(id);
        }finally{
            if(v!=0)glDeleteShader(v);
            if(f!=0)glDeleteShader(f);
        }
    }
    public final class Mesh {
        public final int vao;
        private final int count;
        private final int stream;
        private Mesh(Program pr,float[] values,String attributes,int... widths){
            vao=glGenVertexArrays();free.push(()->glDeleteVertexArrays(vao));
            glBindVertexArray(vao);
            stream=glGenBuffers();free.push(()->glDeleteBuffers(stream));
            glBindBuffer(GL_ARRAY_BUFFER,stream);
            var buf=MemoryUtil.memAllocFloat(values.length);
            try{glBufferData(GL_ARRAY_BUFFER,buf.put(values).flip(),GL_STATIC_DRAW);}finally{MemoryUtil.memFree(buf);}
            int stride=Arrays.stream(widths).sum();
            count=values.length/stride;
            int offset=0,i=0;
            for(String n:attributes.split(" ")){
                int x=glGetAttribLocation(pr.id,n);
                if(x>=0){glEnableVertexAttribArray(x);glVertexAttribPointer(x,widths[i],GL_FLOAT,false,4*stride,4L*offset);}
                offset+=widths[i++];
            }
        }
        private int elements;
        public void draw(){glBindVertexArray(vao);glDrawArrays(GL_TRIANGLES,0,count);}
        /** Opt-in: use every bound attribute as one per-instance record. */
        public Mesh instanceData(){
            glBindVertexArray(vao);
            for(int i=0,n=glGetInteger(GL_MAX_VERTEX_ATTRIBS);i<n;i++){
                if(glGetVertexAttribi(i,GL_VERTEX_ATTRIB_ARRAY_ENABLED)!=0)glVertexAttribDivisor(i,1);
            }
            return this;
        }
        public void upload(java.nio.FloatBuffer vertices){
            glBindBuffer(GL_ARRAY_BUFFER,stream);
            glBufferData(GL_ARRAY_BUFFER,vertices,GL_STREAM_DRAW);
        }
        public void instances(int vertices,int n){
            glBindVertexArray(vao);glDrawArraysInstanced(GL_TRIANGLES,0,vertices,n);
        }
        public void instances(int vertices){instances(vertices,count);}
        public void stream(java.nio.FloatBuffer vertices,int floatsPerPoint) {
            glBindVertexArray(vao);
            glBindBuffer(GL_ARRAY_BUFFER,stream);
            glBufferData(GL_ARRAY_BUFFER,vertices,GL_STREAM_DRAW);
            glDrawArrays(GL_TRIANGLES,0,vertices.remaining()/floatsPerPoint);
        }
        public void draw(int[] order){
            glBindVertexArray(vao);
            if(elements==0){elements=glGenBuffers();free.push(()->glDeleteBuffers(elements));}
            glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,elements);
            glBufferData(GL_ELEMENT_ARRAY_BUFFER,order,GL_STREAM_DRAW);
            glDrawElements(GL_TRIANGLES,order.length,GL_UNSIGNED_INT,0L);
        }
    }
    public Mesh mesh(Program p,float[] verts,String names,int... width){return new Mesh(p,verts,names,width);}
    private final int empty=glGenVertexArrays();
    public void triangles(int count,int instances){
        glBindVertexArray(empty);
        glDrawArraysInstanced(GL_TRIANGLES,0,count,instances);
    }
    public static void bind(int unit,int tex){glActiveTexture(GL_TEXTURE0+unit);glBindTexture(GL_TEXTURE_2D,tex);}
    public int texture(){
        int tex=glGenTextures();free.push(()->glDeleteTextures(tex));return tex;
    }
    public static void sampler(int target,int filter,int wrap){
        glTexParameteri(target,GL_TEXTURE_MIN_FILTER,filter);glTexParameteri(target,GL_TEXTURE_MAG_FILTER,filter);
        glTexParameteri(target,GL_TEXTURE_WRAP_S,wrap);glTexParameteri(target,GL_TEXTURE_WRAP_T,wrap);
    }
    public int noise(int seed){
        int t=texture();bind(1,t);sampler(GL_TEXTURE_2D,GL_LINEAR,GL_REPEAT);
        var random=new java.util.SplittableRandom(seed);
        ByteBuffer b=MemoryUtil.memAlloc(512*512*4);
        try{
            while(b.hasRemaining())b.putInt(random.nextInt());
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,512,512,0,GL_RGBA,GL_UNSIGNED_BYTE,b.flip());
        }finally{MemoryUtil.memFree(b);}
        return t;
    }
    public int table(int w,int h,float[] data){
        int t=texture();bind(3,t);sampler(GL_TEXTURE_2D,GL_NEAREST,GL_CLAMP_TO_EDGE);
        var b=MemoryUtil.memAllocFloat(data.length);
        try{glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA32F,w,h,0,GL_RGBA,GL_FLOAT,b.put(data).flip());}
        finally{MemoryUtil.memFree(b);}
        return t;
    }
    private final class Frame {
        int width,height;
        final int target=glGenFramebuffers(),image=texture();
        Frame(){free.push(()->glDeleteFramebuffers(target));}
        void attach(int w,int h,int depth){
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,target);
            if(width!=w||height!=h){
                width=w;height=h;
                bind(11,image);sampler(GL_TEXTURE_2D,GL_LINEAR,GL_CLAMP_TO_EDGE);
                glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA16F,w,h,0,GL_RGBA,GL_HALF_FLOAT,0L);
                glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,image,0);
            }
            if(depth>0)glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth,0);
            if(glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)
                throw new IllegalStateException("Incomplete EOTP HDR target");
        }
        void draw(){glBindFramebuffer(GL_DRAW_FRAMEBUFFER,target);glViewport(0,0,width,height);}
    }
    private final Frame raw=new Frame(),post=new Frame();
    private final Frame[] bands=new Frame[8];
    private Program light,resolve;
    private int width,height;
    public void prepare()throws IOException{
        free.push(()->glDeleteVertexArrays(empty));
        for(int i=0;i<bands.length;i++)bands[i]=new Frame();
        String full=read("aurora/full.vert");
        light=program("glow",full,read("aurora/light.frag"));
        resolve=program("resolve",full,read("aurora/resolve.frag"));
    }
    public void start(RenderTarget actual){
        width=actual.width;height=actual.height;
        // Use the world's depth buffer for both the animated geometry and all transparent drawing.
        // Never clear it. Only opaque faces write depth.
        raw.attach(width,height,actual.getDepthTextureId());
        glBindFramebuffer(GL_READ_FRAMEBUFFER,actual.frameBufferId);
        glDisable(GL_SCISSOR_TEST);glDisable(GL_STENCIL_TEST);glDisable(GL_FRAMEBUFFER_SRGB);
        glDisable(GL_CULL_FACE);glDisable(GL_POLYGON_OFFSET_FILL);glDisable(GL_BLEND);
        glBlitFramebuffer(0,0,width,height,0,0,width,height,GL_COLOR_BUFFER_BIT,GL_NEAREST);
        glViewport(0,0,width,height);glEnable(GL_DEPTH_TEST);glDepthMask(true);
        bind(10,actual.getColorTextureId());
    }
    public void composite(RenderTarget actual,Program optics){
        composite(actual,optics,null,null);
    }
    /** Optional additional world geometry either side of bloom. Detach depth again before sampling it. */
    private void overlay(Frame plane,RenderTarget actual,Runnable geometry){
        plane.attach(width,height,actual.getDepthTextureId());plane.draw();
        glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);glDepthMask(false);
        try{geometry.run();}
        finally{
            glDisable(GL_DEPTH_TEST);glDisable(GL_BLEND);glDisable(GL_CULL_FACE);glDepthMask(false);
            glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,0,0);
        }
    }
    public void composite(RenderTarget actual,Program optics,Runnable afterLens,Runnable afterBloom){
        glDepthMask(false);glDisable(GL_DEPTH_TEST);glDisable(GL_BLEND);
        int image=raw.image;
        if(optics!=null){
            post.attach(width,height,0);post.draw();
            bind(4,image);
            bind(9,actual.getDepthTextureId());
            optics.start();
            optics.set("scene",4);optics.set("levelDepth",9);optics.set("inLevel",1);
            triangles(3,1);image=post.image;
            if(afterLens!=null)overlay(post,actual,afterLens);
        }
        int from=image;
        light.start();
        light.set("src",4);light.set("original",10);light.set("inLevel",1);
        for(int i=0;i<4;i++){
            int w=Math.max(2,width>>(i+1)),h=Math.max(2,height>>(i+1));
            Frame a=bands[2*i],b=bands[2*i+1];a.attach(w,h,0);b.attach(w,h,0);
            a.draw();bind(4,from);light.set("stage",Math.min(1,i));triangles(3,1);
            b.draw();bind(4,a.image);light.set("stage",2);light.pair("axis",1,0);triangles(3,1);
            a.draw();bind(4,b.image);light.pair("axis",0,1);triangles(3,1);
            from=a.image;
        }
        if(afterBloom!=null)overlay(optics==null?raw:post,actual,afterBloom);
        // Keep the unmodified world and its tonemapping intact. 'raw' is free as a second destination after the post pass.
        Frame out=optics!=null?raw:post;
        out.attach(width,height,0);
        out.draw();
        resolve.start();
        resolve.set("plain",0);resolve.pair("ss",1F,1F);resolve.set("inLevel",1);resolve.set("original",10);
        bind(4,image);resolve.set("scene",4);
        for(int i=0;i<4;i++){bind(5+i,bands[2*i].image);resolve.set("l"+(i+1),5+i);}
        triangles(3,1);
        glBindFramebuffer(GL_READ_FRAMEBUFFER,out.target);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,actual.frameBufferId);
        glViewport(0,0,width,height);
        glBlitFramebuffer(0,0,width,height,0,0,width,height,GL_COLOR_BUFFER_BIT,GL_NEAREST);
    }
    @Override public void close(){while(!free.isEmpty())free.pop().run();}
}
