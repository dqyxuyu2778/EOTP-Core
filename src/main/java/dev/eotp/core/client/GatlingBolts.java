package dev.eotp.core.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.eotp.core.compat.artifice.MagicBulletSignal;
import dev.eotp.core.client.fx.LiveInk;
import static dev.eotp.core.client.fx.LiveInk.Family.FIREARM;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;

final class GatlingBolts {
    private static final double LENGTH = 2.975, PER_TICK = 76.0 / 20;
    private record Bolt(Vec3 muzzle, Vec3 direction, double distance, double born) {}
    private static final List<Bolt> bolts = new ArrayList<>();
    private record Contact(Vec3 point, double born) {}
    private static final List<Contact> contacts = new ArrayList<>();
    static void contact(Vec3 direction,Vec3 point) {
        var mc=Minecraft.getInstance();
        enter(mc.level);
        if (level!=null) contacts.add(new Contact(point.subtract(direction.scale(.025)),
                level.getGameTime()+(double)mc.getTimer().getGameTimeDeltaPartialTick(false)));
    }
    private static ClientLevel level;
    private static final Matrix4f inverseCamera = new Matrix4f();
    private static Vec3 handMuzzle;
    private static double handTime;
    private static boolean hasCamera;

    private static void enter(ClientLevel next) {
        if (next != level) {
            level = next;
            bolts.clear();
            contacts.clear();
            handMuzzle = null;
            hasCamera = false;
        }
    }
    // Hand rendering uses a different projection from the world, particularly while scoping.
    static void captureHand(Matrix4f muzzle, float partial) {
        var mc = Minecraft.getInstance();
        if (!hasCamera || mc.level == null || level != mc.level) return;
        var clip = new Vector4f(0, 0, 0, 1).mul(muzzle).mul(RenderSystem.getModelViewMatrix())
                .mul(RenderSystem.getProjectionMatrix()).mul(inverseCamera);
        if (Math.abs(clip.w) < 1e-6 || !clip.isFinite()) return;
        handMuzzle = mc.gameRenderer.getMainCamera().getPosition().add(clip.x / clip.w, clip.y / clip.w, clip.z / clip.w);
        handTime = level.getGameTime() + (double)partial;
    }
    static void accept(MagicBulletSignal shot) {
        var mc = Minecraft.getInstance();
        enter(mc.level);
        if (level == null) return;
        double born = level.getGameTime() + (double)mc.getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 dir = shot.vector().subtract(shot.origin()).normalize();
        if (dir.lengthSqr() < .5) return;
        Vec3 side = dir.cross(new Vec3(0,1,0)).normalize();
        Vec3 start = shot.origin().add(dir.scale(.70)).add(side.scale(.20)).add(0,-.16,0);
        boolean local = mc.player != null && mc.player.getId() == shot.shooter() &&
                mc.getCameraEntity() == mc.player && mc.options.getCameraType().isFirstPerson();
        if (local && handMuzzle != null && born >= handTime - 1 && born - handTime < 2 &&
                handMuzzle.distanceToSqr(shot.origin()) < 25) start = handMuzzle;
        Vec3 path = shot.vector().subtract(start);
        if (path.dot(dir) <= 0) return;
        bolts.add(new Bolt(start, path.normalize(), path.length(), born));
    }
    static void draw(RenderLevelStageEvent event) {
        var mc = Minecraft.getInstance();
        enter(mc.level);
        if (level == null) return;
        inverseCamera.set(event.getProjectionMatrix()).mul(event.getModelViewMatrix()).invert();
        hasCamera = true;
        if (bolts.isEmpty() && contacts.isEmpty()) return;
        var camera = event.getCamera();
        Vec3 eye = camera.getPosition();
        double now = level.getGameTime() + (double)event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buffers = mc.renderBuffers().bufferSource();
        var out = FIREARM.draw(buffers,14,0,now/20.);
        var matrix = event.getPoseStack().last().pose();
        double projectionScale = Math.abs(event.getProjectionMatrix().m11());
        for (var it = bolts.iterator(); it.hasNext();) {
            Bolt b = it.next();
            double head = .08 + Math.max(0, now-b.born) * PER_TICK;
            double tail = Math.max(0,head-LENGTH);
            if (tail >= b.distance) { it.remove(); continue; }
            Vec3 a = b.muzzle.add(b.direction.scale(tail)).subtract(eye);
            Vec3 z = b.muzzle.add(b.direction.scale(Math.min(head,b.distance))).subtract(eye);
            Vec3 normal = b.direction.cross(a).normalize();
            if (normal.lengthSqr() < .5) normal = new Vec3(camera.getLeftVector());
            for (int layer=0; layer<2; layer++) {
                int alpha = layer==0 ? 92 : 255;
                Vec3 lastLo = null, lastHi = null;
                for (int i=0; i<=12; i++) {
                    float u = i/12f;
                    Vec3 c = a.lerp(z,u);
                    double depth = Math.max(.02,c.x*camera.getLookVector().x+c.y*camera.getLookVector().y+c.z*camera.getLookVector().z);
                    double d = Math.clamp((depth-3.6)/3.,0.,1.);
                    double scale = layer==0 ? .76+.26*d : .64+.13*d;
                    double pixels = Math.max(.95,(layer==0 ? 97 : 51)*scale/depth);
                    double radius = pixels*depth/(288*projectionScale)
                            * (.22+.78*smooth(u/.74)) * (1-.68*smooth((u-.84)/.16));
                    Vec3 offset = normal.scale(radius);
                    Vec3 lo=c.subtract(offset), hi=c.add(offset);
                    if (i>0) {
                        vertex(out,matrix,lastLo,(i-1)/12f,0,alpha);
                        vertex(out,matrix,lo,u,0,alpha);
                        vertex(out,matrix,hi,u,1,alpha);
                        vertex(out,matrix,lastHi,(i-1)/12f,1,alpha);
                    }
                    lastLo=lo; lastHi=hi;
                }
            }
        }
        FIREARM.end(buffers,false);
        if (!contacts.isEmpty()) {
            var spark = FIREARM.draw(buffers,6,0,now/20.);
            for (var it=contacts.iterator();it.hasNext();) {
                var hit=it.next();
                double age=Math.max(0,now-hit.born);
                if (age>=.82) { it.remove(); continue; }
                double radius=.135*(1-age/.82);
                Vec3 center=hit.point.subtract(eye);
                Vec3 x=new Vec3(camera.getLeftVector()).scale(radius);
                Vec3 y=new Vec3(camera.getUpVector()).scale(radius);
                vertex(spark,matrix,center.add(x).add(y),0,0,255);
                vertex(spark,matrix,center.subtract(x).add(y),1,0,255);
                vertex(spark,matrix,center.subtract(x).subtract(y),1,1,255);
                vertex(spark,matrix,center.add(x).subtract(y),0,1,255);
            }
            FIREARM.end(buffers,false);
        }
    }
    private static double smooth(double x) { x=Math.clamp(x,0,1); return x*x*(3-2*x); }
    private static void vertex(com.mojang.blaze3d.vertex.VertexConsumer out, Matrix4f m, Vec3 p,float u,float v,int alpha) {
        out.addVertex(m,(float)p.x,(float)p.y,(float)p.z).setUv(u,v).setColor(255,255,255,alpha);
    }
    private GatlingBolts() {}
}
