package dev.eotp.core.integration.revelation;

import org.lwjgl.BufferUtils;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import static org.lwjgl.opengl.GL33C.*;

/** A detached section of sampled Aether blocks, viewed through the authored ritual camera. */
final class RevelationIslandScene implements AutoCloseable {
    private static final int FRAMES = 282;
    private static final float[][] ACCENTS = {{113,165,235},{241,209,105},{255,156,36}};
    private final int tier, ore, width, height, faceCount;
    private final float[][] camera = new float[FRAMES][6];
    private final String vertexSource, fragmentSource;
    private ByteBuffer atlas, faces;
    private int program, vao, vertexBuffer, atlasTexture, framebuffer, color, depth;
    private int targetWidth, targetHeight;
    private int skyPass, eye, axes, focal, frameTime, skyOffset;

    RevelationIslandScene(int tier, InputStream data, String vertexSource, String fragmentSource) throws IOException {
        this.tier=tier;
        this.vertexSource=vertexSource;
        this.fragmentSource=fragmentSource;
        try (var in=new DataInputStream(data)) {
            if (in.readInt()!=0x49534c31 || tier<0 || tier>2) throw new IOException("Invalid ritual island");
            width=in.readUnsignedShort();
            height=in.readUnsignedShort();
            faceCount=in.readInt();
            if (width<16 || width>2048 || width%16!=0 || height!=64+(503+width)/width || faceCount<1 || faceCount>500_000)
                throw new IOException("Invalid ritual island dimensions");
            byte[] ores=new byte[3];
            in.readFully(ores);
            ore=Byte.toUnsignedInt(ores[tier]);
            if (ore>=width/16) throw new IOException("Invalid ritual ore material");
            atlas=readBuffer(in,width*height*4);
            faces=readBuffer(in,faceCount*5);
            in.skipNBytes((long)tier*FRAMES*24);
            for (float[] pose:camera) {
                for (int i=0;i<pose.length;i++) pose[i]=in.readFloat();
            }
        }
    }

    private static ByteBuffer readBuffer(DataInputStream in,int length) throws IOException {
        byte[] data=new byte[length];
        in.readFully(data);
        return BufferUtils.createByteBuffer(length).put(data).flip();
    }

    private static int shader(int type,String source) throws IOException {
        int id=glCreateShader(type);
        glShaderSource(id,source);
        glCompileShader(id);
        if (glGetShaderi(id,GL_COMPILE_STATUS)==GL_TRUE) return id;
        String error=glGetShaderInfoLog(id);
        glDeleteShader(id);
        throw new IOException(error);
    }

    private void initialize() throws IOException {
        program=glCreateProgram();
        for (int type:new int[]{GL_VERTEX_SHADER,GL_FRAGMENT_SHADER}) {
            int compiled=shader(type,type==GL_VERTEX_SHADER?vertexSource:fragmentSource);
            glAttachShader(program,compiled);
            glDeleteShader(compiled);
        }
        glBindAttribLocation(program,0,"cellFace");
        glBindAttribLocation(program,1,"material");
        glLinkProgram(program);
        if (glGetProgrami(program,GL_LINK_STATUS)==GL_FALSE) throw new IOException(glGetProgramInfoLog(program));
        glUseProgram(program);
        skyPass=glGetUniformLocation(program,"skyPass");
        eye=glGetUniformLocation(program,"eye");
        axes=glGetUniformLocation(program,"axes");
        focal=glGetUniformLocation(program,"focal");
        frameTime=glGetUniformLocation(program,"frame");
        skyOffset=glGetUniformLocation(program,"skyOffset");
        glUniform1i(glGetUniformLocation(program,"atlas"),0);
        glUniform1i(glGetUniformLocation(program,"ore"),ore);
        var c=ACCENTS[tier];
        glUniform3f(glGetUniformLocation(program,"accent"),c[0]/255,c[1]/255,c[2]/255);

        vao=glGenVertexArrays();
        glBindVertexArray(vao);
        vertexBuffer=glGenBuffers();
        glBindBuffer(GL_ARRAY_BUFFER,vertexBuffer);
        glBufferData(GL_ARRAY_BUFFER,faces,GL_STATIC_DRAW);
        glEnableVertexAttribArray(0);
        glVertexAttribPointer(0,4,GL_UNSIGNED_BYTE,false,5,0L);
        glVertexAttribDivisor(0,1);
        glEnableVertexAttribArray(1);
        glVertexAttribPointer(1,1,GL_UNSIGNED_BYTE,false,5,4L);
        glVertexAttribDivisor(1,1);
        atlasTexture=glGenTextures();
        glBindTexture(GL_TEXTURE_2D,atlasTexture);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
        glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,width,height,0,GL_RGBA,GL_UNSIGNED_BYTE,atlas);
        faces=null;
        atlas=null;
        framebuffer=glGenFramebuffers();
        color=glGenRenderbuffers();
        depth=glGenRenderbuffers();
    }

    private void resize(int w,int h) throws IOException {
        glBindRenderbuffer(GL_RENDERBUFFER,color);
        glRenderbufferStorage(GL_RENDERBUFFER,GL_RGBA8,w,h);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_RENDERBUFFER,color);
        glBindRenderbuffer(GL_RENDERBUFFER,depth);
        glRenderbufferStorage(GL_RENDERBUFFER,GL_DEPTH_COMPONENT24,w,h);
        glFramebufferRenderbuffer(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_RENDERBUFFER,depth);
        if (glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE) throw new IOException("Incomplete ritual island framebuffer");
        targetWidth=w;
        targetHeight=h;
    }

    void draw(float time) throws IOException {
        int[] viewport=new int[4];
        glGetIntegerv(GL_VIEWPORT,viewport);
        int w=Math.min(viewport[2],viewport[3]*16/9), h=w*9/16;
        if (w==0 || h==0) return;
        int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING), draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
        int oldProgram=glGetInteger(GL_CURRENT_PROGRAM), oldVao=glGetInteger(GL_VERTEX_ARRAY_BINDING);
        int buffer=glGetInteger(GL_ARRAY_BUFFER_BINDING), renderbuffer=glGetInteger(GL_RENDERBUFFER_BINDING);
        int active=glGetInteger(GL_ACTIVE_TEXTURE);
        glActiveTexture(GL_TEXTURE0);
        int texture=glGetInteger(GL_TEXTURE_BINDING_2D);
        int row=glGetInteger(GL_UNPACK_ROW_LENGTH), skipX=glGetInteger(GL_UNPACK_SKIP_PIXELS), skipY=glGetInteger(GL_UNPACK_SKIP_ROWS);
        boolean depthTest=glIsEnabled(GL_DEPTH_TEST), blend=glIsEnabled(GL_BLEND), cull=glIsEnabled(GL_CULL_FACE);
        boolean scissor=glIsEnabled(GL_SCISSOR_TEST), stencil=glIsEnabled(GL_STENCIL_TEST), srgb=glIsEnabled(GL_FRAMEBUFFER_SRGB);
        boolean depthWrite=glGetBoolean(GL_DEPTH_WRITEMASK);
        int depthFn=glGetInteger(GL_DEPTH_FUNC);
        try {
            if (program==0) {
                glPixelStorei(GL_UNPACK_ROW_LENGTH,0);
                glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);
                glPixelStorei(GL_UNPACK_SKIP_ROWS,0);
                initialize();
            }
            glBindFramebuffer(GL_FRAMEBUFFER,framebuffer);
            if (targetWidth!=w || targetHeight!=h) resize(w,h);
            glViewport(0,0,w,h);
            glDisable(GL_BLEND);
            glDisable(GL_CULL_FACE);
            glDisable(GL_SCISSOR_TEST);
            glDisable(GL_STENCIL_TEST);
            glDisable(GL_FRAMEBUFFER_SRGB);
            glDepthMask(true);
            glDepthFunc(GL_LESS);
            glClearBufferfv(GL_DEPTH,0,new float[]{1,0,0,0});
            glUseProgram(program);
            glBindVertexArray(vao);
            glBindTexture(GL_TEXTURE_2D,atlasTexture);
            time=Math.clamp(time,0,FRAMES-1);
            int first=(int)time;
            float[] a=camera[first], b=camera[Math.min(first+1,FRAMES-1)];
            float partial=time-first;
            float yaw=mix(a[3],b[3],partial), pitch=mix(a[4],b[4],partial);
            glUniform3f(eye,mix(a[0],b[0],partial),mix(a[1],b[1],partial),mix(a[2],b[2],partial));
            glUniform4f(axes,(float)Math.sin(yaw),(float)Math.cos(yaw),(float)Math.sin(pitch),(float)Math.cos(pitch));
            glUniform1f(focal,mix(a[5],b[5],partial));
            glUniform1f(frameTime,time);
            glUniform1f(skyOffset,(float)((14-Math.toDegrees(pitch))*1.5));
            glDisable(GL_DEPTH_TEST);
            glUniform1i(skyPass,1);
            glDrawArrays(GL_TRIANGLES,0,3);
            glEnable(GL_DEPTH_TEST);
            glUniform1i(skyPass,0);
            glDrawArraysInstanced(GL_TRIANGLE_STRIP,0,4,faceCount);
            int x=viewport[0]+(viewport[2]-w)/2, y=viewport[1]+(viewport[3]-h)/2;
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);
            glBlitFramebuffer(0,0,w,h,x,y,x+w,y+h,GL_COLOR_BUFFER_BIT,GL_NEAREST);
        } finally {
            glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
            glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);
            glBindRenderbuffer(GL_RENDERBUFFER,renderbuffer);
            glViewport(viewport[0],viewport[1],viewport[2],viewport[3]);
            glBindVertexArray(oldVao);
            glBindBuffer(GL_ARRAY_BUFFER,buffer);
            glUseProgram(oldProgram);
            glBindTexture(GL_TEXTURE_2D,texture);
            glActiveTexture(active);
            glPixelStorei(GL_UNPACK_ROW_LENGTH,row);
            glPixelStorei(GL_UNPACK_SKIP_PIXELS,skipX);
            glPixelStorei(GL_UNPACK_SKIP_ROWS,skipY);
            glDepthMask(depthWrite);
            glDepthFunc(depthFn);
            restore(GL_DEPTH_TEST,depthTest);
            restore(GL_BLEND,blend);
            restore(GL_CULL_FACE,cull);
            restore(GL_SCISSOR_TEST,scissor);
            restore(GL_STENCIL_TEST,stencil);
            restore(GL_FRAMEBUFFER_SRGB,srgb);
        }
    }

    private static float mix(float a,float b,float partial) { return a+(b-a)*partial; }
    private static void restore(int capability,boolean enabled) {
        if (enabled) glEnable(capability); else glDisable(capability);
    }

    @Override public void close() {
        if (program!=0) glDeleteProgram(program);
        if (vao!=0) glDeleteVertexArrays(vao);
        if (vertexBuffer!=0) glDeleteBuffers(vertexBuffer);
        if (atlasTexture!=0) glDeleteTextures(atlasTexture);
        if (framebuffer!=0) glDeleteFramebuffers(framebuffer);
        if (color!=0) glDeleteRenderbuffers(color);
        if (depth!=0) glDeleteRenderbuffers(depth);
    }
}
