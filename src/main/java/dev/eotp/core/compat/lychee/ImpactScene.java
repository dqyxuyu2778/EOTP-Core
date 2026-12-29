package dev.eotp.core.compat.lychee;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import dev.eotp.core.client.fx.InkPass;
import dev.eotp.core.client.fx.LiveCuts;
import dev.eotp.core.client.fx.LiveInk;
import dev.eotp.core.client.fx.Sight;
import dev.eotp.core.client.fx.SpiritFlight;
import dev.eotp.core.integration.behemoth.Canticle;
import dev.eotp.core.integration.creeponia.fx.BlastMesh;
import dev.eotp.core.integration.creeponia.fx.BlastMesh.Kind;
import dev.eotp.core.integration.creeponia.fx.BlastMesh.P;
import dev.eotp.core.integration.creeponia.fx.HolePulse;
import dev.eotp.core.integration.holy.TrinityPreview;
import dev.eotp.core.integration.voidschool.client.NebulaPreview;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import static java.lang.Math.*;
import static dev.eotp.core.integration.creeponia.fx.BlastMesh.alpha;
import static dev.eotp.core.integration.creeponia.fx.BlastMesh.noise;

/** One 96 x 72, 100-tick illustration per layout. Only the detached Ponder level changes.
 * A jump in JEI's clock, including scrubbing backwards, never spawns a live projectile. */
final class ImpactScene {
    private static final float PITCH = 24, YAW = 23, FLOOR = 48, UNIT = 15;
    private static final double CP = cos(toRadians(PITCH)), SP = sin(toRadians(PITCH));
    private static final double CY = cos(toRadians(YAW)), SY = sin(toRadians(YAW));
    private static final float SHOT = 20, HIT = 51, PAIR = 46, WAVE = 54;
    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final P VIEW = new P(0, sin(toRadians(20)), cos(toRadians(20)));
    private static final ResourceLocation SOUL = ResourceLocation.parse("eotp_core:textures/entity/trinity_soul.png");
    private static final BlockState RIM = Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState();
    private static final BlockState TILE = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
    private final String kind;
    private final BlockState before, after, charge, second;
    private final boolean pair, gem;
    private final int color;
    private final BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
    private PlayerModel<Player> caster;
    private boolean slim;
    private NebulaPreview nebula;
    private BlastMesh cloud;
    private float sampled = -1;

    ImpactScene(String kind, ResourceLocation blockIn, ResourceLocation blockOut) {
        this.kind = kind;
        before = BuiltInRegistries.BLOCK.get(blockIn).defaultBlockState();
        after = BuiltInRegistries.BLOCK.get(blockOut).defaultBlockState();
        pair = kind.equals("annihilation");
        gem = kind.equals("gem");
        charge = pair ? tnt("black_hole") : gem ? tnt("gem") : null;
        second = pair ? tnt("white_hole") : null;
        color = switch (kind) {
            case "material" -> 0x258aff;
            case "spirit" -> 0xef368b;
            case "soul" -> 0x87dd51;
            case "nebula" -> 0xf622a7;
            case "gem" -> 0x28db98;
            default -> 0xb882ff;
        };
    }

    private static BlockState tnt(String type) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("eotp_core:" + type + "_tnt")).defaultBlockState();
    }

    void draw(GuiGraphics g, PonderLevel stage, float t) {
        if (before.isAir() || after.isAir()) return;
        g.flush();
        stage(g, stage, t);
        if (pair) holes(g, t);
        else if (gem) detonate(g, t);
        else cast(g, t);
        g.flush();
    }

    private static float ease(double from, double to, double tick) {
        double k = clamp((tick - from) / (to - from), 0., 1.);
        return (float)(k * k * (3 - 2 * k));
    }

    private static float sx(double x, double z) {
        return (float)(48 + UNIT * (CY * x - SY * z));
    }

    private static float sy(double x, double y, double z) {
        return (float)(FLOOR + UNIT * (SP * (SY * x + CY * z) - CP * y));
    }

    private void stage(GuiGraphics g, PonderLevel level, float t) {
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(48, FLOOR, 64);
            pose.scale(UNIT, -UNIT, UNIT);
            pose.mulPose(Axis.XP.rotationDegrees(PITCH));
            pose.mulPose(Axis.YP.rotationDegrees(-YAW));
            Lighting.setupFor3DItems();
            int width = gem ? 1 : 2;
            int depth = gem ? 3 : 2;
            for (int x = -width; x <= width; x++) {
                for (int z = 0; z < depth; z++) {
                    BlockState slab = abs(x) == width ? RIM : TILE;
                    block(g, level, cell.set(x, 0, z), slab, x, -.5f, z - (depth - 1) * .5f, 1, 0);
                }
            }
            int target = pair || gem ? 0 : 2;
            float hit = pair ? WAVE : HIT;
            float settle = ease(hit, hit + 3, t) * ease(hit + 10, hit + 3, t);
            float size = (gem ? 1 : 1.18f) + .075f * settle;
            block(g, level, cell.set(target, 1, 0), t < hit ? before : after,
                    target * .89f, 0, 0, size, .7f * ease(hit + 5, hit, t) * ease(hit - 1, hit, t));
            if (pair) {
                primed(g, level, charge, -2, 0, t, 15);
                primed(g, level, second, 2, 0, t, 15);
            } else if (gem) {
                primed(g, level, charge, 0, 1, t, HIT);
            }
            g.flush();
            if (!pair && !gem) player(g, t);
        } finally {
            pose.popPose();
            Lighting.setupFor3DItems();
        }
    }

    private void block(GuiGraphics g, PonderLevel level, BlockPos at, BlockState state,
                       float x, float base, float z, float size, float flash) {
        if (state.isAir()) return;
        if (level.getBlockState(at) != state) level.setBlock(at.immutable(), state, Block.UPDATE_CLIENTS);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x - size * .5, base, z - size * .5);
            pose.scale(size, size, size);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(level.getBlockState(at), pose,
                    g.bufferSource(), LIGHT, OverlayTexture.pack(flash, false), ModelData.EMPTY, null);
        } finally {
            pose.popPose();
        }
    }

    private void primed(GuiGraphics g, PonderLevel level, BlockState state, int x, int y, float t, float end) {
        cell.set(x, y + 1, 0);
        if (t >= end) {
            if (level.getBlockState(cell) == state) {
                level.setBlock(cell.immutable(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            return;
        }
        float u = ease(2, 11, t);
        float bounce = 1.2f * u * (1 - u);
        float swell = ease(end - 8, end, t);
        float blink = ease(3, 6, t) * (.33f + .33f * (float)cos((end - t) * .93));
        block(g, level, cell, state, x * .87f, y + bounce, 0,
                1 + .13f * swell * swell, blink + .29f * swell);
    }

    // Animate a private model. Never call setupAnim on the player's shared renderer.
    private void player(GuiGraphics g, float t) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        PlayerSkin skin = mc.player.getSkin();
        boolean thin = skin.model() == PlayerSkin.Model.SLIM;
        if (caster == null || slim != thin) {
            slim = thin;
            caster = new PlayerModel<>(mc.getEntityModels().bakeLayer(slim ? ModelLayers.PLAYER_SLIM : ModelLayers.PLAYER), slim);
        }
        float lift = ease(2, 15, t) * ease(57, 35, t);
        float throwArm = ease(15, SHOT, t) * ease(43, 28, t);
        caster.head.xRot = .26f + .08f * throwArm;
        caster.head.yRot = .19f;
        caster.hat.copyFrom(caster.head);
        caster.rightArm.xRot = -.19f - 2.03f * lift + .96f * throwArm;
        caster.rightArm.zRot = .07f + .12f * lift - .13f * throwArm;
        caster.leftArm.xRot = .08f - .58f * lift;
        caster.rightSleeve.copyFrom(caster.rightArm);
        caster.leftSleeve.copyFrom(caster.leftArm);
        caster.rightLeg.xRot = -.14f;
        caster.leftLeg.xRot = .14f;
        caster.rightPants.copyFrom(caster.rightLeg);
        caster.leftPants.copyFrom(caster.leftLeg);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(-1.93f + .07f * throwArm, 1.5f, 0);
            pose.mulPose(Axis.YP.rotationDegrees(-100));
            pose.scale(-1, -1, 1);
            Lighting.setupForEntityInInventory();
            caster.renderToBuffer(pose, g.bufferSource().getBuffer(RenderType.entityCutoutNoCull(skin.texture())),
                    LIGHT, OverlayTexture.NO_OVERLAY);
            g.flush();
        } finally {
            pose.popPose();
        }
    }

    private void cast(GuiGraphics g, float t) {
        float launchX = sx(-1.33, .38), launchY = sy(-1.33, 1.17, .38);
        float hitX = sx(1.28, .04), hitY = sy(1.28, .65, .04);
        float u = (t - SHOT) / (HIT - SHOT);
        float age = t - HIT;
        if (t > 3 && t < 24) {
            float lift = ease(2, 15, t) * ease(57, 35, t);
            float release = ease(15, SHOT, t);
            double angle = -.19 - 2.03 * lift + .96 * release;
            float x = sx(-1.93 + .07 * release - .54 * sin(angle), .38);
            float y = sy(-1.33, 1.375 - .54 * cos(angle), .38);
            float power = ease(3, 16, t) * ease(24, 20, t);
            particles(g, x, y, 1 - power, power, color, 8, 8);
            star(g, x, y, 1.9f * power, color);
        }
        if (u < 0 || age >= 19) return;
        float dx = hitX - launchX, dy = hitY - launchY;
        float distance = (float)hypot(dx, dy);
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(launchX, launchY, 110);
            pose.mulPose(Axis.ZP.rotation((float)atan2(dy, dx)));
            switch (kind) {
                case "material", "spirit" -> bladeOrFeathers(g, distance, u, age);
                case "soul" -> orb(g, distance, u, age);
                case "nebula" -> {
                    if (nebula == null) nebula = new NebulaPreview();
                    pose.scale(12, -12, 1);
                    nebula.emit(g.bufferSource().getBuffer(RenderType.debugQuads()), pose.last().pose(),
                            distance / 12, u, age * .8);
                }
            }
            g.flush();
        } finally {
            pose.popPose();
        }
        if (age >= 0) particles(g, hitX, hitY, 1 - pow(1 - age / 19, 2),
                ease(19, 6, age), color, 15, 11);
    }

    private void bladeOrFeathers(GuiGraphics g, float distance, float u, float age) {
        boolean blade = kind.equals("material");
        var pose = g.pose();
        var ink = new InkPass(pose, g.bufferSource(), blade ? LiveInk.Family.BLADE : LiveInk.Family.SOUL, false);
        if (age < 0 || !blade) {
            pose.pushPose();
            try {
                // In the world the projectile's forward direction is +Z. Compress only range.
                pose.scale(distance / (blade ? 5.57f : 7.77f),  -10, 1);
                pose.mulPose(Axis.YP.rotationDegrees(90));
                Sight side = new Sight(new Quaternionf().rotationY((float)(-PI / 2)));
                if (blade) TrinityPreview.blade(ink, side, 36 * u);
                else SpiritFlight.draw(ink, side, rail -> 555, 3 + 36 * min(u, 1) + 2.1 * max(age, 0));
            } finally {
                pose.popPose();
            }
        }
        if (age < 0) return;
        pose.translate(distance, 0, 0);
        pose.scale(9, -9, 1);
        var face = new Sight(new Quaternionf());
        if (blade) LiveCuts.contact(ink, face, age * 1.5);
        else SpiritFlight.hit(ink, face, age * 2.7);
    }

    private void orb(GuiGraphics g, float distance, float u, float age) {
        // SoulOrbRenderer uses the same Canticle pellet for a released volley.
        float x = distance * min(1, u);
        float y = -3.5f * (float)sin(PI * min(u, 1));
        if (age < 0) {
            var pose = g.pose();
            pose.pushPose();
            try {
                pose.translate(x, y, 0);
                pose.scale(14, -14, 1);
                var ink = new InkPass(pose, g.bufferSource(), LiveInk.Family.HYMN, false);
                Canticle.pellet(ink, new Sight(new Quaternionf()), u * 1.55,
                        new Canticle.P(0, 0, 0), new Canticle.P(1, .31 * cos(PI * u), 0));
                g.flush();
            } finally {
                pose.popPose();
            }
        }
        float flare = ease(0, 3, age) * ease(13, 3, age);
        float size = (5 + 11 * flare) * ease(14, 4, age);
        if (size <= .01f) return;
        sprite(g, SOUL, x, y, size, 0, 1 / 7f, 0xffffffff);
        sprite(g, SOUL, x, y, size * 1.14f, 1 / 7f, 2 / 7f, 0xffffffff);
    }

    private static final ResourceLocation[] SMOKE = new ResourceLocation[16];
    static {
        for (int i = 0; i < SMOKE.length; i++) {
            SMOKE[i] = ResourceLocation.withDefaultNamespace("textures/particle/explosion_" + i + ".png");
        }
    }

    private void detonate(GuiGraphics g, float t) {
        float age = t - HIT;
        if (age < 0) {
            fuse(g, 0, 1, t, HIT);
            return;
        }
        if (age >= 25) return;
        float y = sy(0, 1.42, 0);
        // Use the vanilla explosion's particle frames. Stagger the outer plumes and let them rise.
        for (int i = 0; i < 7; i++) {
            float life = (age - i * .58f) / (i == 0 ? 12 : 17);
            if (life < 0 || life >= 1) continue;
            double angle = i * (PI / 3) + .2;
            double spread = i == 0 ? 0 : 5 + 11 * ease(0, .75, life);
            float x = (float)(48 + cos(angle) * spread);
            float h = (float)(y + sin(angle) * spread * .47 - life * 8);
            float r = (i == 0 ? 14 : 9) * (.44f + .56f * ease(0, .34, life));
            sprite(g, SMOKE[(int)(life * 16)], x, h, r, 0, 1, alpha(i == 0 ? 0xfffcd9 : 0xb6d3c9, 1 - life * .55));
        }
        g.flush();
        float flash = ease(8, 1, age);
        star(g, 48, y, 9 * flash, 0xffb752);
        particles(g, 48, y, 1 - pow(1 - age / 25, 3), ease(25, 9, age), color, 23, 23);
    }

    private static void fuse(GuiGraphics g, float offset, int base, float t, float end) {
        float a = ease(2, 11, t);
        float x = sx(offset, 0);
        float y = sy(offset, base + 1 + 1.2 * a * (1 - a) + .13 * ease(end - 8, end, t), 0);
        float ignite = ease(1, 4, t);
        star(g, x, y, ignite * (1.35 + .55 * sin(2.3 * t)), 0xe66119);
        for (int i = 0; i < 5; i++) {
            double life = (t / 9 + .2 * i) % 1;
            double sway = 4 * sin(2.4 * i + t * .29);
            star(g, x + sway * life, y - 8 * life, (1 - life) * ignite, i % 2 == 0 ? 0xff993d : 0xffda59);
        }
    }

    private void holes(GuiGraphics g, float tick) {
        if (tick < 15 || tick >= PAIR + Kind.ANNIHILATION.ticks) {
            if (sampled >= 0) {
                cloud.reset(VIEW.mul(200), VIEW.mul(-1));
                sampled = -1;
            }
            if (tick >= 15) return;
            fuse(g, -1.74f, 0, tick, 15);
            fuse(g, 1.74f, 0, tick, 15);
            return;
        }
        // One current half-tick sample per visible layout. Sorting is done by Minecraft's
        // orthographic quad batch. Do not touch the world's active list or its distortion target.
        float t = (float)floor(tick * 2) * .5f;
        boolean merging = t >= PAIR;
        float age = t - PAIR;
        float rise = ease(15, 25, t);
        float meet = ease(26, PAIR + 2, t);
        float unit = merging ? 5 - 2.38f * ease(6, 17, age) : 3.15f;
        float centre = 41.15f - 18.15f * rise + 5 * meet;
        if (sampled != t) {
            if (cloud == null) cloud = new BlastMesh(VIEW.mul(200), VIEW.mul(-1));
            else cloud.reset(VIEW.mul(200), VIEW.mul(-1));
            if (!merging) {
                double dx = (24 - 20.2 * meet) / unit;
                double life = .77 * (t - 15);
                addPulse(Kind.BLACK_TNT, -dx, life, 18321);
                addPulse(Kind.WHITE_TNT, dx, life, 37620);
            } else {
                addPulse(Kind.ANNIHILATION, 0, age, 11543);
            }
            sampled = t;
        }
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(48, centre, 110);
            pose.scale(unit, -unit, 1);
            pose.mulPose(Axis.XP.rotationDegrees(20));
            var out = g.bufferSource().getBuffer(RenderType.debugQuads());
            var view = pose.last().pose();
            for (var q : cloud.solids) face(out, view, q);
            for (var q : cloud.soft) face(out, view, q);
            g.flush();
        } finally {
            pose.popPose();
        }
        if (t >= WAVE && t < WAVE + 18) {
            particles(g, 48, 38, ease(0, 18, t - WAVE), ease(18, 5, t - WAVE), color, 16, 13);
        }
    }

    private void addPulse(Kind kind, double x, double age, int seed) {
        P centre = HolePulse.of(kind, age, seed).core();
        cloud.add(kind, new P(x, 0, 0).sub(centre), age, seed, true);
    }

    private static void face(VertexConsumer out, Matrix4f m, BlastMesh.Quad face) {
        point(out, m, face.a(), face.ca());
        point(out, m, face.b(), face.cb());
        point(out, m, face.c(), face.cc());
        point(out, m, face.d(), face.cd());
    }

    private static void point(VertexConsumer out, Matrix4f m, P point, int color) {
        out.addVertex(m, (float)point.x(), (float)point.y(), (float)point.z()).setColor(color);
    }

    private static void particles(GuiGraphics g, float x, float y, double travel,
                                  float power, int color, int count, int range) {
        for (int i = 0; i < count; i++) {
            double angle = 2.399963 * i + travel * .55;
            double r = range * travel * (.48 + .52 * noise(i + 1));
            star(g, x + r * cos(angle), y + r * sin(angle) * .86 + 3 * travel * travel,
                    (.56 + .96 * noise(13 * i)) * power, color);
        }
    }

    private static void star(GuiGraphics g, double x, double y, double radius, int rgb) {
        if (radius < .09) return;
        var out = g.bufferSource().getBuffer(RenderType.gui());
        var m = g.pose().last().pose();
        diamond(out, m, (float)x, (float)y, (float)radius * 1.13f, alpha(rgb, .96));
        diamond(out, m, (float)x, (float)y, (float)radius * .64f, 0xfffffeed);
    }

    private static void diamond(VertexConsumer out, Matrix4f m, float x, float y, float r, int argb) {
        out.addVertex(m, x, y - r, 124).setColor(argb);
        out.addVertex(m, x - r, y, 124).setColor(argb);
        out.addVertex(m, x, y + r, 124).setColor(argb);
        out.addVertex(m, x + r, y, 124).setColor(argb);
    }

    private static void sprite(GuiGraphics g, ResourceLocation texture, float x, float y,
                               float r, float left, float right, int argb) {
        var out = g.bufferSource().getBuffer(RenderType.text(texture));
        var m = g.pose().last().pose();
        out.addVertex(m, x - r, y - r, 105).setColor(argb).setUv(left, 0).setLight(LIGHT);
        out.addVertex(m, x - r, y + r, 105).setColor(argb).setUv(left, 1).setLight(LIGHT);
        out.addVertex(m, x + r, y + r, 105).setColor(argb).setUv(right, 1).setLight(LIGHT);
        out.addVertex(m, x + r, y - r, 105).setColor(argb).setUv(right, 0).setLight(LIGHT);
    }
}

