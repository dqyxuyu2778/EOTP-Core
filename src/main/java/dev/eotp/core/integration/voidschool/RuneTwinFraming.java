package dev.eotp.core.integration.voidschool;

import com.mojang.logging.LogUtils;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.revelation.LiveRitual.CameraPose;
import java.io.DataInputStream;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
public final class RuneTwinFraming {
    private record Shot(float x, float y, float pixelsPerUnit) {}
    private static int lensOwnerId = -1;
    private static double fieldOfView;

    private static final class Samples {
        static final Shot[] SHOTS = read();

        static Shot[] read() {
            var file = RuneTwinFraming.class.getResourceAsStream("/assets/eotp_core/rune_twins/framing.bin");
            try (var in = file == null ? null : new DataInputStream(file)) {
                if (in == null || in.readInt() != 0x52544631 || in.readUnsignedShort() != RuneTwinTimeline.FIRST_FRAME
                        || in.readUnsignedShort() != RuneTwinTimeline.LAST_FRAME)
                    throw new IOException("Invalid rune twin framing track");
                Shot[] shots = new Shot[RuneTwinTimeline.LAST_FRAME - RuneTwinTimeline.FIRST_FRAME + 1];
                for (int i = 0; i < shots.length; i++) {
                    shots[i] = new Shot(in.readShort() / 64f, in.readShort() / 64f, in.readUnsignedShort() / 4096f);
                    if (shots[i].pixelsPerUnit() <= 0) throw new IOException("Invalid framing scale");
                }
                if (in.read() != -1) throw new IOException("Trailing framing data");
                return shots;
            } catch (IOException e) {
                LogUtils.getLogger().error("Cannot load rune twin camera", e);
                return null;
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void rememberFov(ViewportEvent.ComputeFov event) {
        if (!event.usedConfiguredFov()) return;
        var owner = RuneTwinClient.Actors.localSequence(event.getCamera().getEntity());
        lensOwnerId = owner == null ? -1 : owner.getId();
        if (owner != null) fieldOfView = event.getFOV();
    }

    public static CameraPose camera(Entity viewed, float partial) {
        var mc = Minecraft.getInstance();
        if (viewed == null || viewed != mc.player || mc.level == null) return null;
        var seq = RuneTwinClient.Actors.localSequence(viewed);
        if (seq == null || Samples.SHOTS == null) return null;
        int index = (int) seq.frame(partial) - RuneTwinTimeline.FIRST_FRAME;
        Shot shot = Samples.SHOTS[index];

        Vec3 focus = seq.worldPoint(shot.x(), shot.y(), 0);
        Vec3 fromFocus = seq.worldPoint(-.16, .15712, 1).subtract(seq.position()).normalize();
        double fov = Mth.clamp(seq.getId() == lensOwnerId ? fieldOfView : mc.options.fov().get(), 1, 179);
        var window = mc.getWindow();
        double aspect = (double) window.getWidth() / Math.max(1, window.getHeight());
        // The source gate is 320 x 180. Keep both fighters framed on narrower displays.
        double gate = Math.max(90., 160. / Math.max(.01, aspect));
        double distance = gate / (16 * shot.pixelsPerUnit() * Math.hypot(1., .16) * Math.tan(Math.toRadians(fov / 2)));

        // Keep the focus and near plane on the player's side of solid scenery.
        Vec3 actorEye = viewed.getEyePosition(partial);
        Vec3 toFocus = focus.subtract(actorEye);
        if (toFocus.lengthSqr() > 1e-6) {
            double reachable = clearance(viewed, actorEye, focus, toFocus.length());
            focus = actorEye.add(toFocus.normalize().scale(reachable));
        }
        Vec3 right = new Vec3(fromFocus.z, 0, -fromFocus.x).normalize();
        Vec3 up = fromFocus.cross(right).normalize();
        double safe = clearance(viewed, focus, focus.add(fromFocus.scale(distance)), distance);
        for (int u = -1; u <= 1; u += 2) {
            for (int v = -1; v <= 1; v += 2) {
                Vec3 start = focus.add(right.scale(.10 * u)).add(up.scale(.10 * v));
                safe = clearance(viewed, start, start.add(fromFocus.scale(safe)), safe);
            }
        }
        Vec3 eye = focus.add(fromFocus.scale(safe));
        float yaw = (float) Math.toDegrees(Math.atan2(fromFocus.x, -fromFocus.z));
        float pitch = (float) Math.toDegrees(Math.atan2(fromFocus.y, fromFocus.horizontalDistance()));
        return new CameraPose(eye, yaw, pitch, 0);
    }

    private static double clearance(Entity viewer, Vec3 from, Vec3 to, double distance) {
        var hit = viewer.level().clip(new ClipContext(from, to, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, viewer));
        if (hit.getType() == HitResult.Type.MISS) return distance;
        return Math.max(0., Math.min(distance, from.distanceTo(hit.getLocation()) - .08));
    }

    private RuneTwinFraming() {}
}
