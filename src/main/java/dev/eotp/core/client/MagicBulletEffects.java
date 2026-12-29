package dev.eotp.core.client;

import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.artifice.MagicBulletSignal;
import dev.eotp.core.compat.artifice.MagicBulletGun;
import io.redspace.irons_artifice.api.GunAboutToShootEvent;
import io.redspace.irons_artifice.client.RecoilManager;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.item.FireDelayState;
import io.redspace.irons_artifice.item.GunplayManager;
import io.redspace.irons_artifice.network.packets.ServerboundFireGunPacket;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.network.PacketDistributor;
import dev.eotp.core.client.fx.LiveInk;
import static dev.eotp.core.client.fx.LiveInk.Family.FIREARM;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class MagicBulletEffects {
    private record Plane(String group,int texture,float[] p,float[][] pts,Map<String,float[][]> tracks) {}
    private record Event(MagicBulletSignal data,long time) {}
    private static final List<Event> effects=new ArrayList<>();
    private record Rotor(float start,long time,long first,int hold) {
        float angle(float age) { return start + (float)(Math.PI / 3) * Math.clamp(age / 2f, 0f, 1f); }
    }
    private static final Map<LivingEntity,Rotor> rotors=new WeakHashMap<>();
    static float rotorAngle(LivingEntity shooter,float partial) {
        Rotor rotor=rotors.get(shooter);
        return rotor==null ? 0 : rotor.angle(shooter.level().getGameTime()-rotor.time()+partial);
    }
    static float barrelGlow(LivingEntity owner, float partial) {
        var burst = rotors.get(owner);
        if (owner == null || burst == null) return 0;
        float age = owner.level().getGameTime() - burst.time() + partial;
        return 1 - Math.clamp((age - burst.hold()) / 15f, 0f, 1f);
    }
    static void applyBurstPose(LivingEntity owner,float partial,com.mojang.blaze3d.vertex.PoseStack pose) {
        var burst=rotors.get(owner);
        if (burst==null) return;
        float age=owner.level().getGameTime()-burst.time()+partial;
        float elapsed=owner.level().getGameTime()-burst.first()+partial;
        float weight=Math.clamp(elapsed/7f,0f,1f)*(1-Math.clamp((age-burst.hold())/4f,0f,1f));
        if(weight<=0) return;
        if (io.redspace.irons_artifice.item.GunItem.isScoping(owner)) weight *= .72f;
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(2.3f*weight));
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float)(.85*Math.sin(elapsed*.39))*weight));
    }
    static void drawGatlingFlash(LivingEntity owner, Matrix4f muzzle, MultiBufferSource buffers) {
        var rotor=rotors.get(owner);
        if (owner==null || rotor==null || owner.level()!=Minecraft.getInstance().level) return;
        float partial=Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        GatlingMuzzleFlash.draw(muzzle,buffers,owner.level().getGameTime()-rotor.time()+partial,rotor.time(),owner.level().getGameTime()-rotor.first()+partial,rotor.hold());
    }
    private static Plane[] planes={};
    private static ClientLevel level;
    @EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
    public static final class Resources {
        @SubscribeEvent public static void register(RegisterClientReloadListenersEvent e) {
            e.registerReloadListener((ResourceManagerReloadListener) manager->{
                try(var in=manager.openAsReader(EOTPCore.id("magic_bullet/cast.json"))) {
                    planes=new Gson().fromJson(in,Plane[].class);
                    GatlingMuzzleFlash.reload(manager);
                    GatlingBurstAudio.preload(manager);
                } catch(IOException ex){throw new UncheckedIOException(ex);}
            });
        }
    }
    public static final class Input {
        public static void register() {
            TrinityRevolverRenderer.register();
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Input::requestCharge);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(GatlingBurstAudio::tick);
        }

        private static void requestCharge(GunAboutToShootEvent event) {
            var shooter = event.getEntity();
            if (!shooter.level().isClientSide() || shooter != Minecraft.getInstance().player
                    || !event.getShotProfile().itemStack().is(MagicBulletGun.ITEM.get())) return;

            // Iron sends its request only for FIRED. Forward the validated click, then stop
            // its immediate fire cycle and recoil until the server confirms a real discharge.
            event.setCanceled(true);
            if (level == shooter.level() && effects.stream().anyMatch(effect ->
                    effect.data.phase() == 0 && effect.data.shooter() == shooter.getId())) return;
            PacketDistributor.sendToServer(new ServerboundFireGunPacket(shooter.getLookAngle()));
        }

        private static void applyLocalDischarge(int shooterId) {
            var player = Minecraft.getInstance().player;
            if (player == null || player.getId() != shooterId) return;
            var stack = player.getMainHandItem();
            var gun = MagicBulletGun.ITEM.get();
            if (!stack.is(gun)) return;
            var profile = GunplayManager.compose(player, gun.getGun(), stack);
            float cuePitch = (float) ((profile.value(ShotComponents.FIRE_RATE) + 2.0) / 3.0);
            FireDelayState.start(player, stack, profile.fireDelayTicks(), cuePitch);
            RecoilManager.applyRecoil(profile);
        }

    }

    public static void accept(MagicBulletSignal s) {
        var world=Minecraft.getInstance().level;
        if(world!=level){effects.clear();level=world;}
        if(world==null)return;
        if (s.phase() == MagicBulletGun.TRINITY_SHOT) {
            if (world.getEntity(s.shooter()) instanceof LivingEntity shooter)
                TrinityRevolverRenderer.shot(shooter);
            return;
        }
        if (s.phase() == MagicBulletGun.GATLING_HIT) {
            GatlingBolts.contact(s.vector(),s.origin());
            return;
        }
        if (s.phase() == MagicBulletGun.GATLING_RELEASE) {
            GatlingBurstAudio.remoteRelease(s.shooter());
            return;
        }
        if (s.phase() == 1) Input.applyLocalDischarge(s.shooter());
        if(s.phase()!=2)effects.removeIf(e->e.data.phase()==0 && e.data.shooter()==s.shooter());
        if(s.phase()==MagicBulletGun.GATLING_SHOT) {
            if(world.getEntity(s.shooter()) instanceof LivingEntity shooter) {
                float angle=rotorAngle(shooter,0) % (float)(2*Math.PI);
                long now=world.getGameTime();
                var old=rotors.get(shooter);
                var gun=MagicBulletGun.GATLING.get();
                var stack=shooter.getMainHandItem();
                var profile = stack.is(gun) ? GunplayManager.compose(shooter,gun.getGun(),stack) : null;
                double speed = profile == null ? 1 : 2 * profile.value(ShotComponents.FIRE_RATE)
                        / Math.max(.001, profile.value(ShotComponents.FIRE_DELAY));
                GatlingBurstAudio.shot(shooter, speed);
                int delay = profile == null ? 2 : profile.fireDelayTicks();
                int hold=Math.max(3,delay+1);
                long first=old!=null && now-old.time()<=old.hold()+1 ? old.first() : now;
                rotors.put(shooter,new Rotor(angle,now,first,hold));
            }
            GatlingBolts.accept(s);
            return;
        }
        if(s.phase()<3)effects.add(new Event(s,world.getGameTime()));
    }
    // Keep the authored entry and muzzle-flash rate at the ends. Absorb the
    // removed hold time in the middle without a jump in the rotating sigils.
    private static float chargeFrame(float ticks) {
        float duration = MagicBulletGun.WINDUP_TICKS;
        float u = Math.clamp(ticks / duration, 0f, 1f);
        float ease = u * u * (3f - 2f * u);
        return 46f + 3f * duration * u + (187f - 46f - 3f * duration) * ease;
    }

    private static Vector3f sample(Plane p,String key,float frame,float fallback) {
        float[][] ks=p.tracks.get(key);
        if(ks==null)return new Vector3f(fallback);
        int i=0;while(i+1<ks.length && ks[i+1][0]<=frame)i++;
        float[] a=ks[i];
        Vector3f result=new Vector3f(a[1],a[2],a[3]);
        if(i+1<ks.length && frame>a[0]){
            float[] b=ks[i+1];result.lerp(new Vector3f(b[1],b[2],b[3]),(frame-a[0])/(b[0]-a[0]));
        }
        return result;
    }
    // Muzzle-local layers keep the native hand projection. Contacts, downrange
    // ripples and the far end of the tracer remain in the world projection.
    private static boolean onGun(Plane p) {
        return switch(p.texture) { case 1, 2, 3, 4, 6, 7, 9 -> true; default -> false; };
    }
    private static boolean firstPersonOwner(Minecraft mc, MagicBulletSignal signal) {
        return mc.player != null && mc.getCameraEntity() == mc.player && mc.player.getId() == signal.shooter()
                && mc.options.getCameraType().isFirstPerson() && mc.player.getMainHandItem().is(signal.phase()==MagicBulletGun.GATLING_SHOT ? MagicBulletGun.GATLING.get() : MagicBulletGun.ITEM.get());
    }
    private static final Matrix4f worldClip = new Matrix4f();

    private static final float HAND_SIGIL_SCALE = 0.80f;

    static void drawGatlingSigils(Matrix4f muzzle, MultiBufferSource buffers, float elapsed, float opacity, float radial, float axial) {
        final float frame = 184, unit = .53f / 16f;
        for (Plane q : planes) {
            if (q.texture != 1 && q.texture != 2) continue;
            var scale = sample(q, "scale", frame, 1).mul(1, HAND_SIGIL_SCALE, HAND_SIGIL_SCALE);
            var pos = sample(q, "position", frame, 0);
            var rotation = rotation(q, frame).rotateLocalX(elapsed * (q.texture == 1 ? .035f : -.045f));
            var buffer = FIREARM.draw(buffers,q.texture,1,elapsed/20.);
            for (int j = 0; j < 4; j++) {
                var v = vertex(q, j, scale, pos, rotation);
                buffer.addVertex(muzzle, v.z * unit * radial, (v.y - 1.5f) * unit * radial, (48 + v.x) * unit * axial)
                        .setUv(j == 1 || j == 2 ? 1 : 0, j >= 2 ? 1 : 0)
                        .setColor(255, 255, 255, Math.round(255 * opacity));
            }
        }
    }

    static void drawAtMuzzle(Matrix4f muzzle, MultiBufferSource buffers) {
        Minecraft mc=Minecraft.getInstance();
        if(level==null || level!=mc.level || effects.isEmpty()) return;
        float partial=mc.getTimer().getGameTimeDeltaPartialTick(false);
        for(Event ev:effects) {
            var s=ev.data();
            if(s.phase()>1 || !firstPersonOwner(mc,s)) continue;
            float age=level.getGameTime()-ev.time()+partial;
            boolean charging=s.phase()==0;
            if(age<0 || age>(charging?MagicBulletGun.WINDUP_TICKS+4:73f/3))continue;
            float frame=charging?chargeFrame(age):dischargeFrame(s,age);
            if(frame>261) continue;
            // Exported barrel and planes use the same .53 model pixels per authored unit.
            final float unit=.53f/16f;
            Vector3f end=null;
            if(!charging) {
                Vec3 d=s.vector().subtract(mc.gameRenderer.getMainCamera().getPosition());
                var clip=worldClip.transform(new org.joml.Vector4f((float)d.x,(float)d.y,(float)d.z,1));
                Matrix4f localClip=new Matrix4f(com.mojang.blaze3d.systems.RenderSystem.getProjectionMatrix())
                        .mul(com.mojang.blaze3d.systems.RenderSystem.getModelViewMatrix()).mul(muzzle);
                localClip.invert().transform(clip);
                if(Math.abs(clip.w)>1e-6f && Float.isFinite(clip.w))end=new Vector3f(clip.x,clip.y,clip.z).div(clip.w);
            }
            for(Plane q:planes) {
                if(!onGun(q))continue;
                var scale=sample(q,"scale",frame,1);
                // The three sigils share two layers each. X is the barrel axis.
                if(q.texture==1 || q.texture==2)scale.mul(1f,HAND_SIGIL_SCALE,HAND_SIGIL_SCALE);
                if(scale.lengthSquared()<1e-6)continue;
                var pos=sample(q,"position",frame,0);
                var rot=rotation(q,frame);
                var buf=FIREARM.draw(buffers,q.texture,0,frame/60.);
                for(int j=0;j<4;j++){
                    var v=vertex(q,j,scale,pos,rot);
                    float forward=(-48-v.x)*unit;
                    float x=v.z*unit, y=(v.y-1.5f)*unit, z=-forward;
                    if(q.texture==3 && end!=null && end.z<0 && forward>0){
                        // Leave the muzzle along the barrel before converging on the real shot.
                        float travel=Math.min(1f, forward/-end.z);
                        float bend=travel*travel*(3-2*travel);
                        x+=end.x*bend; y+=end.y*bend; z=Math.max(z,end.z);
                    }
                    buf.addVertex(muzzle,x,y,z).setUv(j==1||j==2?1:0,j>=2?1:0).setColor(-1);
                }
            }
        }
    }
    private static float dischargeFrame(MagicBulletSignal s,float ticks) {
        return s.phase()==MagicBulletGun.GATLING_SHOT ? 190+ticks*7 : 188+ticks*3;
    }
    private static Quaternionf rotation(Plane q,float frame) {
        var r=sample(q,"rotation",frame,0).mul((float)(Math.PI/180));
        return new Quaternionf().rotationZYX(r.z,r.y,r.x);
    }
    private static Vector3f vertex(Plane q,int j,Vector3f scale,Vector3f pos,Quaternionf rot) {
        return new Vector3f(q.pts[j]).sub(q.p[0],q.p[1],q.p[2]).mul(scale).rotate(rot).add(q.p[0],q.p[1],q.p[2]).add(pos);
    }
    @SubscribeEvent public static void draw(RenderLevelStageEvent e) {
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES)return;
        GatlingBolts.draw(e);
        var mc=Minecraft.getInstance();
        if(level!=mc.level){effects.clear();level=mc.level;}
        if(level==null || effects.isEmpty())return;
        float partial=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buffers=mc.renderBuffers().bufferSource();
        worldClip.set(e.getProjectionMatrix()).mul(e.getModelViewMatrix());
        Set<net.minecraft.client.renderer.RenderType> touched=new HashSet<>();
        for(var it=effects.iterator();it.hasNext();){
            Event ev=it.next();var s=ev.data;
            float ageTicks=level.getGameTime()-ev.time+partial;
            float age=ageTicks*3;
            boolean charging=s.phase()==0, hit=s.phase()==2;
            if(charging ? ageTicks > MagicBulletGun.WINDUP_TICKS + 4 : age > (hit ? 36 : 73)){it.remove();continue;}
            Vec3 origin=s.origin(),dir=s.vector();double limit=Double.POSITIVE_INFINITY;
            if(charging){
                if(!(level.getEntity(s.shooter()) instanceof LivingEntity owner)||!owner.isAlive()||
                   !net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(owner.getMainHandItem().getItem()).equals(EOTPCore.id("magic_bullet"))){it.remove();continue;}
                origin=owner.getEyePosition(partial);
                dir=owner.getViewVector(partial);
            } else if(!hit){dir=s.vector().subtract(origin);limit=dir.length();}
            dir=dir.normalize();if(dir.lengthSqr()<.5)dir=new Vec3(0,0,1);
            Vec3 side=dir.cross(new Vec3(0,1,0)).normalize();
            if(side.lengthSqr()<.5)side=new Vec3(1,0,0);
            Vec3 up=side.cross(dir).normalize();
            if(!hit){
                double front=Math.min(.83,limit*.65);
                origin=origin.add(dir.scale(front)).add(up.scale(-.13)).add(side.scale(.13));limit-=front;
            }
            Vec3 base=origin.subtract(e.getCamera().getPosition());
            float frame=charging ? chargeFrame(ageTicks) : hit ? 191+age : dischargeFrame(s,ageTicks);
            if(frame>261 && !hit){it.remove();continue;}
            for(Plane q:planes){
                if(q.group.equals("hit")!=hit)continue;
                if(!hit && onGun(q) && (s.phase()==MagicBulletGun.GATLING_SHOT || firstPersonOwner(mc,s)))continue;
                var scale=sample(q,"scale",frame,1);
                if(scale.lengthSquared()<1e-6)continue;
                var pos=sample(q,"position",frame,0);var rotation=rotation(q,frame);
                var layer=FIREARM.type(false);
                var buf=FIREARM.draw(buffers,q.texture,0,frame/60.);touched.add(layer);
                for(int j=0;j<4;j++){
                    var v=vertex(q,j,scale,pos,rotation);
                    // X is the approved model's longitudinal axis; cap the shot at world geometry.
                    double forward=((hit?-231:-48)-v.x)*.045;
                    if(!hit && !charging)forward=Math.min(forward,limit);
                    Vec3 world=base.add(dir.scale(forward)).add(up.scale((v.y-1.5)*.045)).add(side.scale(v.z*.045));
                    buf.addVertex(e.getPoseStack().last().pose(),(float)world.x,(float)world.y,(float)world.z)
                      .setUv(j==1||j==2?1:0,j>=2?1:0).setColor(-1);
                }
            }
        }
        touched.forEach(buffers::endBatch);
    }
}
