package dev.eotp.core.integration.voidschool;

import com.google.gson.Gson;
import dev.eotp.core.EOTPCore;
import net.minecraft.resources.ResourceLocation;
import java.io.*;
import java.util.*;
import java.util.zip.InflaterInputStream;

/** Compact world-space film, independently compressed so loading a spell never expands every frame. */
final class FuriosoVisuals {
    static final ResourceLocation INK = EOTPCore.id("textures/void/white.png");
    static final ResourceLocation SKIN = EOTPCore.id("furioso/owner_skin");
    static final int FRAME_COUNT = FuriosoStages.FRAMES;
    private static final int MAX_FRAME_BYTES = 1 << 22;
    record Batch(int kind, ResourceLocation texture, short[] coordinates, short[] uv, int[] colors,
                 float[] transform, float spriteWidth) {}
    private final byte[] file;
    private final int[] offsets;
    private final int start;
    private final ResourceLocation[] materials;
    private final List<Batch> scythe;
    private final Map<Integer,List<Batch>> recent = new LinkedHashMap<>(16,.75f,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Integer,List<Batch>> e) { return size()>12; }
    };

    FuriosoVisuals(byte[] file,InputStream local,int expectedFrames) throws IOException {
        this.file=file;
        var source=new ByteArrayInputStream(file);
        var in=new DataInputStream(source);
        if(in.readInt()!=0x46565831)throw new IOException("Unrecognized Furioso film header");
        int size=in.readInt();
        if(size<=0 || size>65536)throw new IOException("Invalid Furioso material table");
        var names=new Gson().fromJson(new String(in.readNBytes(size),java.nio.charset.StandardCharsets.UTF_8),String[].class);
        if(names==null || names.length==0 || names.length>256)throw new IOException("Invalid Furioso materials");
        materials=new ResourceLocation[names.length];
        for(int i=0;i<names.length;i++) materials[i]=switch(names[i]){
            case "@ink" -> INK;
            case "@skin" -> SKIN;
            default -> ResourceLocation.parse(names[i]);
        };
        int frames=in.readUnsignedShort();
        if(frames!=expectedFrames)throw new IOException("Unexpected Furioso frame count "+frames);
        offsets=new int[frames+1];
        for(int i=0;i<offsets.length;i++){
            offsets[i]=in.readInt();
            if(offsets[i]<0 || (i>0 && offsets[i]<=offsets[i-1]))throw new IOException("Invalid Furioso frame offset");
        }
        start=file.length-source.available();
        if(offsets[0]!=0 || offsets[frames]!=file.length-start)throw new IOException("Truncated Furioso archive");
        scythe=local==null ? List.of() : readBatches(local);
    }
    List<Batch> scythe(){return scythe;}
    List<Batch> frame(int index) {
        var cached=recent.get(index);
        if(cached!=null)return cached;
        try {
            var frames=readBatches(new ByteArrayInputStream(file,start+offsets[index],offsets[index+1]-offsets[index]));
            recent.put(index,frames);
            return frames;
        } catch (IOException ex) {
            throw new UncheckedIOException("Invalid Furioso frame "+index,ex);
        }
    }
    private static short[] shorts(DataInputStream in,int n) throws IOException {
        var out=new short[n];
        for(int i=0;i<n;i++)out[i]=in.readShort();
        return out;
    }
    private List<Batch> readBatches(InputStream compressed) throws IOException {
        byte[] expanded;
        try(var inflate=new InflaterInputStream(compressed)){expanded=inflate.readNBytes(MAX_FRAME_BYTES+1);}
        if(expanded.length>MAX_FRAME_BYTES)throw new IOException("Oversized Furioso frame");
        var in=new DataInputStream(new ByteArrayInputStream(expanded));
        int count=in.readUnsignedShort();
        var out=new ArrayList<Batch>(count);
        for(int i=0;i<count;i++){
            int kind=in.readUnsignedByte(), mat=in.readUnsignedByte(), n=in.readUnsignedShort();
            if(mat>=materials.length||kind>3||n==0)throw new IOException("Invalid Furioso batch");
            short[] xyz=null,uv=null; int[] colors=null; float[] transform=null; float width=0f;
            switch(kind){
                case 0,1 -> {
                    xyz=shorts(in,n*12); colors=new int[n];
                    for(int k=0;k<n;k++)colors[k]=Integer.rotateRight(in.readInt(),8);
                    if(kind==1)uv=shorts(in,n*8);
                }
                case 2 -> {
                    if(n!=1)throw new IOException("Invalid Furioso instance");
                    transform=new float[12]; for(int k=0;k<12;k++)transform[k]=in.readFloat();
                }
                case 3 -> {
                    if(n!=1)throw new IOException("Invalid Furioso sprite");
                    xyz=shorts(in,3); width=in.readUnsignedShort()/512f;
                    colors=new int[]{(in.readUnsignedByte()<<24)|0xffffff};uv=shorts(in,4);
                }
            }
            out.add(new Batch(kind,materials[mat],xyz,uv,colors,transform,width));
        }
        if(in.available()!=0)throw new IOException("Furioso frame has unread data");
        return List.copyOf(out);
    }
}

