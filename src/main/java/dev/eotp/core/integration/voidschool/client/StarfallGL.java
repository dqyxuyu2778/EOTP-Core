package dev.eotp.core.integration.voidschool.client;

import java.nio.ByteBuffer;
import org.lwjgl.opengl.GL;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.opengl.GL32C.*;
import static org.lwjgl.opengl.GL33C.*;

/** Isolate the short full-screen scene from Minecraft, post processors and shader packs.
 * Raw GL state is restored before any other RenderSystem call can read its cached bindings. */
final class StarfallGL implements AutoCloseable {
    private final int read=glGetInteger(GL_READ_FRAMEBUFFER_BINDING), draw=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING);
    private final int program=glGetInteger(GL_CURRENT_PROGRAM),vao=glGetInteger(GL_VERTEX_ARRAY_BINDING);
    private final int array=glGetInteger(GL_ARRAY_BUFFER_BINDING),rb=glGetInteger(GL_RENDERBUFFER_BINDING);
    private final int unit=glGetInteger(GL_ACTIVE_TEXTURE),unpack=glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
    private final int depthFunc=glGetInteger(GL_DEPTH_FUNC);
    private final boolean depthMask=glGetBoolean(GL_DEPTH_WRITEMASK);
    private final int[] pixel={GL_UNPACK_ALIGNMENT,GL_UNPACK_ROW_LENGTH,GL_UNPACK_IMAGE_HEIGHT,GL_UNPACK_SKIP_ROWS,
            GL_UNPACK_SKIP_PIXELS,GL_UNPACK_SKIP_IMAGES,GL_UNPACK_SWAP_BYTES};
    private final int[] unpackSave=new int[pixel.length];
    private final int[] tests={GL_BLEND,GL_DEPTH_TEST,GL_CULL_FACE,GL_SCISSOR_TEST,
            GL_FRAMEBUFFER_SRGB,GL_STENCIL_TEST,GL_POLYGON_OFFSET_FILL,GL_COLOR_LOGIC_OP,GL_RASTERIZER_DISCARD};
    private final boolean[] enabled=new boolean[tests.length];
    private final boolean samplers=GL.getCapabilities().OpenGL33 || GL.getCapabilities().GL_ARB_sampler_objects;
    private final int[] tex=new int[4], sam=new int[4];
    private final int[] viewport=new int[4];
    private final boolean[] mask=new boolean[4];
    private final int vol;

    StarfallGL() {
        glGetIntegerv(GL_VIEWPORT,viewport);
        try(var stack=MemoryStack.stackPush()){
            ByteBuffer buffer=stack.malloc(4);
            glGetBooleanv(GL_COLOR_WRITEMASK,buffer);
            for(int i=0;i<4;i++) mask[i]=buffer.get(i)!=0;
        }
        for(int i=0;i<4;i++){
            glActiveTexture(GL_TEXTURE0+i);
            tex[i]=glGetInteger(GL_TEXTURE_BINDING_2D);
            if(samplers) {
                sam[i]=glGetInteger(GL_SAMPLER_BINDING);
                glBindSampler(i,0);
            }
        }
        vol=glGetInteger(GL_TEXTURE_BINDING_3D);
        glActiveTexture(GL_TEXTURE0);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER,0);
        for(int i=0;i<pixel.length;i++){
            unpackSave[i]=glGetInteger(pixel[i]);
            glPixelStorei(pixel[i],i==0?1:0);
        }
        for(int i=0;i<tests.length;i++){
            enabled[i]=glIsEnabled(tests[i]);
            glDisable(tests[i]);
        }
        glColorMask(true,true,true,true);
        glDepthMask(true);
        glDepthFunc(GL_LESS);
    }

    void present() {
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);
        int w=viewport[2],h=viewport[3];
        int dw=Math.min(w,h*16/9),dh=Math.min(h,w*9/16);
        if (w-dw>1 || h-dh>1) glClearBufferfv(GL_COLOR,0,new float[]{0,0,0,1});
        glViewport(viewport[0]+(w-dw)/2,viewport[1]+(h-dh)/2,dw,dh);
    }

    @Override public void close() {
        glBindFramebuffer(GL_READ_FRAMEBUFFER,read);
        glBindFramebuffer(GL_DRAW_FRAMEBUFFER,draw);
        glViewport(viewport[0],viewport[1],viewport[2],viewport[3]);
        glUseProgram(program);
        glBindVertexArray(vao);
        glBindBuffer(GL_ARRAY_BUFFER,array);
        glBindBuffer(GL_PIXEL_UNPACK_BUFFER,unpack);
        glBindRenderbuffer(GL_RENDERBUFFER,rb);
        for(int i=0;i<4;i++) {
            glActiveTexture(GL_TEXTURE0+i);
            glBindTexture(GL_TEXTURE_2D,tex[i]);
            if(samplers) glBindSampler(i,sam[i]);
        }
        glBindTexture(GL_TEXTURE_3D,vol);
        glActiveTexture(unit);
        for(int i=0;i<pixel.length;i++) glPixelStorei(pixel[i],unpackSave[i]);
        glColorMask(mask[0],mask[1],mask[2],mask[3]);
        glDepthMask(depthMask);
        glDepthFunc(depthFunc);
        for(int i=0;i<tests.length;i++) {
            if(enabled[i]) glEnable(tests[i]); else glDisable(tests[i]);
        }
    }
}
