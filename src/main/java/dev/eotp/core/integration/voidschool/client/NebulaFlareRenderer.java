package dev.eotp.core.integration.voidschool.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.voidschool.NebulaFlareProjectile;
import dev.eotp.core.integration.voidschool.VoidContent;
import dev.eotp.core.integration.voidschool.client.NebulaFlareMesh.*;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;

/** Common scroll/turret projectile. No particles, light sources or damage are spawned here.
 * The ordinary entity pass is empty: the two depth-aware world passes own its entire image. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID, value=Dist.CLIENT)
public final class NebulaFlareRenderer {
    private NebulaFlareRenderer() {}
    private static final Map<NebulaFlareProjectile, History> active = new IdentityHashMap<>();
    private static final List<Hit> hits = new ArrayList<>();
    private static final NebulaFlareMesh frame = new NebulaFlareMesh();
    private static ClientLevel world;
    private static boolean pending;

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(VoidContent.NEBULA_FLARE.get(), NoopRenderer::new);
        NebulaFlareProjectile.setImpactHandler(NebulaFlareRenderer::impact);
    }

    private static void enter(ClientLevel level) {
        if(world==level)return;
        active.clear(); hits.clear(); pending=false;
        frame.begin(NebulaFlareMesh.X,NebulaFlareMesh.Y);
        world=level;
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload e) {
        if(world==e.getLevel()) enter(null);
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) { enter(null); }
    @SubscribeEvent public static void join(EntityJoinLevelEvent e) {
        if(e.getLevel() instanceof ClientLevel level && e.getEntity() instanceof NebulaFlareProjectile p) {
            enter(level);
            active.put(p,new History(p));
        }
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent e) {
        if(e.getLevel()==world && e.getEntity() instanceof NebulaFlareProjectile p) active.remove(p);
    }

    private static P point(Vec3 p) {return new P(p.x,p.y,p.z);}
    private static Vec3 centre(NebulaFlareProjectile p) {return p.getBoundingBox().getCenter();}
    private static final class History {
        final Vec3[] samples=new Vec3[6];
        int tick;
        History(NebulaFlareProjectile p) { samples[0]=centre(p);tick=p.tickCount; }
        void sample(NebulaFlareProjectile p) {
            if(tick==p.tickCount)return;
            System.arraycopy(samples,0,samples,1,samples.length-1);
            samples[0]=centre(p); tick=p.tickCount;
        }
        Trace trace(Vec3 head, Vec3 camera, boolean contact) {
            Trace trace=new Trace(point(head.subtract(camera)));
            // During a partial tick, samples[0] is in the future. A hit has an exact head.
            for(int i=contact?0:1;i<samples.length && samples[i]!=null;i++) {
                if(!trace.append(point(samples[i].subtract(camera))))break;
            }
            return trace;
        }
    }
    private record Hit(History trail, Vec3 centre, P axis, int variant, int key, int flight, double start) {}

    /** Invoked only by the projectile's server-confirmed client event. Keep the last curve after removal. */
    public static void impact(NebulaFlareProjectile p) {
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.level!=p.level())return;
        enter(mc.level);
        History h=active.remove(p);
        if(h==null)h=new History(p);
        Vec3 centre=centre(p);
        if(!Double.isFinite(centre.lengthSqr()))return;
        double now=world.getGameTime()+(double)mc.getTimer().getGameTimeDeltaPartialTick(false);
        if(hits.size()>=48)hits.removeFirst();
        hits.add(new Hit(h,centre,point(p.getDeltaMovement()),p.variant(),p.getId(),p.tickCount,now));
    }

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        enter(Minecraft.getInstance().level);
        if(world==null)return;
        active.keySet().removeIf(p->p.level()!=world || p.isRemoved());
        active.forEach((p,h)->h.sample(p));
        long now=world.getGameTime();
        hits.removeIf(h->now-h.start>NebulaFlareMesh.LIFE+1 || now<h.start-2);
    }

    private static boolean visible(RenderLevelStageEvent e, Vec3 p, double d) {
        return Double.isFinite(d) && d<128*128 && e.getFrustum().isVisible(new AABB(
                p.x-4.7,p.y-4.7,p.z-4.7,p.x+4.7,p.y+4.7,p.z+4.7));
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        boolean first=e.getStage()==RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if(!first && e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        Minecraft mc=Minecraft.getInstance();
        enter(mc.level);
        if(world==null)return;
        if(first) {
            pending=false;
            if(active.isEmpty() && hits.isEmpty())return;
            var cam=e.getCamera();
            var left=cam.getLeftVector(); var up=cam.getUpVector();
            frame.beginCamera(new P(-left.x,-left.y,-left.z),new P(up.x,up.y,up.z));
            Vec3 origin=cam.getPosition();
            float partial=e.getPartialTick().getGameTimeDeltaPartialTick(false);
            boolean low=mc.options.particles().get()!=ParticleStatus.ALL || active.size()+hits.size()>12;
            for(var entry:active.entrySet()) {
                var p=entry.getKey();
                if(p.isRemoved() || p.level()!=world || p.isInvisible())continue;
                Vec3 anchor=centre(p);
                // A late spawn or a teleport can still have a stale interpolation endpoint.
                // Use the synced centre throughout that tick instead of drawing a spurious crossing.
                Vec3 here=p.tickCount==0 || p.getPosition(0).distanceToSqr(p.position())>3.25*3.25
                        ?anchor:p.getPosition(partial).add(0,p.getBbHeight()*.5,0);
                double d=here.distanceToSqr(origin);
                if(!visible(e,here,d))continue;
                Trace path=entry.getValue().trace(here,origin,false);
                double tick=Math.max(0,p.tickCount-1+partial);
                frame.flight(path,point(p.getDeltaMovement()),tick,p.variant(),p.getId(),low || d>28*28);
            }
            double now=world.getGameTime()+(double)partial;
            for(Hit h:hits) {
                double d=h.centre.distanceToSqr(origin);
                if(!visible(e,h.centre,d))continue;
                frame.burst(h.trail.trace(h.centre,origin,true),h.axis,h.flight,
                        Math.max(0,now-h.start),h.variant,h.key,low || d>28*28);
            }
            frame.order();
            draw(e,Pass.STAR,frame.solid);
            pending=!frame.vapour.isEmpty();
        } else if(pending) {
            pending=false;
            draw(e,Pass.WAKE,frame.vapour);
        }
    }
    private static void draw(RenderLevelStageEvent e, RenderType type,List<Face> faces) {
        if(faces.isEmpty())return;
        var buffers=Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out=buffers.getBuffer(type);
        Matrix4f matrix=e.getPoseStack().last().pose();
        for(Face f:faces) {
            vertex(out,matrix,f.a(),f.ca());vertex(out,matrix,f.b(),f.cb());
            vertex(out,matrix,f.c(),f.cc());vertex(out,matrix,f.d(),f.cd());
        }
        buffers.endBatch(type);
    }
    private static void vertex(VertexConsumer out, Matrix4f mat,P p,int argb) {
        out.addVertex(mat,(float)p.x(),(float)p.y(),(float)p.z()).setColor(argb);
    }
    private static final class Pass extends RenderType {
        private Pass(String n,VertexFormat f,VertexFormat.Mode m,int s,boolean c,boolean o,Runnable a,Runnable b) {
            super(n,f,m,s,c,o,a,b);
        }
        static final RenderType STAR=layer("eotp_nebula_star",false), WAKE=layer("eotp_nebula_wake",true);
        private static RenderType layer(String name,boolean soft) {
            return create(name,DefaultVertexFormat.POSITION_COLOR,VertexFormat.Mode.QUADS,65536,false,false,
                CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setOutputState(soft?PARTICLES_TARGET:MAIN_TARGET)
                    .setTransparencyState(soft?TRANSLUCENT_TRANSPARENCY:NO_TRANSPARENCY)
                    .setWriteMaskState(soft?COLOR_WRITE:COLOR_DEPTH_WRITE).createCompositeState(false));
        }
    }
}
