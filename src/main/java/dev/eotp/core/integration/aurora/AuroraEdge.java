package dev.eotp.core.integration.aurora;

import dev.eotp.core.client.fx.EffectSurface;
import dev.eotp.core.client.fx.EffectSurface.Program;
import java.io.IOException;
import java.nio.ByteBuffer;
import org.lwjgl.system.MemoryUtil;

import static org.lwjgl.opengl.GL33C.*;

/** R10's 40 native-resolution frames and the three independent animated light channels. */
final class AuroraEdge {
    private final float[] move=new float[12];
    private final float[] offsets;
    private final int strip;

    AuroraEdge(EffectSurface gpu) throws IOException {
        try(var in=AuroraClips.open("spectral",0x4f443130)){
            offsets=AuroraClips.readFloats(in,81*3*3);
            int n=in.readUnsignedShort();
            if(n<=0||n>40*256)throw new IOException("Bad aurora tile count");
            int[] slots=new int[40*256];
            for(int i=0;i<slots.length;i++){
                slots[i]=in.readUnsignedShort();
                if(slots[i]>=n)throw new IOException("Bad aurora tile index");
            }
            byte[] tiles=in.readNBytes(n*1024);
            if(tiles.length!=n*1024||in.read()!=-1)throw new IOException("Invalid aurora tile stream");
            ByteBuffer frame=MemoryUtil.memAlloc(256*256*4);
            try{
                strip=gpu.texture();glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D_ARRAY,strip);
                EffectSurface.sampler(GL_TEXTURE_2D_ARRAY,GL_NEAREST,GL_CLAMP_TO_EDGE);
                glTexImage3D(GL_TEXTURE_2D_ARRAY,0,GL_RGBA8,256,256,40,0,GL_RGBA,GL_UNSIGNED_BYTE,0L);
                for(int f=0;f<40;f++){
                    frame.clear();
                    for(int y=0;y<256;y++)for(int x=0;x<16;x++){
                        int id=slots[f*256+(y/16)*16+x];
                        frame.put(tiles,id*1024+(y%16)*64,64);
                    }
                    glTexSubImage3D(GL_TEXTURE_2D_ARRAY,0,0,0,f,256,256,1,GL_RGBA,GL_UNSIGNED_BYTE,frame.flip());
                }
            }finally{MemoryUtil.memFree(frame);}
        }
    }
    void draw(Program program,EffectSurface.Mesh mesh,float time){
        float pos=(time%8)*10;
        int f=(int)pos;
        for(int i=0;i<9;i++){
            int k=(i/3*81+f)*3+i%3;
            move[3+i]=offsets[k]+(pos-f)*(offsets[k+3]-offsets[k]);
        }
        glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D_ARRAY,strip);
        program.set("strip",0);program.bands("move",move);
        // Only shade the nearest translucent facet. Preserve the opaque world depth.
        glDisable(GL_BLEND);glDepthMask(true);glColorMask(false,false,false,false);
        try{mesh.draw();}
        finally{glColorMask(true,true,true,true);}
        glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        glDepthMask(false);glDepthFunc(GL_EQUAL);
        try{mesh.draw();}
        finally{glDepthFunc(GL_LEQUAL);glDepthMask(true);glDisable(GL_BLEND);}
    }
}
