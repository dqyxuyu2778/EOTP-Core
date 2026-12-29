package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;

/** Dash silhouettes and the rising ground pressure of the recorded rune blade stance. */
final class RuneTwinAtmosphere {
    private static final int[] PRESSURE_FRAMES = {102,134,161,181,193,205,394,410};
    private static final double[] PRESSURE = {0,.11,.72,1,.35,.10,.10,0};
    private static final int[] STRIKE_ACCENTS = {18,25,49,192,209,222,252,263,270,284,300,306,320,346,371,442};

    // Bright body and ember texels sampled by the approved take, in the synced realm order.
    private static final int[][] PALETTE = VoidPrismField.PALETTE;

    static void draw(RuneTwinSequence sequence, RuneTwinPerformance performance, RuneTwinPerformance.Frame scene,
                     AbstractClientPlayer player, RuneTwinActor actor, PoseStack pose, MultiBufferSource buffers, int light) {
        int frame = scene.poseFrame();
        double rootX = RuneTwinTimeline.rootAt(frame).x;
        afterimage(performance, player, actor, pose, buffers, light, frame, rootX, 5, 39);
        afterimage(performance, player, actor, pose, buffers, light, frame, rootX, 3, 67);

        int strike=frame<187?3:RuneTwinTimeline.heldStrike(frame,false);
        int id=sequence.realm(strike,frame<187 || RuneTwinTimeline.logicalLeft(strike,false));
        float y=frame>=374&&frame<442 ? scene.joints()[RuneTwinPerformance.RIGHT_SWORD].y():
                scene.joints()[RuneTwinPerformance.TORSO].y()+12.27f;
        pose.pushPose();
        pose.scale(1f/16,1f/16,1f/16);
        var wind=PrismBrush.start();
        VoidPrismField.pressure(id,frame,(float)rootX,y,0,wind);
        wind.flush(pose,buffers);
        pose.popPose();
        double strength = pressure(frame);
        if (strength <= 0) return;
        int upcoming = 0;
        while (upcoming < STRIKE_ACCENTS.length - 1 && STRIKE_ACCENTS[upcoming] < frame) upcoming++;
        int[] colors = PALETTE[sequence.realm(upcoming, (upcoming & 1) != 0)];
        pose.pushPose();
        pose.scale(1f / 16, 1f / 16, 1f / 16);
        pose.translate(scene.joints()[RuneTwinPerformance.TORSO].x(), .12, 0);
        VertexConsumer vertices = buffers.getBuffer(RenderType.lightning());
        int ring = VoidArsenalLight.tint(colors[0], strength * 150 / 255);
        for (int strand = 0; strand < 3; strand++) {
            Vec3 last = ringPoint(frame, strand, 0);
            for (int step = 1; step <= 53; step++) {
                Vec3 next = ringPoint(frame, strand, step / 53.);
                Vec3 outward = new Vec3(last.x + next.x, 0, last.z + next.z).normalize();
                VoidArsenalLight.ribbon(vertices, pose, last, next, outward, .18, .18, ring, ring);
                last = next;
            }
        }
        for (int i = 0; i < 23; i++) {
            double rise = (frame * .017 + i * .237) % 1;
            double angle = i * 2.40 + rise * .77;
            double radius = 8 + 11 * rise;
            Vec3 top = new Vec3(Math.cos(angle) * radius, rise * (14 + i % 10), Math.sin(angle) * radius);
            Vec3 bottom = top.add(-.45 * Math.cos(angle), -.45, -.45 * Math.sin(angle));
            Vec3 across = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
            int ember = VoidArsenalLight.tint(colors[1], strength * Math.sin(Math.PI * rise) * 170 / 255);
            VoidArsenalLight.ribbon(vertices, pose, bottom, top, across, .15, .15, ember, ember);
        }
        pose.popPose();
    }

    private static void afterimage(RuneTwinPerformance performance, AbstractClientPlayer player, RuneTwinActor actor,
                                   PoseStack pose, MultiBufferSource buffers, int light,
                                   int frame, double x, int lag, int alpha) {
        int past = frame - lag;
        if (past < RuneTwinTimeline.FIRST_FRAME || Math.abs(x - RuneTwinTimeline.rootAt(past).x) <= 8) return;
        actor.afterimage(player, performance.joints(past), pose, buffers, light, (alpha << 24) | 0x7d5f8e);
    }

    private static Vec3 ringPoint(int frame, int strand, double t) {
        double angle = frame * .094 + strand * 2.19 + t * 3.55;
        double radius = 9 + strand * 2.5 + .7 * Math.sin(t * 9 + frame * .11);
        return new Vec3(radius * Math.cos(angle), .45 * t, radius * Math.sin(angle));
    }

    private static double pressure(int frame) {
        if (frame <= PRESSURE_FRAMES[0] || frame >= PRESSURE_FRAMES[PRESSURE.length - 1]) return 0;
        int right = 1;
        while (frame > PRESSURE_FRAMES[right]) right++;
        double t = (double)(frame - PRESSURE_FRAMES[right - 1]) / (PRESSURE_FRAMES[right] - PRESSURE_FRAMES[right - 1]);
        return PRESSURE[right - 1] + (PRESSURE[right] - PRESSURE[right - 1]) * t * t * (3 - 2 * t);
    }

    private RuneTwinAtmosphere() {}
}
