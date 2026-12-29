package dev.eotp.core.integration.aoaspells;

import com.mojang.blaze3d.vertex.*;
import dev.eotp.core.EOTPCore;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;
import static dev.eotp.core.integration.aoaspells.ScrollArt.*;
import static java.lang.Math.*;

/** One bounded effect layer. Tracks only actual, loaded Core projections. No repeated world scans. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class ScrollFxClient {
    private static final Map<Integer,Trace> flying=new LinkedHashMap<>();
    private static final ScrollScene scene=new ScrollScene();
    private static final ScrollScene.Groups groups=new ScrollScene.Groups();
    private static ClientLevel world;
    private static final Map<Integer,ScrollScene.Mount> mounts=new HashMap<>();
    /** Capture the real equipped Curios transform after PlayerAnimator, including crouch and body roll. */
    public static void capture(LivingEntity actor, Matrix4f m,float unit){
        if(world==null||scene.size()==0||actor.level()!=world)return;
        var eye=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        V center=vec(eye).plus(m.m30(),m.m31(),m.m32());
        V across=new V(m.m00()/unit,m.m01()/unit,m.m02()/unit);
        V above=new V(-m.m10()/unit,-m.m11()/unit,-m.m12()/unit);
        V back=new V(m.m20()/unit,m.m21()/unit,m.m22()/unit);
        // Inventory, JEI and GUI previews must not replace a world mount.
        if(center.sub(vec(actor.position())).sq()<12.*actor.getScale()*actor.getScale()
                &&abs(across.length()-.9375*actor.getScale())<.15*actor.getScale())
            mounts.put(actor.getId(),new ScrollScene.Mount(center,across,above,back));
    }
    private static V vec(Vec3 v){return new V(v.x,v.y,v.z);}
    private static void attach(ClientLevel level) {
        if(world!=level){world=level;flying.clear();scene.reset();mounts.clear();}
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload event){
        if(event.getLevel()==world)attach(null);
    }
    @SubscribeEvent public static void join(EntityJoinLevelEvent event){
        if(event.getLevel() instanceof ClientLevel c && event.getEntity() instanceof ScrollFlight flight){
            attach(c);flying.put(event.getEntity().getId(),new Trace((Projectile)event.getEntity(),flight));
        }
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent event){
        if(event.getLevel()==world && event.getEntity() instanceof ScrollFlight)flying.remove(event.getEntity().getId());
    }
    static void receive(ScrollCue cue){
        Minecraft mc=Minecraft.getInstance();
        if(!mc.isSameThread()){mc.execute(()->receive(cue));return;}
        attach(mc.level);
        if(world==null)return;
        var loc=cue.marks().isEmpty()?ScrollScene.NONE:new ScrollScene.Pin[cue.marks().size()];
        for(int i=0;i<cue.marks().size();i++){
            var pt=cue.marks().get(i);
            loc[i]=new ScrollScene.Pin(pt.id(),vec(pt.at()));
        }
        scene.add(ScrollStyle.fromWire(cue.design()),cue.event(),cue.owner(),cue.target(),cue.node(),vec(cue.at()),loc,world.getGameTime());
    }
    @SubscribeEvent public static void sample(ClientTickEvent.Post event){
        attach(Minecraft.getInstance().level);
        if(world==null)return;
        mounts.clear();scene.expire(world.getGameTime());
        for(var i=flying.values().iterator();i.hasNext();){
            Trace trace=i.next();
            if(trace.entity.isRemoved()||trace.entity.level()!=world)i.remove();
            else trace.tick();
        }
    }
    private static final class Trace implements ScrollBolts.Path{
        final Projectile entity;
        final ScrollFlight flight;
        final V[] tail=new V[6];
        int valid,last=-1;
        V head;
        double part;
        Trace(Projectile entity,ScrollFlight flight){this.entity=entity;this.flight=flight;}
        void tick(){
            if(last==entity.tickCount||entity.tickCount==0)return;
            V prev=vec(entity.getPosition(0));
            if(valid>0 && prev.sub(tail[0]).sq()>18.*18.)valid=0;
            System.arraycopy(tail,0,tail,1,Math.min(tail.length-1,valid));
            tail[0]=prev;last=entity.tickCount;valid=Math.min(tail.length,valid+1);
        }
        @Override public V at(double before){
            if(before<=0. || valid==0)return head;
            if(before<part)return head.to(tail[0],before/max(part,.0001));
            double f=before-part;int lo=(int)f;
            if(lo+1>=valid)return tail[valid-1];
            return tail[lo].to(tail[lo+1],f-lo);
        }
        void render(ScrollArt canvas,float partial){
            ScrollStyle s=flight.design();
            if(s==null||entity.isRemoved()||entity.isInvisible())return;
            part=partial;head=vec(entity.tickCount==0?entity.position():entity.getPosition(partial));
            double dist=canvas.eye.sub(head).sq();
            if(dist>96*96||!Double.isFinite(dist))return;
            boolean ring=flight.gate()>=0,root=flight.root();
            V delta=vec(entity.getDeltaMovement());
            if(!Double.isFinite(delta.sq()))return;
            Entity owner=entity.getOwner();
            if(!groups.accept(s,owner==null?0:owner.getId(),head,ring,root||delta.sq()<.004))return;
            double alpha=ease((sqrt(dist)-.26)/.77),age=entity.tickCount+(double)partial;
            if(alpha<.012)return;
            if(root)ScrollImpacts.briar(canvas,head.up(.019),age,entity.getId(),ring,alpha);
            else ScrollBolts.flight(canvas,s,this,delta,age,ring,flight.fragment(),entity.getId(),alpha);
        }
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES||AoAMissileClient.fx==null)return;
        Minecraft mc=Minecraft.getInstance();
        attach(mc.level);
        if(world==null || (scene.size()==0&&flying.isEmpty()))return;
        var cam=e.getCamera();
        float partial=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        V eye=vec(cam.getPosition()),up=vec(new Vec3(cam.getUpVector())),look=vec(new Vec3(cam.getLookVector()));
        V right=look.cross(up).unit(X);
        groups.begin();
        var frame=new Batch(mc.renderBuffers().bufferSource(),e.getPoseStack().last().pose(),eye);
        ScrollArt canvas=new ScrollArt(frame,eye,right,up);
        var cache=new HashMap<Integer,ScrollScene.Actor>();
        ScrollScene.Actors actors=id->cache.computeIfAbsent(id,key->{
            if(!(world.getEntity(key) instanceof LivingEntity actor))return null;
            boolean fp=cam.getEntity()==actor&&!cam.isDetached();
            return new ScrollScene.Actor(vec(actor.getPosition(partial)),vec(actor.getViewVector(partial)),
                toRadians(Mth.rotLerp(partial,actor.yBodyRotO,actor.yBodyRot)),fp,actor.isInvisible(),actor.getScale(),actor.isCrouching(),mounts.get(key));
        });
        scene.draw(canvas,world.getGameTime(),partial,actors);
        for(Trace trace:flying.values()){
            if(canvas.count>=MAX_QUADS)break;
            trace.render(canvas,partial);
        }
        frame.end();mounts.clear();
    }

    /** Full resolution, normal world depth for both passes. Only solid fragments write a cloud/weather mask. */
    private static final class Batch implements ScrollArt.Sink {
        private static final V[] solid=new V[MAX_QUADS*4];
        private static final int[] params=new int[MAX_QUADS*5];
        final MultiBufferSource.BufferSource source;
        final Matrix4f matrix;
        final V eye;
        VertexConsumer writer;
        int quads;
        Batch(MultiBufferSource.BufferSource source,Matrix4f matrix,V eye){
            this.source=source;this.matrix=matrix;this.eye=eye;
        }
        @Override public void put(V a,V b,V c,V d,int rgb,int alpha,int mode,int x,int y,int z){
            if(writer==null)writer=source.getBuffer(Ink.COLOR);
            int color=rgb|(alpha<<24);
            face(a,b,c,d,color,mode,x,y,z,0);
            if(alpha<184)return;
            int i=quads*4,j=quads*5;
            solid[i]=a;solid[i+1]=b;solid[i+2]=c;solid[i+3]=d;
            params[j]=color;params[j+1]=mode;params[j+2]=x;params[j+3]=y;params[j+4]=z;
            quads++;
        }
        void face(V a,V b,V c,V d,int color,int mode,int x,int y,int z,int pass){
            V n=b.sub(a).cross(c.sub(a)).unit(Y);
            vertex(a,pass,0,color,mode,x,y,z,n);vertex(b,pass+1,0,color,mode,x,y,z,n);
            vertex(c,pass+1,1,color,mode,x,y,z,n);vertex(d,pass,1,color,mode,x,y,z,n);
        }
        void vertex(V p,int u,int v,int rgba,int mode,int x,int y,int z,V n){
            writer.addVertex(matrix,(float)(p.x()-eye.x()),(float)(p.y()-eye.y()),(float)(p.z()-eye.z()))
                    .setColor(rgba).setUv(u,v).setUv1(mode,x).setUv2(y,z).setNormal((float)n.x(),(float)n.y(),(float)n.z());
        }
        void end(){
            if(writer==null)return;
            source.endBatch(Ink.COLOR);
            if(quads==0)return;
            writer=source.getBuffer(Ink.COVER);
            for(int k=0;k<quads;k++){
                int i=k*4,j=k*5;
                face(solid[i],solid[i+1],solid[i+2],solid[i+3],params[j],params[j+1],params[j+2],params[j+3],params[j+4],2);
            }
            Arrays.fill(solid,0,quads*4,null);
            source.endBatch(Ink.COVER);
        }
    }
    private static final class Ink extends RenderType{
        private Ink(){super("unused",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,256,false,false,()->{},()->{});}
        static final RenderType COLOR=layer(false), COVER=layer(true);
        static RenderType layer(boolean mask){
            return create(mask?"eotp_scroll_depth":"eotp_scroll_ink",DefaultVertexFormat.NEW_ENTITY,
                VertexFormat.Mode.QUADS,262144,false,!mask,CompositeState.builder()
                    .setShaderState(new ShaderStateShard(()->AoAMissileClient.fx)).setCullState(NO_CULL)
                    .setTransparencyState(mask?NO_TRANSPARENCY:TRANSLUCENT_TRANSPARENCY)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(mask?DEPTH_WRITE:COLOR_WRITE).createCompositeState(false));
        }
    }
}
