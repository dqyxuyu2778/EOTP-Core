package dev.eotp.core.integration.voidschool;

import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;

/**
 * Score of independent emitters. No vertex stream, image frames, or cross-stage history.
 * The only authored spatial inputs are sparse centreline knots in the R12 lens basis.
 * Runtime evaluates pressure, calligraphy, particle motion and the depth silhouette.
 */
final class FuriosoInk {
    interface Sink {
        void material(int texture);
        void vertex(float x, float y, float z, int argb, float u, float v, int kind, int a, int b, int c);
    }
    enum Type {
        CARD(13,1), TIP(16,0), LINE(14,0), THORN(10,0), SEAL(7,1), BURST(11,1),
        SNOW(11,2), WIND(8,1), JET(11,2), JET_MIST(11,2), CUT(6,7), RIBBON(0,3);
        final int arguments, settings;
        Type(int arguments, int settings){this.arguments=arguments; this.settings=settings;}
    }
    record Brush(Type type,int[] config,float[] noise) {}
    private record Knot(int at,float[] values,byte[] samples,float[] controls) {}
    private final Track[][] active;
    private final float[][] lens;
    // A client rendering pass is synchronous and confined to the render thread.
    private final FuriosoPens pens = new FuriosoPens();

    private static int bounded(int x,int max) throws IOException {
        if(x<0||x>max)throw new IOException("Invalid Furioso value "+x);
        return x;
    }
    private static float finite(float v) throws IOException {
        if(!Float.isFinite(v) || Math.abs(v)>65504)throw new IOException("Invalid optical input");
        return v;
    }
    private static float[] floats(DataInputStream in,int n)throws IOException{
        float[] out=new float[n]; for(int i=0;i<n;i++)out[i]=finite(in.readFloat());return out;
    }
    private static float half(DataInputStream in)throws IOException{
        return finite(Float.float16ToFloat(in.readShort()));
    }
    static float mix(float a,float b,float t) {return a+(b-a)*t;}

    private static final class Track {
        final Brush brush;
        final int first, slot, level, last, samples, stride, channels;
        final Knot[] keys;
        final boolean linearU;
        Track(DataInputStream in,Brush[] palette,int frames)throws IOException{
            brush=palette[bounded(in.readUnsignedShort(),palette.length-1)];
            first=bounded(in.readUnsignedShort(),frames-1);
            slot=bounded(in.readUnsignedShort(),1023);
            level=in.readByte();
            int count=bounded(in.readUnsignedShort(),frames);
            if(count<1)throw new IOException("Empty emitter");
            keys=new Knot[count];
            int scalars=brush.type.arguments,changes=in.readUnsignedShort();
            float[] base=floats(in,scalars);
            boolean cut=brush.type==Type.CUT;
            stride=cut?7:brush.type==Type.RIBBON?12:0;
            samples=stride==0?0:bounded(in.readUnsignedByte(),128);
            int mask=stride==0?0:in.readUnsignedShort();
            channels=mask&0x7fff;linearU=(mask&0x8000)!=0;
            int variables=stride==0?0:in.readUnsignedShort();
            if(stride>0 && (samples<2 || samples!=brush.config[cut?1:2] ||
                    (channels|variables)>=(1<<stride) || (channels&variables)!=0))
                throw new IOException("Invalid nib channels");
            float[] constant=floats(in,stride);
            int prev=-1;
            for(int k=0;k<count;k++){
                int time=bounded(in.readUnsignedShort(),frames-1);
                if(time<=prev || (k==0&&time!=first))throw new IOException("Bad emitter clock");
                prev=time;
                float[] data=new float[scalars+stride];
                for(int i=0;i<scalars;i++)data[i]=(changes>>i&1)!=0 ? finite(in.readFloat()):base[i];
                for(int i=0;i<stride;i++)data[i+scalars]=(variables>>i&1)!=0 ? half(in):constant[i];
                byte[] knots=null;float[] control=null;
                if(stride!=0){
                    int n=bounded(in.readUnsignedByte(),samples);
                    knots=new byte[n];in.readFully(knots);
                    if(n<2||knots[0]!=0||knots[n-1]!=samples-1)throw new IOException("Invalid ribbon endpoints");
                    for(int j=1;j<n;j++)if(knots[j]<=knots[j-1])throw new IOException("Invalid ribbon order");
                    control=new float[n*Integer.bitCount(channels)];
                    int stop=0;
                    for(int j=0;j<stride;j++)if((channels>>j&1)!=0){
                        for(int i=0;i<n;i++)control[stop++]=j<3?in.readShort()/64f:half(in);
                    }
                }
                keys[k]=new Knot(time,data,knots,control);
            }
            last=prev;
        }

        // One pass along the untouched middle rail; the sides are generated from tangents
        // by the nib, after temporal interpolation. No two rolls share their path state.
        void expand(Knot key,float[] buf) {
            int d=brush.type.arguments;
            System.arraycopy(key.values,0,buf,0,d);
            if(stride==0)return;
            int ptr=0,n=key.samples.length;
            for(int j=0;j<stride;j++){
                int dst=d+j;
                if((channels>>j&1)==0){
                    if(j==11 && linearU) {
                        for(int i=0;i<samples;i++,dst+=stride)buf[dst]=(float)i/(samples-1);
                    } else {
                        for(int i=0;i<samples;i++,dst+=stride)buf[dst]=key.values[d+j];
                    }
                    continue;
                }
                buf[dst]=key.controls[ptr++];dst+=stride;
                for(int k=1;k<n;k++){
                    int steps=key.samples[k]-key.samples[k-1];
                    float a=key.controls[ptr-1],b=key.controls[ptr++];
                    for(int i=1;i<=steps;i++,dst+=stride)buf[dst]=mix(a,b,(float)i/steps);
                }
            }
        }
        void draw(FuriosoPens ctx,float time){
            if(ctx.depth && (brush.type==Type.CARD || brush.type==Type.SEAL || brush.type==Type.JET_MIST))return;
            int l=0,h=keys.length;
            while(l+1<h){int m=(l+h)>>>1;if(keys[m].at<=time)l=m;else h=m;}
            var a=keys[l];
            expand(a,ctx.values);
            if(l+1<keys.length && time>a.at){
                var b=keys[l+1];float u=(time-a.at)/(b.at-a.at);
                expand(b,ctx.next);
                for(int i=0;i<brush.type.arguments+samples*stride;i++)
                    ctx.values[i]=mix(ctx.values[i],ctx.next[i],u);
            }
            ctx.paint(brush);
        }
    }

    FuriosoInk(InputStream stream,int length)throws IOException {
        try(var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream)))) {
            if(in.readInt()!=0x52494e33 || in.readUnsignedShort()!=length)throw new IOException("Invalid R12 score");
            int count=bounded(in.readUnsignedShort(),8192);
            int n=bounded(in.readUnsignedShort(),length);
            lens=new float[length][];
            int last=-1;
            for(int i=0;i<n;i++){
                int t=bounded(in.readUnsignedShort(),length-1);
                if((i==0&&t!=0)||t<=last)throw new IOException("Invalid view");
                lens[t]=floats(in,3);
                if(lens[t][2]<.01f)throw new IOException("Empty view");
                if(i>0)for(int k=last+1;k<t;k++){
                    lens[k]=new float[3];
                    for(int p=0;p<3;p++)lens[k][p]=mix(lens[last][p],lens[t][p],(k-last)/(float)(t-last));
                }
                last=t;
            }
            if(last!=length-1)throw new IOException("Missing closing view");
            Brush[] brushes=new Brush[bounded(in.readUnsignedShort(),1024)];
            Type[] types=Type.values();
            for(int i=0;i<brushes.length;i++){
                var type=types[bounded(in.readUnsignedByte(),types.length-1)];
                if(in.readUnsignedByte()!=type.settings)throw new IOException("Invalid brush settings");
                int[] cfg=new int[type.settings];
                for(int k=0;k<cfg.length;k++)cfg[k]=in.readInt();
                brushes[i]=new Brush(type,cfg,floats(in,bounded(in.readUnsignedShort(),1024)));
            }
            active=new Track[length][];
            var running=new ArrayList<Track>();
            int remaining=count;
            Track next=remaining-->0?new Track(in,brushes,length):null;
            for(int t=0;t<length;t++){
                for(int i=running.size()-1;i>=0;i--)if(running.get(i).last<t)running.remove(i);
                while(next!=null && next.first==t){
                    running.add(bounded(next.slot,running.size()),next);
                    next=remaining-->0?new Track(in,brushes,length):null;
                }
                active[t]=running.toArray(Track[]::new);
            }
            if(next!=null||in.read()!=-1)throw new IOException("Trailing effects");
        }
    }

    Frame sample(float time) {
        if(!Float.isFinite(time)||time<0||time>=active.length)throw new IllegalArgumentException("Furioso clock "+time);
        return new Frame(time);
    }
    final class Frame {
        final float time;
        Frame(float time){this.time=time;}
        void draw(Sink sink,boolean front,boolean depth,float edge){
            int i=(int)time;
            pens.begin(sink,lens[i],lens[Math.min(i+1,lens.length-1)],time-i,edge,depth);
            for(Track tr:active[i])if((tr.level>=0)==front)tr.draw(pens,time);
            pens.end();
        }
    }
}
