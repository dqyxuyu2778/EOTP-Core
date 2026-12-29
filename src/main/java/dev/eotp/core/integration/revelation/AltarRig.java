package dev.eotp.core.integration.revelation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.holy.AetherBeamMesh;
import dev.eotp.core.integration.holy.AetherVolume;
import dev.eotp.core.client.fx.*;
import java.io.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** Playback of compact, texture-batched Blockbench meshes in block units. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID, bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class AltarRig {
    private static final String[] FILES={
        "eye_of_the_storm","singularity",
        "aether_art_neptune_lv1","aether_art_neptune_lv2","aether_art_neptune_lv3","aether_art_neptune_lv4","aether_art_neptune_lv5","aether_art_valkyrie_lv1","aether_art_valkyrie_lv2","aether_art_valkyrie_lv3","aether_art_valkyrie_lv4","aether_art_valkyrie_lv5","aether_art_phoenix"};
    private static volatile Map<String,AltarRig> rigs=Map.of();
    private record Batch(RenderType type,int brush,float[] vertices,AetherBeamMesh beam){}
    private record Track(float[] time,float[] xyz,boolean[] step){
        int left(float t){
            int i=Arrays.binarySearch(time,t);
            return i>=0?i:Math.max(0,-i-2);
        }
        void values(float t,float[] out,int offset,float fallback){
            if(time.length==0){Arrays.fill(out,offset,offset+3,fallback);return;}
            int a=left(t),b=Math.min(a+1,time.length-1);
            float f=a==b||step[a]?0:Math.clamp((t-time[a])/(time[b]-time[a]),0f,1f);
            for(int k=0;k<3;k++)out[offset+k]=xyz[a*3+k]+(xyz[b*3+k]-xyz[a*3+k])*f;
        }
    }
    private static final class Bone {
        final List<Bone> children=new ArrayList<>();
        final Track[] tracks=new Track[3];
        final float[] sample=new float[9];
        String name;
        float x,y,z;
        boolean wind;
        Batch[] batches;
    }
    private final ArrayList<Bone> roots=new ArrayList<>();
    private final float length;
    private AltarRig(ResourceManager manager,String name)throws IOException{
        try(var in=new DataInputStream(new BufferedInputStream(new GZIPInputStream(manager.open(EOTPCore.id("bb_altar/"+name+".rig.gz")))))){
            if(in.readInt()!=0x42425231)throw new IOException("Bad Blockbench rig "+name);
            length=in.readFloat();var all=new Bone[in.readInt()];
            for(int j=0;j<all.length;j++){
                var b=new Bone();all[j]=b;b.name=in.readUTF();b.wind=name.equals("eye_of_the_storm");int parent=in.readInt();
                (parent<0?roots:all[parent].children).add(b);
                b.x=in.readFloat();b.y=in.readFloat();b.z=in.readFloat();
                for(int i=0;i<3;i++){
                    int n=in.readUnsignedShort();float[] time=new float[n],xyz=new float[n*3];boolean[] step=new boolean[n];
                    for(int k=0;k<n;k++){time[k]=in.readFloat();for(int l=0;l<3;l++)xyz[k*3+l]=in.readFloat();step[k]=in.readBoolean();}
                    b.tracks[i]=new Track(time,xyz,step);
                }
                b.batches=new Batch[in.readUnsignedShort()];
                for(int k=0;k<b.batches.length;k++){
                    String key=in.readUTF();
                    boolean dragon=b.name.startsWith("dragon_")||b.name.contains("Mouth");
                    float[] v=new float[Math.multiplyExact(in.readInt(),5)];for(int l=0;l<v.length;l++)v[l]=in.readFloat();
                    boolean spellShaft=name.startsWith("aether_art_") &&
                            (b.name.matches("tide_[0-9]+|lance_[0-9]+_beam") || b.name.equals("ritual_gamma_trunk"));
                    if(b.wind&&!dragon)continue;
                    RenderType pass=null;
                    int brush=-1;
                    if(name.startsWith("aether_art_"))brush=material(key);
                    else {
                        var tex=EOTPCore.id("textures/bb_altar/"+key+".png");
                        pass=dragon?RenderType.entityCutoutNoCull(tex):RenderType.entityTranslucentEmissive(tex);
                    }
                    b.batches[k]=new Batch(pass,brush,v,spellShaft?AetherBeamMesh.fromStrip(v):null);
                }
            }
            if(in.read()!=-1)throw new IOException("Trailing rig data "+name);
        }
    }
    // Old mesh ids are stable material slots only. Reading the armature does not
    // look up sprite resources or allocate textures.
    private static int material(String key)throws IOException{
        return switch(key){
            case "9b32d039a4bf2358c11a1b3e" -> 0;
            case "94bdce57ca35ea7af738612c" -> 1;
            case "ad728eb2f00dfb37a23c890f" -> 2;
            case "9c02962b8b1ec12154d1599b" -> 3;
            case "8b1b35604ce0e8bf278e9527" -> 4;
            case "214a508b3875b056623bd7ed" -> 5;
            case "4df6e11cd19d05ba73398d44" -> 6;
            case "df5bd9396af2aa65c73d82e1" -> 7;
            case "ef80f50e17b1e23d8f1579fb" -> 8;
            case "fb068afb4f23f60c6b39937d" -> 9;
            case "c4d8a82e0982922fc4e57975" -> 10;
            case "38d0821edfaa4b7f8f8141d4" -> 11;
            case "ccb2ed3107877915fefa7999" -> 12;
            case "f1cd6c0e3902ff8d1b062419" -> 13;
            case "e7070b1795b82044035e3b1b" -> 14;
            case "57063f67ede101972e55809b" -> 15;
            case "1a84129fcd81f884e87d2ab1" -> 16;
            case "b47ddc941e322e5ae80aa90c" -> 17;
            case "8efcb61ae00974005fea8584" -> 18;
            case "2c6e012e7223bc151a8a5b9f" -> 19;
            case "d07344f666c95f3b4520cbc2" -> 20;
            case "f268df2d470b51c70480570f" -> 21;
            case "be4ec52d00785ed781cac1e6" -> 22;
            case "d8c611b60860bae507c439d3" -> 23;
            case "3afd22c2812bb88f623f92b9" -> 24;
            case "cabed2fb52c99d6a4c6f3c9f" -> 25;
            case "8f3b9f87bb3a1831484e9e59" -> 26;
            case "9036247ec37219db3c131842" -> 27;
            case "cb84033d470e8be73069a981" -> 28;
            case "7dccae7414b4c3d5e49a120a" -> 29;
            case "488d03fc991c24fc4434f0b4" -> 30;
            case "1e2b316d98e719644bfea333" -> 31;
            case "e21413d76f3a9fb5d003900e" -> 32;
            case "0666222c57020a0235786292" -> 33;
            case "bccdd950fc72feec54881df5" -> 34;
            default -> throw new IOException("Unknown aether art surface "+key);
        };
    }
    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent event){
        event.registerReloadListener((ResourceManagerReloadListener)manager->{
            var next=new HashMap<String,AltarRig>();
            for(String id:FILES)try{next.put(id,new AltarRig(manager,id));}catch(IOException ex){throw new UncheckedIOException("Loading "+id,ex);}
            rigs=Map.copyOf(next);
        });
    }
    public static void draw(String name,PoseStack pose,MultiBufferSource source,double seconds){
        var rig=rigs.get(name);if(rig==null)return;
        boolean ambient=name.equals("singularity");
        double cycle=ambient?Math.floor(seconds/rig.length):0;
        float t=(float)Math.clamp(seconds-cycle*rig.length,0,rig.length);
        for(var b:rig.roots)rig.draw(b,pose,source,t,cycle,null,null);
    }
    /** Uses the reveal cinematic's depth coverage and unlit color passes for the three combat rigs. */
    public static void drawSpell(String name, PoseStack pose, MultiBufferSource source, double seconds, boolean cover, AetherVolume volume) {
        var rig = rigs.get(name);
        if (rig == null) return;
        float time = (float) Math.clamp(seconds, 0, rig.length);
        for (var root : rig.roots) rig.draw(root, pose, source, time, 0, cover,volume);
    }
    private void draw(Bone b,PoseStack p,MultiBufferSource buffers,float time,double cycle,Boolean spellCover,AetherVolume volume){
        float[] v=b.sample;
        b.tracks[2].values(time,v,6,1);
        b.tracks[0].values(time,v,0,0);b.tracks[1].values(time,v,3,0);
        if(Math.max(v[6],Math.max(v[7],v[8]))<.0002f)return;
        var rot=b.tracks[1];if(cycle!=0&&rot.time.length>1)for(int k=0;k<3;k++)
            v[3+k]+=(float)((cycle*(rot.xyz[rot.xyz.length-3+k]-rot.xyz[k]))%360.);
        p.pushPose();p.translate(b.x+v[0],b.y+v[1],b.z+v[2]);
        if(v[5]!=0)p.mulPose(Axis.ZP.rotationDegrees(v[5]));
        if(v[4]!=0)p.mulPose(Axis.YP.rotationDegrees(v[4]));
        if(v[3]!=0)p.mulPose(Axis.XP.rotationDegrees(v[3]));
        p.scale(v[6],v[7],v[8]);
        if(spellCover!=null){
            for(var batch:b.batches){
                int id=batch.brush;
                if(batch.beam!=null){
                    if (spellCover && volume!=null) batch.beam.enqueue(volume,p.last().pose(),id,time,0);
                    continue;
                }
                int seal=switch(id){case 0->0;case 29->1;case 6->2;default->-1;};
                var pass=new InkPass(p,buffers,seal<0?LiveInk.Family.HEAVEN:LiveInk.Family.SEAL,spellCover);
                double t=time;
                if(id>=12&&id<=28){
                    var scale=b.tracks[2];
                    int first=id<22?12:22;
                    double start=scale.time.length>2?scale.time[2]:time;
                    t=Math.max(0,time-start+(id-first)*(first==12?1./30.:.15333));
                    id=first;
                }
                pass.select(seal>=0?seal:id,0,t);
                {
                    float[] a=batch.vertices;
                    for(int j=0;j<a.length;j+=5)pass.vertex(a[j],a[j+1],a[j+2],a[j+3],a[j+4],-1);
                }
            }
        }else for(var batch:b.batches){
            if(batch==null||batch.type==null)continue;
            var out=buffers.getBuffer(batch.type);
            float[] a=batch.vertices;
            for(int j=0;j<a.length;j+=5)out.addVertex(p.last(),a[j],a[j+1],a[j+2]).setColor(-1)
                  .setUv(a[j+3],a[j+4]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(p.last(),0,1,0);
        }
        for(var child:b.children)draw(child,p,buffers,time,cycle,spellCover,volume);
        p.popPose();
    }
    static ResourceLocation sigil(String name){
        return EOTPCore.id("textures/ritual/altar/"+name+".png");
    }
}
