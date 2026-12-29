package dev.eotp.core.integration.revelation;

import java.nio.IntBuffer;
import java.util.LinkedHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryStack;
import static org.lwjgl.opengl.GL33C.*;

/** The two world passes sample this single shared material. Bake only visible styles. */
final class PillarOrbGpu implements AutoCloseable {
    static final int SIZE=288;
    private int framebuffer,vao,noiseTexture,waveTexture;
    // Two clocks can look at different points in the loop. Retain only a few upcoming frames
    // per clock, and cancel queued stale work after a camera cut or recipe-page change.
    private final LinkedHashMap<Integer,CompletableFuture<int[]>> ready=new LinkedHashMap<>(12,.75f,true);
    private final ExecutorService painter=Executors.newSingleThreadExecutor(r->{
        Thread thread=new Thread(r,"EOTP ocean breakers");thread.setDaemon(true);return thread;
    });
    private final ThreadLocal<PillarWaves> waves=ThreadLocal.withInitial(PillarWaves::new);
    void prefetchWaves(int frame){
        request(frame);
        for(int i=1;i<=3;i++)request((frame+i)%96);
        while(ready.size()>8){
            var iterator=ready.entrySet().iterator();
            var stale=iterator.next();stale.getValue().cancel(false);iterator.remove();
        }
    }
    private CompletableFuture<int[]> request(int frame){
        return ready.computeIfAbsent(frame,f->CompletableFuture.supplyAsync(()->{
            int[] painted=waves.get().at(f);
            int texels=PillarWaves.WIDTH*PillarWaves.HEIGHT*2*(f>=88?2:1);
            return java.util.Arrays.copyOf(painted,texels);
        },painter));
    }
    private IntBuffer waveUpload;

    private static int inputTexture() {
        int texture=glGenTextures();
        glBindTexture(GL_TEXTURE_2D,texture);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_NEAREST);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_NEAREST);
        return texture;
    }
    private void init(){
        vao=glGenVertexArrays();
        framebuffer=glGenFramebuffers();
        noiseTexture=inputTexture();
        float[] seeds=new float[64*64];
        for(int y=0;y<64;y++)for(int x=0;x<64;x++){
            double hash=Math.sin((x-32)*127.1+(y-32)*311.7)*43758.5453;
            seeds[y*64+x]=(float)(hash-Math.floor(hash));
        }
        glTexImage2D(GL_TEXTURE_2D,0,GL_R32F,64,64,0,GL_RED,GL_FLOAT,seeds);
    }
    private boolean updateWaves(int frame){
        prefetchWaves(frame);
        int[] wave=request(frame).getNow(null);
        if(wave==null) return false;
        if(waveUpload==null){
            waveUpload=BufferUtils.createIntBuffer(PillarWaves.WIDTH*PillarWaves.HEIGHT*4);
            waveTexture=inputTexture();
            glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,PillarWaves.WIDTH*2,PillarWaves.HEIGHT*2,0,GL_BGRA,GL_UNSIGNED_INT_8_8_8_8_REV,0L);
        }
        glBindTexture(GL_TEXTURE_2D,waveTexture);
        waveUpload.clear().put(wave).flip();
        glTexSubImage2D(GL_TEXTURE_2D,0,0,0,PillarWaves.WIDTH*2,wave.length/(PillarWaves.WIDTH*2),
                GL_BGRA,GL_UNSIGNED_INT_8_8_8_8_REV,waveUpload);
        return true;
    }

    boolean draw(int program,int target,int tier,int frame){
        return paint(program,target,tier,frame,-1f);
    }
    void drawRay(int program,int target,int tier,float phase){
        paint(program,target,tier,0,phase);
    }
    private boolean paint(int program,int target,int tier,int frame,float phase){
        boolean ray=phase>=0;
        int oldFbo=glGetInteger(GL_DRAW_FRAMEBUFFER_BINDING),oldVao=glGetInteger(GL_VERTEX_ARRAY_BINDING);
        int oldProgram=glGetInteger(GL_CURRENT_PROGRAM),unit=glGetInteger(GL_ACTIVE_TEXTURE);
        int row=glGetInteger(GL_UNPACK_ROW_LENGTH),xs=glGetInteger(GL_UNPACK_SKIP_PIXELS),ys=glGetInteger(GL_UNPACK_SKIP_ROWS);
        int pbo=glGetInteger(GL_PIXEL_UNPACK_BUFFER_BINDING);
        boolean depth=glIsEnabled(GL_DEPTH_TEST),blend=glIsEnabled(GL_BLEND),cull=glIsEnabled(GL_CULL_FACE);
        boolean scissor=glIsEnabled(GL_SCISSOR_TEST),stencil=glIsEnabled(GL_STENCIL_TEST),srgb=glIsEnabled(GL_FRAMEBUFFER_SRGB);
        glActiveTexture(GL_TEXTURE1);
        int old1=glGetInteger(GL_TEXTURE_BINDING_2D);
        glActiveTexture(GL_TEXTURE0);
        int old0=glGetInteger(GL_TEXTURE_BINDING_2D);
        try(var stack=MemoryStack.stackPush()){
            var viewport=stack.mallocInt(4);glGetIntegerv(GL_VIEWPORT,viewport);
            var mask=stack.malloc(4);glGetBooleanv(GL_COLOR_WRITEMASK,mask);
            try{
                glBindBuffer(GL_PIXEL_UNPACK_BUFFER,0);
                glPixelStorei(GL_UNPACK_ROW_LENGTH,0);
                glPixelStorei(GL_UNPACK_SKIP_PIXELS,0);
                glPixelStorei(GL_UNPACK_SKIP_ROWS,0);
                if(framebuffer==0)init();
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER,framebuffer);
                glFramebufferTexture2D(GL_DRAW_FRAMEBUFFER,GL_COLOR_ATTACHMENT0,GL_TEXTURE_2D,target,0);
                if(glCheckFramebufferStatus(GL_DRAW_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)
                    throw new IllegalStateException("Incomplete ritual orb material target");
                boolean wavesReady=ray || tier!=1 || updateWaves(frame);
                if(ray || tier!=1 || !wavesReady)glBindTexture(GL_TEXTURE_2D,noiseTexture);
                glActiveTexture(GL_TEXTURE1);
                glBindTexture(GL_TEXTURE_2D,noiseTexture);
                glViewport(0,0,ray?256:SIZE,ray?64:SIZE);
                glDisable(GL_DEPTH_TEST);glDisable(GL_BLEND);glDisable(GL_CULL_FACE);
                glDisable(GL_SCISSOR_TEST);glDisable(GL_STENCIL_TEST);glDisable(GL_FRAMEBUFFER_SRGB);
                glColorMask(true,true,true,true);
                glUseProgram(program);
                glBindVertexArray(vao);
                glUniform1i(glGetUniformLocation(program,"Tier"),tier);
                if(ray){
                    glUniform1f(glGetUniformLocation(program,"Phase"),phase);
                }else{
                    glUniform1i(glGetUniformLocation(program,"Frame"),frame);
                    glUniform1i(glGetUniformLocation(program,"WavesReady"),wavesReady?1:0);
                    glUniform1i(glGetUniformLocation(program,"Waves"),0);
                }
                glUniform1i(glGetUniformLocation(program,"Seeds"),1);
                glDrawArrays(GL_TRIANGLES,0,3);
                return wavesReady;
            }finally{
                glBindFramebuffer(GL_DRAW_FRAMEBUFFER,oldFbo);
                glViewport(viewport.get(0),viewport.get(1),viewport.get(2),viewport.get(3));
                glColorMask(mask.get(0)!=0,mask.get(1)!=0,mask.get(2)!=0,mask.get(3)!=0);
                glBindVertexArray(oldVao);glUseProgram(oldProgram);
                glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,old0);
                glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,old1);
                glActiveTexture(unit);
                glPixelStorei(GL_UNPACK_ROW_LENGTH,row);glPixelStorei(GL_UNPACK_SKIP_PIXELS,xs);glPixelStorei(GL_UNPACK_SKIP_ROWS,ys);
                glBindBuffer(GL_PIXEL_UNPACK_BUFFER,pbo);
                restore(GL_DEPTH_TEST,depth);restore(GL_BLEND,blend);restore(GL_CULL_FACE,cull);
                restore(GL_SCISSOR_TEST,scissor);restore(GL_STENCIL_TEST,stencil);restore(GL_FRAMEBUFFER_SRGB,srgb);
            }
        }
    }
    private static void restore(int capability,boolean enabled){if(enabled)glEnable(capability);else glDisable(capability);}
    @Override public void close(){
        painter.shutdownNow();ready.clear();
        if(vao!=0)glDeleteVertexArrays(vao);
        if(framebuffer!=0)glDeleteFramebuffers(framebuffer);
        if(noiseTexture!=0)glDeleteTextures(noiseTexture);
        if(waveTexture!=0)glDeleteTextures(waveTexture);
    }
}
