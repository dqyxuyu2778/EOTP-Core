package dev.eotp.core.integration.creeponia.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.creeponia.HoleEntity;
import dev.eotp.core.integration.creeponia.fx.BlastMesh.Kind;
import dev.eotp.core.integration.creeponia.fx.BlastMesh.P;
import dev.eotp.core.integration.creeponia.fx.BlastMesh.Quad;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.ParticleStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Matrix4f;

/** Two world-space passes. Sorted glow and trails share the terrain depth test. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
public final class CreeponiaBlastClient {
    private record Burst(Kind kind, Vec3 center, double born, int seed, int entityId) {}
    private static final List<Burst> active = new ArrayList<>();
    private static final BlastMesh frame = new BlastMesh(BlastMesh.ZERO, BlastMesh.UP);
    private static ClientLevel level;
    private static boolean prepared;
    private static final HoleLens lens = new HoleLens();
    private static final Matrix4f clip = new Matrix4f();
    private static boolean lensFailed;

    // Iris is optional. Keep our own screen-space pass out of shadow maps and shader packs.
    private record Iris(Object api, Method shadow, Method pack) {
        static final Iris INSTANCE = load();
        private static Iris load() {
            try {
                Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                return new Iris(type.getMethod("getInstance").invoke(null),
                    type.getMethod("isRenderingShadowPass"), type.getMethod("isShaderPackInUse"));
            } catch (ClassNotFoundException absent) {
                return new Iris(null, null, null);
            } catch (ReflectiveOperationException | LinkageError incompatible) {
                return new Iris(Boolean.TRUE, null, null);
            }
        }
        private boolean read(Method m, boolean fallback) {
            if (api == null) return false;
            if (m == null) return fallback;
            try {
                return Boolean.TRUE.equals(m.invoke(api));
            } catch (ReflectiveOperationException | LinkageError unavailable) {
                return fallback;
            }
        }
        boolean inShadow() { return read(shadow, false); }
        boolean inPack() { return read(pack, true); }
    }

    private static boolean distort(Minecraft mc, RenderLevelStageEvent e, P origin, HolePulse pulse) {
        if (lensFailed || Iris.INSTANCE.inPack()) return false;
        var target = mc.getMainRenderTarget();
        clip.set(e.getProjectionMatrix()).mul(e.getModelViewMatrix());
        try {
            return lens.draw(target.frameBufferId, target.getColorTextureId(), target.getDepthTextureId(),
                target.width, target.height, clip, origin, pulse);
        } catch (IOException | RuntimeException failure) {
            lensFailed = true;
            lens.close();
            com.mojang.logging.LogUtils.getLogger().warn("Singularity lens unavailable. Using world geometry.", failure);
            return false;
        }
    }

    private static void enter(ClientLevel next) {
        if (level != next) {
            if (level != null) {
                if (RenderSystem.isOnRenderThread()) lens.close();
                else RenderSystem.recordRenderCall(lens::close);
            }
            lensFailed = false;
            level = next;
            active.clear();
            prepared = false;
            frame.reset(BlastMesh.ZERO, BlastMesh.UP);
        }
    }

    @SubscribeEvent public static void unload(LevelEvent.Unload e) {
        if (e.getLevel() instanceof ClientLevel next && level == next) enter(null);
    }

    @SubscribeEvent public static void joined(EntityJoinLevelEvent event) {
        if (!(event.getEntity() instanceof HoleEntity hole) || !(event.getLevel() instanceof ClientLevel client)
                || client != Minecraft.getInstance().level) return;
        enter(client);
        add(new Burst(hole.kind(), hole.position(), hole.born(), hole.getUUID().hashCode(), hole.getId()));
    }

    @SubscribeEvent public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel() != level || !(event.getEntity() instanceof HoleEntity hole)) return;
        // Stop exactly the two consumed effects, even when other pairs share their position.
        active.removeIf(b -> b.entityId == hole.getId());
        if (active.isEmpty()) {
            prepared = false;
            frame.reset(BlastMesh.ZERO, BlastMesh.UP);
            if (RenderSystem.isOnRenderThread()) lens.releaseTile();
            else RenderSystem.recordRenderCall(lens::releaseTile);
        }
    }

    static void accept(CreeponiaBlast msg) {
        Minecraft mc = Minecraft.getInstance();
        enter(mc.level);
        if (level == null || !level.dimension().location().equals(msg.dimension())) return;
        Kind kind = Kind.find(msg.source().getNamespace(), msg.source().getPath());
        if (kind == null || kind == Kind.BLACK_TNT || kind == Kind.WHITE_TNT
                || !Double.isFinite(msg.center().lengthSqr())) return;
        double now = level.getGameTime() + (double)mc.getTimer().getGameTimeDeltaPartialTick(false);
        if (kind == Kind.ANNIHILATION) {
            for (Burst b : active)
                if (b.kind == kind && b.seed == msg.seed() && b.center.equals(msg.center())) return;
        }
        add(new Burst(kind, msg.center(), now, msg.seed(), -1));
    }

    private static void add(Burst burst) {
        if (active.size() >= 32) active.removeFirst();
        active.add(burst);
    }

    @SubscribeEvent public static void draw(RenderLevelStageEvent e) {
        boolean solid = e.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if (!solid && e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        enter(mc.level);
        if (level == null || active.isEmpty() || Iris.INSTANCE.inShadow()) return;
        if (solid) {
            prepared = false;
            var eye = e.getCamera().getPosition();
            var dir = e.getCamera().getLookVector();
            frame.reset(BlastMesh.ZERO, new P(dir.x, dir.y, dir.z));
            double now = level.getGameTime() + (double)e.getPartialTick().getGameTimeDeltaPartialTick(false);
            active.removeIf(b -> now >= b.born + b.kind.ticks || now < b.born - 1);
            if (active.isEmpty()) {
                lens.releaseTile();
                return;
            }
            active.sort(Comparator.comparingDouble(b -> eye.distanceToSqr(b.center)));
            var quality = mc.options.particles().get();
            int limit = quality == ParticleStatus.MINIMAL ? 1 : quality == ParticleStatus.DECREASED ? 3 : 6;
            int count = 0;
            for (Burst b : active) {
                if (count >= limit) break;
                Vec3 p = b.center;
                double d = eye.distanceToSqr(p);
                boolean pair = b.kind == Kind.ANNIHILATION;
                double half = pair ? HolePulse.ANNIHILATION_MAX_RADIUS + 2 : b.kind.optical() ? 7 * HolePulse.SCALE : 7;
                // The outer wave can be visible even with the two merging cores behind the camera.
                if (d > 80*80 || !e.getFrustum().isVisible(new AABB(
                    p.x-half, p.y-5, p.z-half, p.x+half, p.y+(pair ? 16 : 11), p.z+half))) continue;
                boolean reduced = quality != ParticleStatus.ALL || d > 32*32 || count > 0;
                // The pair event is already at the touching cores, not on the ground below them.
                double baseY = pair ? p.y - HolePulse.PAIR_HEIGHT : p.y;
                P pos = new P(p.x-eye.x, baseY-eye.y, p.z-eye.z);
                double age = Math.max(0, now-b.born);
                boolean optical = !reduced && b.kind.optical() && distort(mc, e, pos, HolePulse.of(b.kind, age, b.seed));
                frame.add(b.kind, pos, age, b.seed, reduced, optical);
                count++;
            }
            if (count == 0) return;
            frame.order();
            prepared = true;
            submit(e, Layers.SOLID, frame.solids);
        } else if (prepared) {
            prepared = false;
            submit(e, Layers.HAZE, frame.soft);
            frame.reset(BlastMesh.ZERO, BlastMesh.UP);
        }
    }

    private static void submit(RenderLevelStageEvent e, RenderType type, List<Quad> faces) {
        if (faces.isEmpty()) return;
        var buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        var out = buffers.getBuffer(type);
        var matrix = e.getPoseStack().last().pose();
        for (Quad q : faces) {
            point(out, matrix, q.a(), q.ca());
            point(out, matrix, q.b(), q.cb());
            point(out, matrix, q.c(), q.cc());
            point(out, matrix, q.d(), q.cd());
        }
        buffers.endBatch(type);
    }

    private static void point(VertexConsumer out, Matrix4f mat, P p, int argb) {
        out.addVertex(mat, (float)p.x(), (float)p.y(), (float)p.z()).setColor(argb);
    }

    private static final class Layers extends RenderType {
        private Layers(String name, VertexFormat format, VertexFormat.Mode mode, int size,
                       boolean crumbling, boolean sort, Runnable start, Runnable end) {
            super(name, format, mode, size, crumbling, sort, start, end);
        }
        static final RenderType SOLID = layer("eotp_creeponia_body", false);
        static final RenderType HAZE = layer("eotp_creeponia_haze", true);
        private static RenderType layer(String name, boolean soft) {
            return create(name, DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS,
                65536, false, false, CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER).setCullState(NO_CULL)
                .setDepthTestState(LEQUAL_DEPTH_TEST)
                .setOutputState(soft ? PARTICLES_TARGET : MAIN_TARGET)
                .setTransparencyState(soft ? TRANSLUCENT_TRANSPARENCY : NO_TRANSPARENCY)
                .setWriteMaskState(soft ? COLOR_WRITE : COLOR_DEPTH_WRITE)
                .createCompositeState(false));
        }
    }
}
