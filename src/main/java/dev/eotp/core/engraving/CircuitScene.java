package dev.eotp.core.engraving;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Client-side, one per Lychee layout. A seekable 100-tick demonstration with no player interactions. */
public final class CircuitScene {
    private static final ResourceLocation CLICK = ResourceLocation.parse("lychee:right_click");
    private static final ResourceLocation SHADOW = ResourceLocation.parse("lychee:shadow");
    private static final float X = 45.5f, CONTACT = 74f;
    private final BlockState plate;
    private final CircuitPattern design;
    private final ItemStack chisel, silicon, result;
    private final List<Integer> cuts = new ArrayList<>();
    private final int[] starts;
    private final int length;

    /** Match only registered manual boards, including covered add-ons and future designs. */
    public static boolean supports(ResourceLocation placedBlock) {
        return placedBlock != null && BuiltInRegistries.BLOCK.get(placedBlock) instanceof CircuitBoard;
    }

    public CircuitScene(ResourceLocation placedBlock, ItemStack output) {
        if (!(BuiltInRegistries.BLOCK.get(placedBlock) instanceof CircuitBoard board))
            throw new IllegalArgumentException("Expected placed EOTP circuit " + placedBlock);
        plate = board.defaultBlockState();
        design = board.design;
        result = output.copy();
        silicon = new ItemStack(Circuits.item(design.silicon()));
        chisel = new ItemStack(Circuits.item("eotp_core:diamond_engraver"));

        // Same directed strokes, undirected cuts and 4:5 lift/cut timing as EngravingPonder.
        starts = new int[design.motion().size()];
        int prev = -1, duration = 0;
        for (int step : design.motion()) {
            int from = step / CircuitTrace.POINTS, to = step % CircuitTrace.POINTS;
            if (prev >= 0 && from != prev) duration += 4;
            starts[cuts.size()] = duration;
            cuts.add(CircuitTrace.edge(from, to));
            duration += 5;
            prev = to;
        }
        length = duration;
    }

    public void draw(GuiGraphics g, PonderLevel stage, float t) {
        boolean placed = t < CONTACT;
        BlockState state = placed ? plate : Blocks.AIR.defaultBlockState();
        if (stage.getBlockState(BlockPos.ZERO) != state)
            stage.setBlock(BlockPos.ZERO, state, Block.UPDATE_CLIENTS);
        g.flush();
        if (placed) {
            float close = ease(t, 4, 13) - ease(t, 56, 68);
            float settle = ease(t, 0, 7);
            float pitch = 36 + 20 * close, yaw = -27 + 17 * close;
            var shape = design.plate();
            boolean shortBoard = shape.bedDepth < 12;
            float size = (shortBoard ? 5.5f - .18f * close : 4.67f - .56f * close);
            if (shape.width < 10) size *= 1.045f;
            size *= (.62f + .38f * settle) * (1 - .13f * ease(t, 72, CONTACT));
            float y = (shortBoard ? 27 : 28.7f) + 2.4f * close - 9 * (1 - settle) + bump(t, 7, 2);
            g.blitSprite(SHADOW, 13, 51, 65, 19);
            renderPlate(g, stage, size, y, pitch, yaw);
            // The foil is centred at (8, 4.25, 7.5) in all placed models, before the folded leads.
            float field = Math.min(shape.width - 1, shape.bedDepth - 3) * size;
            float show = ease(t, 9, 14) - ease(t, 59, 65);
            if (show > .001f) engrave(g, t, y, pitch, yaw, field * show);
            if (t < 10) click(g, 82, 18, ease(t, 0, 3) - ease(t, 7, 10), bump(t, 6, 2));
            if (t > 59) {
                float move = ease(t, 64, CONTACT);
                float scale = ease(t, 59, 64) * (2.4f - .38f * move);
                item(g, silicon, Mth.lerp(move, 75, X), Mth.lerp(move, 21.5f, y) - 3 * bump(t, 69, 5), scale);
                click(g, 84, 42, ease(t, 60, 64), bump(t, 73, 3));
            }
        } else {
            present(g, t);
        }
        g.flush();
    }

    private void renderPlate(GuiGraphics g, PonderLevel stage, float size, float y, float pitch, float yaw) {
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(X, y, 62);
            pose.scale(size * 16, -size * 16, size * 16);
            pose.mulPose(Axis.XP.rotationDegrees(pitch));
            pose.mulPose(Axis.YP.rotationDegrees(yaw));
            pose.translate(-.5f, -4.25f / 16, -7.5f / 16);
            Lighting.setupFor3DItems();
            var renderer = Minecraft.getInstance().getBlockRenderer();
            var data = renderer.getBlockModel(plate).getModelData(stage, BlockPos.ZERO, plate, ModelData.EMPTY);
            renderer.renderSingleBlock(plate, pose, g.bufferSource(), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, data, null);
            g.flush();
        } finally {
            pose.popPose();
        }
    }

    private void engrave(GuiGraphics g, float t, float y, float pitch, float yaw, float field) {
        float time = length * (t - 14) / 34;
        int n = 0;
        while (n < starts.length && time >= starts[n] + 5) n++;
        int edge = design.motion().get(Math.min(n, starts.length - 1));
        int from = edge / 25, to = edge % 25;
        float f = n == starts.length ? 1 : Mth.clamp((time - starts[n]) / 5, 0, 1);
        boolean lifted = n > 0 && n < starts.length && time < starts[n];
        if (lifted) {
            to = from;
            from = design.motion().get(n - 1) % 25;
            f = ease(time, starts[n] - 4, starts[n]);
        }
        int color = 0xff000000 | design.color();
        float sy = Mth.sin(pitch * Mth.DEG_TO_RAD);
        float sc = field / 103;
        var pose = g.pose();
        pose.pushPose();
        try {
            // Project the original manual engraving surface onto the foil at constant GUI depth.
            // Its 5x5 socket centres start at (20.5,36.5) and are 19 pixels apart.
            pose.translate(X, y, 110);
            pose.scale(1, sy, 1);
            pose.mulPose(Axis.ZP.rotationDegrees(-yaw));
            pose.scale(sc, sc, 1);
            pose.translate(-58.5f, -74.5f, 0);
            EngravingArt.drawing(g, false, 19, cuts.subList(0, n), color,
                    !lifted && n < starts.length ? from : -1, -1);
            if (!lifted && f > 0 && f < 1) {
                int dx = to % 5 - from % 5, dy = to / 5 - from / 5;
                pose.translate(20.5f + 19 * (from % 5), 36.5f + 19 * (from / 5), 0);
                pose.mulPose(Axis.ZP.rotation((float)Math.atan2(dy, dx)));
                int width = Math.round(19 * f * Mth.sqrt(dx * dx + dy * dy));
                g.fill(0, -2, width, 2, FastColor.ARGB32.lerp(.32f, 0xff0e0e21, color));
                g.fill(0, -1, width, 1, color);
                g.fill(0, 0, width, 1, FastColor.ARGB32.lerp(.68f, color, -1));
            }
        } finally {
            pose.popPose();
        }

        float tool = ease(t, 9, 14) - ease(t, 48, 53);
        if (tool <= .001f) return;
        float u = (Mth.lerp(f, from % 5, to % 5) - 2) * 19 * sc;
        float v = (Mth.lerp(f, from / 5, to / 5) - 2) * 19 * sc;
        float sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        float x = X + u * cos + v * sin;
        float tipY = y + sy * (v * cos - u * sin);
        float lift = 8 * (1 - tool) + (lifted ? 16 * f * (1 - f) : 0);
        pose.pushPose();
        try {
            pose.translate(x, tipY - lift, 0);
            // Lean the handle towards the right near the back edge, keeping the bit on the stroke.
            pose.mulPose(Axis.ZP.rotationDegrees(6 + 27 * (1 - ease(tipY, 13, 36))));
            pose.scale(1.52f * tool, 1.52f * tool, 1);
            pose.translate(6.5, -6.5, 0);
            g.renderItem(chisel, -8, -8);
        } finally {
            pose.popPose();
        }
    }

    private void present(GuiGraphics g, float t) {
        float pop = ease(t, CONTACT, 80);
        float end = ease(t, 95, 100);
        if (t < 79) click(g, 84, 42, 1 - ease(t, 75, 79), bump(t, 73, 3));
        float wave = ease(t, CONTACT, 87);
        if (wave < 1) {
            for (int i = 0; i < 12; i++) {
                float a = i * Mth.PI / 6;
                int x = Math.round(48 + Mth.cos(a) * (10 + 31 * wave));
                int y = Math.round(34 + Mth.sin(a) * (7 + 22 * wave));
                int r = wave < .8f ? 2 : 1;
                int col = 0xff000000 | design.color();
                g.fill(x - r, y, x + r + 1, y + 1, col);
                g.fill(x, y - r, x + 1, y + r + 1, col);
                g.fill(x, y, x + 1, y + 1, -1);
            }
        }
        int w = Math.round(22 * (1 - end));
        if (w > 0) g.blitSprite(SHADOW, 48 - w, 54, 2 * w, 11);
        float y = 35 - 3 * bump(t, 80, 6) + 1.5f * (1 - pop) - 5 * end;
        item(g, result, 48 + 16 * end, y, (1.9f + 1.86f * pop) * (1 - end));
    }

    private static void item(GuiGraphics g, ItemStack stack, float x, float y, float scale) {
        if (scale <= .001f || stack.isEmpty()) return;
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 0);
            pose.scale(scale, scale, 1);
            g.renderItem(stack, -8, -8);
        } finally {
            pose.popPose();
        }
    }

    private static void click(GuiGraphics g, float x, float y, float size, float press) {
        if (size <= .001f) return;
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y + 2 * press, 170);
            float s = size * (1 - .15f * press);
            pose.scale(s, s, 1);
            g.blitSprite(CLICK, -8, -8, 16, 16);
        } finally {
            pose.popPose();
        }
    }

    private static float ease(float t, float a, float b) {
        float f = Mth.clamp((t - a) / (b - a), 0, 1);
        return f * f * (3 - 2 * f);
    }

    private static float bump(float t, float center, float radius) {
        return 1 - ease(Math.abs(t - center), 0, radius);
    }
}

