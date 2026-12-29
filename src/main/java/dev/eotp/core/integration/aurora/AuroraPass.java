package dev.eotp.core.integration.aurora;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.nbt.CompoundTag;
import com.mojang.blaze3d.platform.NativeImage;
import dev.eotp.core.client.fx.EffectSurface;
import dev.eotp.core.client.fx.EffectSurface.Program;
import dev.eotp.core.client.fx.EffectSurface.Mesh;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryUtil;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

import static dev.eotp.core.integration.aurora.AuroraMotion.*;
import static dev.eotp.core.client.fx.EffectSurface.bind;
import static org.lwjgl.opengl.GL33C.*;

/** The offline and level passes sample identical world curves, motion tracks and GLSL. */
final class AuroraPass implements AutoCloseable {
    final EffectSurface gpu=new EffectSurface();
    final AuroraRig rig=new AuroraRig();
    final Matrix4f matrix=new Matrix4f(),inverse=new Matrix4f();
    private final int[] tape=new int[5];
    private int atlas,noise,arrow;
    private AuroraEdge spectral;
    private AuroraAscension ascension;
    private AuroraSkyfall skyfall;
    private int accretionNoise;
    private float calm;
    float calm(){return calm;}
    @FunctionalInterface interface TextureSource {NativeImage load(ResourceLocation id) throws IOException;}
    private final float[] bands=new float[24];
    private Program spirit,fang,shaft,fold,gleam,dust,comet,lens,sweep,frost;
    private Mesh body,blade,spear,curtains;
    Vec3 eye;
    private Vec3 point,axis,u,v,lock,heart,anchor,launch,hand;
    private int mode,width,height;
    private float t,crown,frame;
    private String gloss,motion;
    private String shader(String file)throws IOException{
        return EffectSurface.read("aurora/"+file).replace("#include_common",gloss).replace("#include_motion",motion);
    }
    private Program program(String base)throws IOException{
        return gpu.program("aurora/"+base,shader(base+".vert"),shader(base+".frag"));
    }
    void initialize()throws IOException{initialize(AuroraPass::open);}
    void initialize(TextureSource source)throws IOException{
        gpu.prepare();
        motion=EffectSurface.read("aurora/motion.glsl");
        gloss=EffectSurface.read("aurora/gloss.glsl");
        spirit=program("spirit");fang=program("fang");shaft=program("lance");
        gleam=program("feather");fold=program("silk");dust=program("dust");comet=program("comet");
        sweep=program("sweep");frost=program("frost");
        lens=gpu.program("aurora/collapse",shader("full.vert"),shader("collapse.frag"));
        for(int i=1;i<4;i++){Track track=at(i);tape[i]=gpu.table(track.width,track.height,track.table);}
        body=gpu.mesh(spirit,rig.triangles,"xyz st normal rest part",3,2,3,3,3);
        blade=gpu.mesh(fang,BLADE,"pos norm at channel",3,3,2,2);
        spectral=new AuroraEdge(gpu);
        spear=gpu.mesh(shaft,SPEAR,"pos norm layers",3,3,3);
        curtains=gpu.mesh(fold,veil(),"vtx",3);
        noise=gpu.noise(54399);
        makeTextures(source);
    }
    private static float[] veil(){
        int cells=12*204*11+2*339*8+24*139*2;
        float[] result=new float[18*cells];
        int i=0;
        int[] a={0,1,1,0,1,0},b={0,0,1,0,1,1};
        for(int k=0;k<38;k++){
            int w=k<12?204:k<14?339:139,h=k<12?11:k<14?8:2;
            for(int y=0;y<h;y++)for(int x=0;x<w;x++)for(int j=0;j<6;j++){
                result[i++]=(x+a[j])/(float)w;result[i++]=(y+b[j])/(float)h;result[i++]=k;
            }
        }
        return result;
    }
    private static NativeImage open(ResourceLocation key)throws IOException{
        try(InputStream in=Minecraft.getInstance().getResourceManager().open(key)){return NativeImage.read(in);}
    }
    private static int rgb(int abgr){return ((abgr&255)<<16)|(abgr&0xff00)|((abgr>>16)&255);}
    private static void put(ByteBuffer dst,int offset,int rgb,int a){
        dst.put(offset,(byte)(rgb>>>16)).put(offset+1,(byte)(rgb>>>8)).put(offset+2,(byte)rgb).put(offset+3,(byte)a);
    }
    private void makeTextures(TextureSource source)throws IOException{
        var spec=JsonParser.parseString(shader("palette.json")).getAsJsonObject();
        var metals=spec.getAsJsonObject("metals");
        var spiritMap=spec.getAsJsonObject("spirit");
        Map<Integer,Integer> recolor=new HashMap<>(),levels=new HashMap<>();
        int group=0;
        for(var key:metals.entrySet()){
            group++;
            for(var color:key.getValue().getAsJsonObject().entrySet()){
                recolor.put(Integer.parseInt(color.getKey(),16),(group<<24)|Integer.parseInt(color.getValue().getAsString(),16));
            }
        }
        for(var e:spiritMap.getAsJsonObject("ranks").entrySet())levels.put(Integer.parseInt(e.getKey(),16),e.getValue().getAsInt());
        int j=0;
        for(var h:spiritMap.getAsJsonArray("bands")){
            int n=Integer.parseInt(h.getAsString(),16);
            for(int i=2;i>=0;i--)bands[j++]=((n>>>(i*8))&255)/255F;
        }
        int layer=256*256*4;
        ByteBuffer data=MemoryUtil.memCalloc(layer*4);
        try{
            for(int which=0;which<2;which++){
                try(NativeImage src=source.load(which==0?AuroraMaledictusRenderer.ARMOR:AuroraMaledictusRenderer.GHOST)){
                    for(int y=0;y<256;y++)for(int x=0;x<256;x++){
                        int abgr=src.getPixelRGBA(x*src.getWidth()/256,y*src.getHeight()/256);
                        int c=rgb(abgr),alpha=abgr>>>24;
                        int index=layer*which+4*(y*256+x);
                        put(data,index,c,alpha);
                        if(alpha==0)continue;
                        int replace=which==0?recolor.getOrDefault(c,c|0x01000000):
                                (levels.getOrDefault(c,Math.max(c>>>16,Math.max((c>>8)&255,c&255)))<<16)|0xff000000;
                        put(data,index+layer*2,replace,replace>>>24);
                    }
                }
            }
            atlas=gpu.texture();glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D_ARRAY,atlas);
            EffectSurface.sampler(GL_TEXTURE_2D_ARRAY,GL_NEAREST,GL_CLAMP_TO_EDGE);
            glTexImage3D(GL_TEXTURE_2D_ARRAY,0,GL_RGBA8,256,256,4,0,GL_RGBA,GL_UNSIGNED_BYTE,data);
        }finally{MemoryUtil.memFree(data);}
        try(NativeImage img=source.load(AuroraMaledictusRenderer.ARROW)){
            int w=img.getWidth(),h=img.getHeight();
            ByteBuffer pixels=MemoryUtil.memAlloc(4*w*h);
            try{
                for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                    int abgr=img.getPixelRGBA(x,y);
                    put(pixels,(y*w+x)*4,rgb(abgr),abgr>>>24);
                }
                arrow=gpu.texture();bind(2,arrow);EffectSurface.sampler(GL_TEXTURE_2D,GL_NEAREST,GL_CLAMP_TO_EDGE);
                glTexImage2D(GL_TEXTURE_2D,0,GL_RGBA8,w,h,0,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            }finally{MemoryUtil.memFree(pixels);}
        }
    }

    private static float smooth(float a,float b,float q){
        float r=Mth.clamp((q-a)/(b-a),0,1);return r*r*(3-2*r);
    }
    private void transform(AuroraMaledictus boss,RenderLevelStageEvent event,float pt){
        mode=boss.current();
        frame=mode>0?Mth.clamp(boss.frame(pt),0,3.F*DURATION[mode]):3*(boss.tickCount+pt);
        Vec3 base=(mode==0)?boss.getPosition(pt):boss.origin();
        float yaw=mode==0?Mth.rotLerp(pt,boss.yBodyRotO,boss.yBodyRot):boss.angle();
        Vec3 cam=event.getCamera().getPosition();
        eye=local(cam.subtract(base),yaw);
        Vec3 shift=base.subtract(cam);
        matrix.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix())
                .translate((float)shift.x,(float)shift.y,(float)shift.z).rotateY(-yaw*Mth.DEG_TO_RAD);
        if(!boss.isAlive())matrix.rotateZ((float)(Math.PI*.5)*Mth.clamp((boss.deathTime+pt)/18.F,0,1));
    }
    private void attach(){
        matrix.invert(inverse);
        rig.pose(mode,frame,matrix);
        point=heart=hand=launch=Vec3.ZERO;axis=new Vec3(0,0,1);u=new Vec3(1,0,0);v=new Vec3(0,1,0);
        anchor=lock;crown=0;
        if(mode==FANG){
            Track a=at(mode);
            point=a.sample(0,frame);axis=a.sample(1,frame).normalize();
            u=a.sample(4,frame).normalize();v=axis.cross(u).normalize();u=v.cross(axis).normalize();
            hand=point;heart=a.sample(3,frame);
        }else if(mode==HORIZON){
            Track a=at(mode);
            point=lance(frame,lock);axis=direction(frame,lock);
            Vec3 normal=a.sample(3,frame).normalize();
            Vec3 desired=a.sample(4,frame).normalize();
            Vec3 about=normal.cross(axis);
            u=desired.add(about.cross(desired)).add(about.cross(about.cross(desired)).scale(1./Math.max(.00001,1.+normal.dot(axis)))).normalize();
            v=axis.cross(u).normalize();u=v.cross(axis).normalize();
            anchor=center(frame,lock);
            hand=a.sample(0,frame);heart=a.sample(1,frame);launch=a.sample(2,LAUNCH_FRAME);
            crown=(float)a.sample(7,frame).x;
        }
    }
    void common(Program p){
        p.start();
        p.matrix("M",matrix);p.matrix("inv",inverse);p.vec("eye",eye);p.pair("screen",width,height);
        p.set("T",t);p.set("mode",mode);p.set("R",crown);
        p.set("noiseLUT",1);p.set("history",3);
        p.vec("hand",hand);p.vec("jpos",point);p.vec("jdir",axis);p.vec("jx",u);p.vec("jy",v);
        p.vec("heart",heart);p.vec("emit",launch);p.vec("anchor",anchor);p.vec("target",lock);
        p.bands("ramp",bands);p.set("floorY",(float)lock.y);
    }
    private void actor(float hp){
        spirit.start();
        spirit.matrix("view",matrix);spirit.vec("eye",eye);spirit.set("atlas",0);
        spirit.matrices("transform",rig.transforms,PATHS.length);spirit.bands("strip",bands);
        spirit.set("held",mode==RAIN?1:mode==SPIN||mode==0?0:-1);
        spirit.set("style",2);
        if(mode==ASCEND)ascension.reflected(spirit);
        else{spirit.vec("focus",Vec3.ZERO);spirit.set("contactLight",0F);spirit.set("castLight",0F);}
        spirit.set("plain",0);spirit.set("health",hp);
        spirit.set("quill",mode==FANG?.19F+.692F*smooth(74,88,frame)*(1-smooth(380,417,frame)):0.F);
        if(mode==SKYFALL)spirit.set("quill",skyfall.quill());
        spirit.set("phase",(.07F+(mode==ASCEND?AuroraClips.beat(t):t)/8)%1F);
        glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D_ARRAY,atlas);
        glDepthMask(true);glEnable(GL_DEPTH_TEST);glDisable(GL_BLEND);
        spirit.set("ghost",0);body.draw();
        glDepthMask(false);glEnable(GL_BLEND);glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);
        spirit.set("ghost",1);body.draw(rig.indicesForGlass);
        glDepthMask(true);glDisable(GL_BLEND);
    }
    private void held(){
        if(mode==FANG){
            common(fang);
            float glint=0;
            for(int j=0;j<STROKES;j++){
                float s=(frame-at(FANG).value(9,j,2)+5)/60F;
                if(s>0)glint+=(float)((1-Math.exp(-s/.041))*Math.exp(-s/.104));
            }
            fang.set("bladeLight",glint);spectral.draw(fang,blade,t);
        }
        if(mode==HORIZON&&t>3.92F&&t<7.64F){
            common(shaft);spear.draw();
        }
    }
    private void nova(){
        glDepthMask(false);glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE);
        if(t>.23F&&t<5.95F){common(fold);curtains.draw();}
        common(dust);gpu.triangles(6,t>6.78F&&t<7.61F?4430:3460);
        if(t>3.96F&&t<7.43F){common(comet);gpu.triangles(480,40);}
        common(lens);lens.set("subdued",0);
    }
    private void others(){
        if(mode==FANG && (frame<37||frame>=417||frame>75&&frame<86))return;
        bind(3,tape[mode]);glDepthMask(false);glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
        common(sweep);
        sweep.set("attachOnly",0);
        gpu.triangles(mode==FANG?864:432,mode==FANG?28:mode==RAIN?100:2);
        if(mode==FANG){
            sweep.set("attachOnly",1);
            gpu.triangles(6*114*8,1);
        }
        if(mode==RAIN){
            glBlendFunc(GL_SRC_ALPHA,GL_ONE_MINUS_SRC_ALPHA);bind(2,arrow);common(gleam);
            gleam.set("sprite",2);gpu.triangles(18,100);
            glBlendFunc(GL_ONE,GL_ONE_MINUS_SRC_ALPHA);
        }
        int landingDust=frame>=290F && frame<329F ? 164 : 0;
        common(frost);gpu.triangles(6,mode==RAIN?2182:mode==SPIN?560:2235+35*21+landingDust);
    }
    void render(RenderLevelStageEvent event,AuroraMaledictus boss) throws IOException{
        var target=Minecraft.getInstance().getMainRenderTarget();
        transform(boss,event,event.getPartialTick().getGameTimeDeltaPartialTick(false));
        var opt=Minecraft.getInstance().options;
        float limit=opt.hideLightningFlash().get()?1F:1F-opt.screenEffectScale().get().floatValue();
        draw(target,mode,frame,eye,boss.ground(),boss.getHealth()/boss.getMaxHealth(),boss.cast(),limit);
    }
    // Read the clock, synchronized cast and view once per frame. Every pass uses this same snapshot.
    void draw(RenderTarget target,int move,float clock,Vec3 camera,Vec3 ground,float hp,
              CompoundTag state,float reducedFlash)throws IOException{
        width=target.width;height=target.height;
        mode=move;frame=clock;t=frame/60.F;eye=camera;lock=ground;calm=reducedFlash;
        attach();
        if(mode==ASCEND){
            if(ascension==null){
                ascension=new AuroraAscension(this);
                accretionNoise=gpu.noise(15080);
            }
            ascension.pose(frame);
        }else if(mode==SKYFALL){
            if(skyfall==null)skyfall=new AuroraSkyfall(this);
            skyfall.prepare(state,frame);
        }
        gpu.start(target);
        bind(1,mode==ASCEND?accretionNoise:noise);
        if(mode==ASCEND)ascension.hand();
        if(mode==SKYFALL)skyfall.opaque();
        actor(hp);held();
        if(mode==ASCEND){
            ascension.emit();
            gpu.composite(target,ascension.lens,ascension.fragmentsVisible()?ascension::afterLens:null,null);
        }else if(mode==SKYFALL){
            skyfall.emit();
            gpu.composite(target,null,null,skyfall.glowing()?skyfall::core:null);
        }else{
            if(mode==HORIZON)nova();
            else if(mode!=0)others();
            gpu.composite(target,mode==HORIZON?lens:null);
        }
    }
    @Override public void close(){gpu.close();}
}
