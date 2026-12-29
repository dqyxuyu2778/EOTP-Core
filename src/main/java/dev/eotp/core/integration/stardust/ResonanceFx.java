package dev.eotp.core.integration.stardust;

import dev.eotp.core.EOTPCore;
import hellfirepvp.astralsorcery.client.ClientProxy;
import hellfirepvp.astralsorcery.client.effect.EffectHelper;
import hellfirepvp.astralsorcery.client.effect.function.FXAlphaFunction;
import hellfirepvp.astralsorcery.client.effect.function.FXColorFunction;
import hellfirepvp.astralsorcery.client.effect.function.FXScaleFunction;
import hellfirepvp.astralsorcery.client.lib.EffectTemplatesAS;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import hellfirepvp.astralsorcery.common.util.data.ColorWrapper;
import hellfirepvp.astralsorcery.common.util.data.Vector3;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Astral handles particle batching and depth testing. No extra renderer or persistent event subscribers. */
public final class ResonanceFx {
    private static final ResourceLocation SPARK = EOTPCore.id("fx/stardust_spark");
    private static final ColorWrapper[] INPUTS = {
            ColorWrapper.opaque(0xfc4ba4), ColorWrapper.opaque(0x48bbff),
            ColorWrapper.opaque(0xff982d), ColorWrapper.opaque(0xc671ff)};
    private static final ColorWrapper CORE = ColorWrapper.opaque(0xe9fdff);
    private static long budgetTick = Long.MIN_VALUE;
    private static int remaining;

    private ResonanceFx() {}

    private static boolean visible(Vec3 position) {
        var mc = Minecraft.getInstance();
        return mc.level != null && mc.getCameraEntity() != null
                && mc.options.particles().get() != ParticleStatus.MINIMAL
                && mc.getCameraEntity().distanceToSqr(position) <= 48 * 48;
    }

    private static boolean reduced() {
        return Minecraft.getInstance().options.particles().get() == ParticleStatus.DECREASED;
    }

    private static boolean permit() {
        long now = ClientProxy.getClientTick();
        if (budgetTick != now) {
            budgetTick = now;
            remaining = reduced() ? 24 : 72;
        }
        if (remaining <= 0) return false;
        --remaining;
        return true;
    }

    private static void spark(Vec3 pos, Vec3 velocity, ColorWrapper color, float size, float rotation, int life) {
        if (!permit()) return;
        var star = EffectHelper.of(EffectTemplatesAS.LUMEN_PARTICLE).spawn(new Vector3(pos));
        star.setSprite(TexturesAS.ATLAS_LUMEN, SPARK);
        star.setRoll(rotation);
        star.color(FXColorFunction.constant(color));
        star.setMotion(new Vector3(velocity));
        star.setScale(size);
        star.scale(FXScaleFunction.SHRINK);
        star.alpha(FXAlphaFunction.FADE_OUT);
        star.setMaxAge(life);
    }

    private static void light(Vec3 pos, ColorWrapper color, float size, int life) {
        if (!permit()) return;
        var point = EffectHelper.of(EffectTemplatesAS.GENERIC_PARTICLE_DEPTH).spawn(new Vector3(pos));
        point.setScale(size);
        point.color(FXColorFunction.constant(color));
        point.alpha(FXAlphaFunction.FADE_OUT);
        point.scale(FXScaleFunction.SHRINK);
        point.setMaxAge(life);
    }

    /** Each source is sent once as a successful vanilla block event. */
    static void onResonance(BlockPos machine, int id, int arg) {
        Vec3 focus = machine.getCenter().add(0, .225, 0);
        if (!visible(focus)) return;
        var world = Minecraft.getInstance().level;
        boolean low = reduced();
        if (id == CrystalCycle.SOURCE_FLASH) {
            burst(machine.below().getCenter().add(0, .34, 0), CORE, low ? 3 : 8, .048);
            return;
        }
        int index = (id >>> 3) - 1;
        Vec3 start = CrystalCycle.fromEvent(machine, id, arg).getCenter().add(0, -.08, 0);
        var color = INPUTS[index];
        burst(start, color, low ? 2 : 6, .045);
        for (int tick = 0; tick < 13; tick += low ? 2 : 1) {
            int age = tick;
            ClientProxy.scheduleEffectTask(1+tick, () -> {
                if (Minecraft.getInstance().level != world || !visible(focus)) return;
                Vec3 p = CrystalCycle.mote(start, focus, index, age);
                Vec3 next = CrystalCycle.mote(start, focus, index, age + 1);
                Vec3 step = next.subtract(p);
                spark(p, step.scale(.33), color, .135F, age*.27F + index, 7);
                if (!low) {
                    spark(p.add(step.scale(.5)), step.scale(.27), color, .10F, -age*.18F, 5);
                    light(p, color, .20F, 5);
                }
            });
        }
        if (index == INPUTS.length - 1) {
            ClientProxy.scheduleEffectTask(14, () -> {
                if (Minecraft.getInstance().level != world || !visible(focus)) return;
                ColorWrapper c = StardustLumen.at(ClientProxy.getClientTick());
                spark(focus, Vec3.ZERO, CORE, .56F, 0, 9);
                light(focus, c, .72F, 11);
                burst(focus, c, low ? 6 : 18, .078);
            });
        }
    }

    private static void burst(Vec3 center, ColorWrapper color, int count, double radius) {
        double angle = ClientProxy.getClientTick() * .146;
        for (int i = 0; i < count; i++, angle += 2.399963) {
            double speed = radius * (.5 + .17 * (i % 4));
            var v = new Vec3(Math.cos(angle) * speed, .016 + .011 * (i % 3), Math.sin(angle) * speed);
            spark(center, v, i % 4 == 1 ? CORE : color, .07F + (i % 4)*.023F, (float)angle, 10 + i%7);
        }
    }

    /** Add a short stellar wake to the actual relay polyline; Astral already draws the travel core. */
    public static void transfer(List<Vector3> points, int rate) {
        if (rate <= 0 || points.size() < 2) return;
        var world = Minecraft.getInstance().level;
        if (world == null) return;
        boolean low = reduced();
        int count = Math.min(low ? 8 : 16, (points.size()+2)/3);
        long phase = ClientProxy.getClientTick();
        for (int i=0; i<count; i++) {
            int index = (int)((i+.5)*points.size()/count);
            Vec3 pos = points.get(index).toVector3d();
            if (!visible(pos)) continue;
            Vec3 axis = points.get(Math.min(points.size()-1,index+1)).toVector3d()
                    .subtract(points.get(Math.max(0,index-1)).toVector3d());
            if (!(axis.lengthSqr() > 1e-8) || !Double.isFinite(axis.lengthSqr() + pos.lengthSqr())) continue;
            Vec3 normal = axis.cross(Math.abs(axis.normalize().y) > .94 ? new Vec3(1,0,0) : new Vec3(0,1,0)).normalize();
            double angle = 2.4*i + phase*.08;
            Vec3 outward = normal.scale(Math.cos(angle)).add(axis.normalize().cross(normal).scale(Math.sin(angle)));
            int offset = i;
            ClientProxy.scheduleEffectTask(1 + index / rate, () -> {
                if (Minecraft.getInstance().level != world || !visible(pos)) return;
                ColorWrapper c = StardustLumen.at(ClientProxy.getClientTick() + 3L*offset);
                spark(pos.add(outward.scale(.037)), outward.scale(.013).add(0,.006,0),
                        c, .097F + .018F*(offset%3), (float)angle, 10+offset%4);
                if (!low && (offset & 1) == 0) light(pos, CORE, .12F, 5);
            });
        }
    }
}
