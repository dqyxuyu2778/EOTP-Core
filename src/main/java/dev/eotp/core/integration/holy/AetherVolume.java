package dev.eotp.core.integration.holy;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.opengl.GL33C.*;

/**
 * Finite light volumes, in the same coordinate space as the rig. The game uses
 * camera-relative world positions, the standalone viewer uses absolute ones.
 * A copy of opaque depth (never a colour sprite) is shared across all casts.
 */
public final class AetherVolume implements AutoCloseable {
    record Shaft(Vector3f start, Vector3f end, Vector3f axis, Vector3f across, float length,
                 float[] profile, int segments, float scale, float radius, int kind, float clock, int slot) {}
    private record Bounds(float x0, float y0, float x1, float y1) {}
    private record Pulse(Vector3f p, int kind, float radius, float power) {}
    private record Visible(Shaft beam, Bounds light, Bounds medium) {}

    private static final String VERTEX = """
        #version 150
        uniform vec4 bounds;
        void main() {
            vec2 pin=vec2(gl_VertexID & 1,gl_VertexID >> 1);
            gl_Position=vec4(mix(bounds.xy,bounds.zw,pin),0.,1.);
        }
        """;
    private final String fragment, weaveVertex, weaveFragment;
    private final ArrayList<Pulse> pulses = new ArrayList<>();
    private final ArrayList<Shaft> batch = new ArrayList<>();
    private final ArrayList<Visible> visible = new ArrayList<>();
    private final Map<String,Integer> uniforms = new HashMap<>(), flowUniforms = new HashMap<>();
    private final Matrix4f vp = new Matrix4f(), inverse = new Matrix4f();
    private final Vector3f eye = new Vector3f();
    private final int[] rect = new int[4];
    private final float[] data = new float[16];
    private int program, weave, activeProgram, vao, depth, width, height;
    private boolean ready;
    private int resolveFbo,depthFormat,inactiveFrames;
    float anchorX,anchorZ;

    public AetherVolume(String fragment,String weaveVertex,String weaveFragment) {
        this.fragment=fragment;
        this.weaveVertex=weaveVertex;
        this.weaveFragment=weaveFragment;
    }

    /** Keep the programs hot, but give the screen-size depth scratch image
     * back to the driver after a few seconds without visible spells. */
    public void beginFrame() {
        reset();
        if (depth!=0 && ++inactiveFrames>240) releaseScratch();
    }

    public void reset() {
        batch.clear();
        pulses.clear();
        visible.clear();
        anchorX = anchorZ = 0;
        ready = false;
    }

    public void origin(Matrix4fc pose) {
        anchorX = pose.m30();
        anchorZ = pose.m32();
    }

    void add(Shaft beam) { batch.add(beam); }

    public void contact(Matrix4fc pose,int kind,double x,double y,double z,double radius,double power) {
        if(power<=.004 || radius<=0.)return;
        Vector3f p=new Vector3f((float)x,(float)y,(float)z).mulPosition(pose);
        pulses.add(new Pulse(p,kind,(float)radius,(float)power));
    }

    private static int shader(int type, String text) {
        int handle = glCreateShader(type);
        glShaderSource(handle, text);
        glCompileShader(handle);
        if (glGetShaderi(handle,GL_COMPILE_STATUS)==0) {
            String info = glGetShaderInfoLog(handle);
            glDeleteShader(handle);
            throw new IllegalStateException("Aether volume shader: "+info);
        }
        return handle;
    }

    private int loc(String name) {
        return (activeProgram==weave?flowUniforms:uniforms).computeIfAbsent(name, key -> glGetUniformLocation(activeProgram, key));
    }

    private static int link(String vertex,String fragment) {
        int vs=shader(GL_VERTEX_SHADER,vertex),fs=0,id=0;
        try {
            fs=shader(GL_FRAGMENT_SHADER,fragment);
            id=glCreateProgram();
            glAttachShader(id,vs);
            glAttachShader(id,fs);
            glBindFragDataLocation(id,0,"color");
            glLinkProgram(id);
            if (glGetProgrami(id,GL_LINK_STATUS)==0)
                throw new IllegalStateException("Aether volume link: "+glGetProgramInfoLog(id));
            return id;
        } catch (RuntimeException ex) {
            if (id!=0) glDeleteProgram(id);
            throw ex;
        } finally {
            glDeleteShader(vs);
            if (fs!=0) glDeleteShader(fs);
        }
    }

    private void init() {
        if (program!=0) return;
        try {
            program=link(VERTEX,fragment);
            weave=link(weaveVertex,weaveFragment);
            vao=glGenVertexArrays();

        } catch(RuntimeException ex) {
            close();
            throw ex;
        }
    }

    private void releaseScratch() {
        if (resolveFbo!=0) glDeleteFramebuffers(resolveFbo);
        if (depth!=0) glDeleteTextures(depth);
        depth=resolveFbo=width=height=depthFormat=inactiveFrames=0;
    }

    @Override public void close() {
        releaseScratch();
        if (vao!=0) glDeleteVertexArrays(vao);
        if (program!=0) glDeleteProgram(program);
        if (weave!=0) glDeleteProgram(weave);
        activeProgram=program=weave=vao=0;
        flowUniforms.clear();
        uniforms.clear();
        reset();
    }

    // Conservative projected hull of the swept discs including the feathered
    // end caps. Never rely on a billboard basis or a projected centre line.
    private Bounds bounds(Shaft beam, float r, float cap) {
        return bounds(beam.start,beam.end,beam.axis,r,cap);
    }

    private Bounds bounds(Vector3f start,Vector3f end,Vector3f axis,float r, float cap) {
        float l=1, b=1, h=-1, t=-1;
        Vector4f p = new Vector4f();
        boolean behind=false, front=false;
        for (int i=0; i<16; i++) {
            Vector3f v = i<8?start:end;
            float x=axis.x, y=axis.y, z=axis.z;
            float dx=(float)Math.sqrt(Math.max(0,1-x*x))*r+cap*Math.abs(x);
            float dy=(float)Math.sqrt(Math.max(0,1-y*y))*r+cap*Math.abs(y);
            float dz=(float)Math.sqrt(Math.max(0,1-z*z))*r+cap*Math.abs(z);
            p.set(v.x+((i&1)==0?-dx:dx),v.y+((i&2)==0?-dy:dy),v.z+((i&4)==0?-dz:dz),1).mul(vp);
            if(p.w<=.001f) { behind=true; continue; }
            front=true;
            float u=p.x/p.w, k=p.y/p.w;
            l=Math.min(l,u);h=Math.max(h,u);
            b=Math.min(b,k);t=Math.max(t,k);
        }
        if (!front) return null;
        if (behind) return new Bounds(-1,-1,1,1);
        if (l>=h || b>=t) return null;
        return new Bounds(Math.max(-1,l),Math.max(-1,b),Math.min(1,h),Math.min(1,t));
    }

    static float spill(Shaft beam) {
        return Math.min(4.7f,beam.radius*3.35f+(beam.kind==36?.91f:1.04f)*Math.min(1,beam.scale*2));
    }

    private boolean depthCopy(int draw) {
        glBindFramebuffer(GL_READ_FRAMEBUFFER,draw);
        boolean resolve=glGetInteger(GL_SAMPLES)>0;
        int format=GL_DEPTH_COMPONENT24, ext=GL_DEPTH_COMPONENT, type=GL_UNSIGNED_INT;
        if(resolve) {
            // A multisampled depth blit needs a matching destination format.
            int attachment = draw==0 ? GL_DEPTH : GL_DEPTH_ATTACHMENT;
            int bits=glGetFramebufferAttachmentParameteri(GL_READ_FRAMEBUFFER,attachment,GL_FRAMEBUFFER_ATTACHMENT_DEPTH_SIZE);
            int stencil=glGetFramebufferAttachmentParameteri(GL_READ_FRAMEBUFFER,attachment,GL_FRAMEBUFFER_ATTACHMENT_STENCIL_SIZE);
            int component=glGetFramebufferAttachmentParameteri(GL_READ_FRAMEBUFFER,attachment,GL_FRAMEBUFFER_ATTACHMENT_COMPONENT_TYPE);
            if(stencil>0){
                ext=GL_DEPTH_STENCIL;
                format=bits==32?GL_DEPTH32F_STENCIL8:GL_DEPTH24_STENCIL8;
                type=bits==32?GL_FLOAT_32_UNSIGNED_INT_24_8_REV:GL_UNSIGNED_INT_24_8;
            } else {
                format=bits==32?(component==GL_FLOAT?GL_DEPTH_COMPONENT32F:GL_DEPTH_COMPONENT32):
                        bits==16?GL_DEPTH_COMPONENT16:GL_DEPTH_COMPONENT24;
            }
        }
        if (depthFormat!=format || width!=rect[2] || height!=rect[3]) {
            depthFormat=format;
            width=rect[2];height=rect[3];
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
            glTexImage2D(GL_TEXTURE_2D,0,format,width,height,0,ext,type,(ByteBuffer)null);
        }
        if (!resolve) {
            glCopyTexSubImage2D(GL_TEXTURE_2D,0,0,0,rect[0],rect[1],width,height);
            return true;
        }
        if(resolveFbo==0) resolveFbo=glGenFramebuffers();
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,resolveFbo);
        boolean clipped=glIsEnabled(GL_SCISSOR_TEST);
        try {
            glDrawBuffer(GL_NONE);
            glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,depth,0);
            if(glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE) return false;
            if(clipped) glDisable(GL_SCISSOR_TEST);
            glBlitFramebuffer(rect[0],rect[1],rect[0]+width,rect[1]+height,0,0,width,height,GL_DEPTH_BUFFER_BIT,GL_NEAREST);
            return true;
        } finally {
            if(clipped) glEnable(GL_SCISSOR_TEST);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);
        }
    }

    /** Depth must be sampled before the first beam covers it. */
    public void prepare(Matrix4fc view, Matrix4fc projection) {
        if((batch.isEmpty() && pulses.isEmpty()) || fragment.isBlank()) return;
        vp.set(projection).mul(view);
        if (!vp.isFinite() || Math.abs(vp.determinant()) < 1.e-14f) return;
        inverse.set(view).invert().getTranslation(eye);
        inverse.set(vp).invert();
        visible.clear();
        for (Shaft beam : batch) {
            float radius=beam.radius;
            float size=spill(beam);
            var light = bounds(beam,size,size);
            if(light!=null) visible.add(new Visible(beam,light,bounds(beam,radius*3.08f,radius*1.72f)));
        }
        if (visible.isEmpty() && pulses.isEmpty()) return;
        glGetIntegerv(GL_VIEWPORT,rect);
        if (rect[2]<1 || rect[3]<1) return;
        init();
        if(depth==0) depth=glGenTextures();
        inactiveFrames=0;
        try (var state=new SavedState()) {
            bind(program);
            if(!depthCopy(state.draw))return;
            glDisable(GL_DEPTH_TEST);
            glDepthMask(false);
            glColorMask(true,true,true,false);
            glEnable(GL_BLEND);
            glBlendFuncSeparate(GL_ONE,GL_ONE,GL_ZERO,GL_ONE);
            draw(0);
            glDisable(GL_BLEND);
            glEnable(GL_DEPTH_TEST);
            glDepthFunc(GL_LEQUAL);
            glColorMask(false,false,false,false);
            glDepthMask(true);
            draw(1);
            ready = true;
        }
    }

    /** After normal terrain, clouds and particles. Depth still rejects nearer geometry. */
    public void finish() {
        if (!ready) return;
        ready=false;
        try(var state=new SavedState()) {
            bind(program);
            glEnable(GL_DEPTH_TEST);
            glDepthFunc(GL_LEQUAL);
            glDepthMask(false);
            glColorMask(true,true,true,false);
            glEnable(GL_BLEND);
            glBlendFuncSeparate(GL_ONE,GL_ONE_MINUS_SRC_ALPHA,GL_ZERO,GL_ONE);
            draw(2);
            glUniform1i(loc("passId"),4);
            for(var pulse:pulses){
                Vector3f p=pulse.p;
                Bounds rect=bounds(p,p,new Vector3f(0,1,0),pulse.radius,pulse.radius);
                if(rect==null) continue;
                glUniform4f(loc("bounds"),rect.x0,rect.y0,rect.x1,rect.y1);
                glUniform3f(loc("tail"),p.x,p.y,p.z);
                glUniform4f(loc("metrics"),pulse.power,1,pulse.radius,pulse.radius);
                glUniform1i(loc("kind"),pulse.kind);
                glDrawArrays(GL_TRIANGLE_STRIP,0,4);
            }
            if (!visible.isEmpty()) {
                bind(weave);
                draw(3);
            }
        }
    }

    private void bind(int selected) {
        glDisable(GL_CULL_FACE);
        glBlendEquationSeparate(GL_FUNC_ADD, GL_FUNC_ADD);
        glBindVertexArray(vao);
        glBindTexture(GL_TEXTURE_2D, depth);
        activeProgram=selected;
        glUseProgram(selected);
        glUniform1i(loc("opaqueDepth"),0);
        glUniform4f(loc("viewport"),rect[0],rect[1],rect[2],rect[3]);
        glUniformMatrix4fv(loc("vp"),false,vp.get(data));
        glUniformMatrix4fv(loc("invVP"),false,inverse.get(data));
        glUniform3f(loc("eye"),eye.x,eye.y,eye.z);
    }

    private void draw(int pass) {
        glUniform1i(loc("passId"),pass);
        for (Visible entry:visible) {
            var b=entry.beam;
            Bounds r=pass==0?entry.light:entry.medium;
            if (r==null) continue;
            glUniform4f(loc("bounds"),r.x0,r.y0,r.x1,r.y1);
            glUniform3f(loc("tail"),b.start.x,b.start.y,b.start.z);
            glUniform3f(loc("axis"),b.axis.x,b.axis.y,b.axis.z);
            glUniform3f(loc("transverse"),b.across.x,b.across.y,b.across.z);
            glUniform4f(loc("metrics"),b.length,b.scale,b.radius,spill(b));
            glUniform1f(loc("tm"),b.clock);
            glUniform1i(loc("kind"),b.kind);
            glUniform1i(loc("slot"),b.slot);
            glUniform1i(loc("count"),b.segments);
            glUniform3fv(loc("knots[0]"),b.profile);
            if(pass==3) {
                int span=b.kind==36?34:68;
                int strands=switch (b.kind) {case 3->37; case 32->28; case 36->9; default->45;};
                glUniform1i(loc("spans"),span);
                glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,2*(span+1),8*strands);
            } else glDrawArrays(GL_TRIANGLE_STRIP,0,4);
        }
    }

    /** Raw GL is bracketed so Minecraft's cached RenderSystem state stays valid. */
    private static final class SavedState implements AutoCloseable {
        final int draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        final int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING);
        final int prog=glGetInteger(GL_CURRENT_PROGRAM), array=glGetInteger(GL_VERTEX_ARRAY_BINDING);
        final int active=glGetInteger(GL_ACTIVE_TEXTURE), tex, sampler;
        final boolean samplerObjects=GL.getCapabilities().OpenGL33;
        final boolean depth=glIsEnabled(GL_DEPTH_TEST), write=glGetBoolean(GL_DEPTH_WRITEMASK);
        final boolean blend=glIsEnabled(GL_BLEND), cull=glIsEnabled(GL_CULL_FACE);
        final int test=glGetInteger(GL_DEPTH_FUNC);
        final int sr=glGetInteger(GL_BLEND_SRC_RGB), dr=glGetInteger(GL_BLEND_DST_RGB);
        final int sa=glGetInteger(GL_BLEND_SRC_ALPHA), da=glGetInteger(GL_BLEND_DST_ALPHA);
        final int rgb=glGetInteger(GL_BLEND_EQUATION_RGB), alpha=glGetInteger(GL_BLEND_EQUATION_ALPHA);
        final boolean red,green,blue,opacity;

        SavedState(){
            try (var stack=MemoryStack.stackPush()) {
                var m=stack.malloc(4);
                glGetBooleanv(GL_COLOR_WRITEMASK,m);
                red=m.get(0)!=0;green=m.get(1)!=0;blue=m.get(2)!=0;opacity=m.get(3)!=0;
            }
            glActiveTexture(GL_TEXTURE0);
            tex=glGetInteger(GL_TEXTURE_BINDING_2D);
            sampler=samplerObjects?glGetInteger(GL_SAMPLER_BINDING):0;
            if(sampler!=0) glBindSampler(0,0);
        }

        private static void set(int flag,boolean on) {
            if (on) glEnable(flag); else glDisable(flag);
        }

        @Override public void close() {
            glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
            glUseProgram(prog);
            glBindVertexArray(array);
            glBindTexture(GL_TEXTURE_2D,tex);
            if(sampler!=0) glBindSampler(0,sampler);
            glActiveTexture(active);
            glDepthMask(write);
            glDepthFunc(test);
            glColorMask(red,green,blue,opacity);
            glBlendEquationSeparate(rgb,alpha);
            glBlendFuncSeparate(sr,dr,sa,da);
            set(GL_DEPTH_TEST,depth);
            set(GL_BLEND,blend);
            set(GL_CULL_FACE,cull);
        }
    }
}
