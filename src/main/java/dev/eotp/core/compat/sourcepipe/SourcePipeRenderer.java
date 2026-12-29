package dev.eotp.core.compat.sourcepipe;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.SpecialSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The baked model owns all walls, including all inlet and outlet geometry.
 * This pass only displays the actual synchronized source and its motion. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
public final class SourcePipeRenderer implements BlockEntityRenderer<SourcePipeEntity> {
    private final RenderType layer = RenderType.entityCutout(ResourceLocation.fromNamespaceAndPath(
            EOTPCore.MOD_ID, "textures/block/source_pipe/flow.png"));
    private static final Direction[] SIDES = Direction.values();
    private static final int WHITE = 0xFFFFFF;
    private static final float EDGE = 8f;
    private static final float LIFT = 0.01875f;

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(SourcePipe.ENTITY.get(), ctx -> new SourcePipeRenderer());
    }

    /** Explicit art identities survive catalog reordering. Startup-defined kinds use
     * neutral crystal swatches multiplied by the exact registered RGB. */
    static int tile(SpecialSource kind) {
        if (kind == null) return 0;
        if (kind == SpecialSource.AURORIAN) return 1;
        if (kind == SpecialSource.STEAM) return 2;
        if (kind == SpecialSource.DRAGON) return 3;
        if (kind == SpecialSource.BUBBLE) return 4;
        if (kind == SpecialSource.FERMENTATION) return 5;
        if (kind == SpecialSource.CELEBRATION) return 6;
        if (kind == SpecialSource.RADIATION) return 7;
        if (kind == SpecialSource.CREEPONIA) return 8;
        return 9;
    }

    @Override
    public void render(SourcePipeEntity pipe, float partialTick, PoseStack poses,
                       MultiBufferSource buffers, int light, int overlay) {
        var level = pipe.getLevel();
        if (level == null) return;
        long time = level.getGameTime();
        boolean active = pipe.activeUntil() > time;
        int in = active ? pipe.inputMask() : 0;
        int out = active ? pipe.outputMask() : 0;
        int fill = pipe.fill();
        if (fill <= 0 && (in | out) == 0) return;
        var kind = pipe.kind();
        int tile = tile(kind);
        int tint = tile == 9 ? kind.color() : WHITE;
        float radius = 2.15f + 1.45f * (float) Math.sqrt(Math.clamp(fill / (float) SourcePipe.CAPACITY, 0f, 1f));
        float phase = ((time % 18) + partialTick) / 18f;
        float x = (tile % 4) * 16, y = (tile / 4) * 16;
        int sourceLight = LightTexture.pack(Math.max(LightTexture.block(light), active ? 10 : 8),
                                           LightTexture.sky(light));
        int links = 0;
        for (Direction side : SIDES) {
            if (pipe.connected(side) && pipe.renderMode(side) != PipeMode.NONE)
                links |= 1 << side.ordinal();
        }
        VertexConsumer sink = buffers.getBuffer(layer);
        var pose = poses.last();
        for (Direction axis : SIDES) {
            var mode = pipe.renderMode(axis);
            boolean linked = (links & (1 << axis.ordinal())) != 0;
            if (!linked) {
                Direction linear = straightOn(links, axis);
                if (linear != null) {
                    // Atlas coordinates are continuous across arm, center and facing arm.
                    quad(sink, pose, axis, linear, radius, -radius, radius, -radius, radius,
                            x, y + 8 - radius, x + 16, y + 8 + radius, tint, sourceLight, overlay);
                } else {
                    Direction v = axis.getAxis().isVertical() ? Direction.SOUTH : Direction.DOWN;
                    // Recessed inspection glass only on non-linear, closed faces.
                    quad(sink, pose, axis, v, 3.86f, -2.75f, 2.75f, -2.75f, 2.75f,
                            x, y, x + 16, y + 16, tint, sourceLight, overlay);
                }
                continue;
            }
            int bit = 1 << axis.ordinal();
            arm(sink, pose, axis, links, mode, radius, tile, tint, phase, (in & bit) != 0,
                    (out & bit) != 0, sourceLight, overlay);
        }
    }

    /** Fluid stays inside every shoulder. Shrink 1/32 before each step so a stream
     * and its highlight never share a plane with the socket's opaque metal. */
    static void arm(VertexConsumer out, PoseStack.Pose pose, Direction axis, int links,
                    PipeMode mode, float radius, int tile, int tint, float phase,
                    boolean entering, boolean leaving, int light, int overlay) {
        boolean push = mode == PipeMode.PUSH;
        boolean endpoint = push || mode == PipeMode.PULL;
        boolean positive = axis.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        Direction linear = positive ? axis : axis.getOpposite();
        Direction cap = axis.getAxis().isVertical() ? Direction.SOUTH : Direction.DOWN;
        float x = (tile % 4) * 16, y = (tile / 4) * 16;
        float neck = endpoint ? Math.min(radius, 2.72f) : radius;
        float tip = push ? 1.75f : neck;
        float end = push ? 7.80f : endpoint ? 7.96f : EDGE;
        float step1 = 4.96875f, step2 = 6.96875f;
        if (endpoint) {
            if (radius > neck) quad(out, pose, axis, cap, step1, -radius, radius, -radius, radius,
                    x, y, x + 16, y + 16, tint, light, overlay);
            if (push) quad(out, pose, axis, cap, step2, -neck, neck, -neck, neck,
                    x, y, x + 16, y + 16, tint, light, overlay);
            quad(out, pose, axis, cap, end, -tip, tip, -tip, tip,
                    x, y, x + 16, y + 16, tint, light, overlay);
        }
        for (Direction n : SIDES) {
            if (n.getAxis() == axis.getAxis()) continue;
            boolean open = (links & (1 << n.ordinal())) != 0;
            float inner = !open && straightOn(links, n) == linear ? 0 : radius;
            for (int part = 0; part < (push ? 3 : endpoint ? 2 : 1); part++) {
                float r = part == 0 ? radius : part == 1 ? neck : tip;
                float low = part == 0 ? radius : part == 1 ? step1 : step2;
                float high = part == 0 && endpoint ? step1 : part == 1 && push ? step2 : end;
                float a = positive ? low : -high, b = positive ? high : -low;
                quad(out, pose, n, linear, r, -r, r, a, b,
                        x, y + 8 + a, x + 16, y + 8 + b, tint, light, overlay);
                float pulseLow = part == 0 ? inner : low;
                if (entering) glint(out, pose, n, axis, r, inner, end, pulseLow, high,
                        tile, tint, phase, -1, leaving ? -0.04f : 1, true, light, overlay);
                if (leaving) glint(out, pose, n, axis, r, inner, end, pulseLow, high,
                        tile, tint, phase, entering ? 0.04f : -1, 1, false, light, overlay);
            }
        }
    }

    /** Faces on straight runs and the back of a T must not receive a crossbar.
     * Bit pairs correspond to DOWN/UP, NORTH/SOUTH and WEST/EAST. */
    static Direction straightOn(int links, Direction normal) {
        int plane = links & ~(3 << (normal.ordinal() & ~1));
        return switch (plane) {
            case 3 -> Direction.UP;
            case 12 -> Direction.SOUTH;
            case 48 -> Direction.EAST;
            default -> null;
        };
    }

    /** One subdued reflection, clipped independently to each width of a stepped arm. */
    private static void glint(VertexConsumer out, PoseStack.Pose pose, Direction n, Direction d,
                              float r, float inner, float end, float low, float high,
                              int tile, int tint, float phase, float left, float right,
                              boolean input, int light, int overlay) {
        float extent = 1.60f;
        float start = inner - extent + (input ? 1 - phase : phase) * (end - inner + extent);
        float a = Math.max(low, start), b = Math.min(high, start + extent);
        if (b - a < 0.001f) return;
        float u = (tile % 8) * 8;
        float v = 56 + (tile / 8) * 4 + (input ? 4 : 0);
        float rate = (input ? -4 : 4) / extent;
        quad(out, pose, n, d, r + LIFT, left, right, a, b, u, v + (a - start) * rate,
                u + 8, v + (b - start) * rate, tint, light, overlay);
    }

    /** Local basis U = N cross V. Vertices wind outward, so back faces are culled.
     * Distances are in 1/16 blocks and source UVs are in 1/64 atlas units. */
    private static void quad(VertexConsumer out, PoseStack.Pose pose, Direction n, Direction v,
                             float depth, float u0, float u1, float v0, float v1,
                             float s0, float t0, float s1, float t1, int tint, int light, int overlay) {
        int nx = n.getStepX(), ny = n.getStepY(), nz = n.getStepZ();
        int vx = v.getStepX(), vy = v.getStepY(), vz = v.getStepZ();
        int ux = ny * vz - nz * vy, uy = nz * vx - nx * vz, uz = nx * vy - ny * vx;
        for (int i = 0; i < 4; i++) {
            boolean right = i >= 2, far = i == 1 || i == 2;
            float a = right ? u1 : u0, b = far ? v1 : v0;
            out.addVertex(pose, 0.5f + (nx * depth + ux * a + vx * b) / 16,
                                0.5f + (ny * depth + uy * a + vy * b) / 16,
                                0.5f + (nz * depth + uz * a + vz * b) / 16)
                    .setColor(0xFF000000 | tint).setUv((right ? s1 : s0) / 64, (far ? t1 : t0) / 64)
                    .setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        }
    }
}

