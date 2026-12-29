package dev.eotp.core.integration.voidschool.client;

import java.io.*;
import java.nio.*;
import java.util.Objects;
import java.util.zip.CRC32;
import java.util.zip.GZIPInputStream;
import org.lwjgl.system.MemoryUtil;

/** The asset only contains geometry, bones, camera keys and a sparse sky. No pre-rendered images. */
final class StarfallScene implements AutoCloseable {
    static final int SAMPLES=618, STRIDE=900, FPS=30;
    private static final ByteOrder ORDER=ByteOrder.LITTLE_ENDIAN;
    private static final int MAX_BYTES=12<<20;
    final ByteBuffer dragon,skin,land,stars;
    final ByteBuffer[] terrains=new ByteBuffer[6];
    final int skinW,skinH;
    private final FloatBuffer frames;
    private final long low,high,incLow,incHigh;
    private final int noiseCrc;
    private ByteBuffer raw;

    @FunctionalInterface interface Resource {
        InputStream open(String file) throws IOException;
        default String source(String name) throws IOException {
            try(var in=open(name)) { return new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8); }
        }
    }

    StarfallScene(Resource source) throws IOException {
        try (var in=new GZIPInputStream(Objects.requireNonNull(source.open("sovereign.abm.gz")),65536)) {
            raw=MemoryUtil.memAlloc(MAX_BYTES).order(ORDER);
            byte[] scratch=new byte[65536];
            for(int n;(n=in.read(scratch))!=-1;) raw.put(scratch,0,n);
            raw.flip();
            if (raw.getInt()!=0x33594241) throw new IOException("Bad Starfall asset");
            dragon=take(4*17*4);
            skinW=raw.getInt();skinH=raw.getInt();
            skin=take(4);
            if(skinW!=512 || skinH!=512 || skin.remaining()!=skinW*skinH*4) throw new IOException("Bad sovereign skin");
            land=take(6*4*4);
            for(int i=1;i<=5;i++) terrains[i]=take(16*4);
            stars=take(8);
            low=raw.getLong();high=raw.getLong();incLow=raw.getLong();incHigh=raw.getLong();
            noiseCrc=raw.getInt();
            frames=take(STRIDE*4).asFloatBuffer();
            if(raw.hasRemaining() || frames.remaining()!=SAMPLES*STRIDE || land.remaining()!=6*4*6*4)
                throw new IOException("Incomplete Starfall scene");
        } catch(IOException | RuntimeException e) {
            close();throw e;
        }
    }

    private ByteBuffer take(int multiple) throws IOException {
        int length=raw.getInt();
        if (length<=0 || length>raw.remaining() || length%multiple!=0) throw new IOException("Corrupt Starfall section");
        var slice=raw.slice(raw.position(),length).order(ORDER);
        raw.position(raw.position()+length);
        return slice;
    }

    // Generate the 128³ turbulence field on the client instead of storing 8 MiB of uncompressible noise.
    void noise(ByteBuffer out) throws IOException {
        long a=low,b=high,ml=0x4385df649fccf645L,mh=0x2360ed051fc65da4L;
        out.order(ORDER);
        for(int n=0;n<(1<<20);n++) {
            long next=a*ml+incLow;
            b=b*ml+a*mh+Math.unsignedMultiplyHigh(a,ml)+incHigh+(Long.compareUnsigned(next,incLow)<0?1:0);
            a=next;
            out.putLong(Long.rotateRight(a^b,(int)(b>>>58)));
        }
        out.flip();
        var crc=new CRC32();crc.update(out.duplicate());
        if ((int)crc.getValue()!=noiseCrc) throw new IOException("Starfall volume mismatch");
    }
    void sky(ByteBuffer target) {
        target.order(ORDER);
        for(int j=0;j<stars.limit();j+=8) target.putInt(stars.getInt(j)*4,stars.getInt(j+4));
    }
    void sample(float seconds,float[] frame) {
        float s=Math.clamp(FPS*seconds,0,SAMPLES-1);
        int key=(int)s, start=key*STRIDE, end=Math.min(key+1,SAMPLES-1)*STRIDE;
        float f=s-key;
        // Never interpolate across a hard camera cut, or toward the blank rig after the portal closes.
        if(f<.0001f || frames.get(start)!=frames.get(end)) { frames.get(start,frame); return; }
        int count=key==522?100:STRIDE;
        if (count<STRIDE) frames.get(start,frame);
        for(int i=0;i<count;i++) {
            float v=frames.get(start+i);
            frame[i]=v+(frames.get(end+i)-v)*f;
        }
    }
    @Override public void close() {
        if(raw!=null) { MemoryUtil.memFree(raw);raw=null; }
    }
}
