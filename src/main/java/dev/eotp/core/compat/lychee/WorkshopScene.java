package dev.eotp.core.compat.lychee;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.createmod.catnip.render.FluidRenderHelper;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/** Client illustration. No ticks, particles or entities are dispatched into the player's world. */
final class WorkshopScene {
    private static final ResourceLocation CLICK = ResourceLocation.parse("lychee:right_click");
    private static final ResourceLocation FIRE = ResourceLocation.parse("aether:fire_crystal");
    private static final FluidRenderHelper<FluidStack> FLUID = new FluidRenderHelper<>();
    private static final int LIGHT = LightTexture.FULL_BRIGHT;
    private static final BlockState SLAB = Blocks.SMOOTH_STONE_SLAB.defaultBlockState();
    private static final BlockState TRIM = Blocks.POLISHED_ANDESITE_SLAB.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockPos BASE = BlockPos.ZERO.below();
    private static final BlockPos[] DECK = BlockPos.betweenClosedStream(-1, -1, -1, 1, -1, 1)
            .map(BlockPos::immutable).toArray(BlockPos[]::new);
    private final ConversionCard page;
    private final List<ItemStack> ingredients = new ArrayList<>(4);
    private final ItemStack bucket = Items.BUCKET.getDefaultInstance();
    private final boolean basin;
    private final boolean vessel;
    private boolean initialized;
    private Entity fire;

    WorkshopScene(ConversionCard page) {
        this.page = page;
        basin = "immersed".equals(page.kind());
        vessel = "capture".equals(page.kind());
        for (var ingredient : page.recipe().getIngredients()) {
            var items = ingredient.getItems();
            if (items.length > 0) ingredients.add(items[0]);
        }
    }

    void draw(GuiGraphics g, PonderLevel stage, float t) {
        if (!initialized) {
            for (var p : DECK)
                stage.setBlock(p, ((p.getX() + p.getZ()) & 1) == 0 ? TRIM : SLAB, Block.UPDATE_CLIENTS);
            if (vessel) {
                var crystal = BuiltInRegistries.ENTITY_TYPE.getOptional(FIRE);
                if (crystal.isPresent()) fire = crystal.get().create(stage);
            }
            initialized = true;
        }
        float hit = switch (page.kind()) {
            case "hammer" -> 42;
            case "aurora" -> 53;
            case "capture" -> 55;
            default -> 58;
        };
        var state = vessel ? AIR : t >= hit && page.replacement() != null ? page.replacement() : page.target();
        if (stage.getBlockState(BlockPos.ZERO) != state) stage.setBlock(BlockPos.ZERO, state, Block.UPDATE_CLIENTS);
        var p = g.pose();
        p.pushPose();
        try {
            p.translate(48, 50, 65);
            p.scale(17, -17, 17);
            p.mulPose(Axis.XP.rotationDegrees(25));
            p.mulPose(Axis.YP.rotationDegrees(-32));
            Lighting.setupFor3DItems();
            for (var pos : DECK) {
                p.pushPose();
                p.translate(pos.getX() - .5f, -.5f, pos.getZ() - .5f);
                block(g, stage.getBlockState(pos));
                p.popPose();
            }
            if (basin && !state.getFluidState().isEmpty()) {
                // Keep the source and any replacement on the deck's one centre tile.
                FLUID.renderFluidBox(state.getFluidState(), -.5f, .002f, -.5f, .5f, .83f, .5f,
                        g.bufferSource(), p, LIGHT, false, true);
            } else if (!state.isAir()) {
                p.pushPose();
                p.translate(-.5f, 0, -.5f);
                block(g, state);
                p.popPose();
            }
            g.flush();
        } finally {
            p.popPose();
        }
        if (ingredients.isEmpty()) return;
        switch (page.kind()) {
            case "hammer" -> hammer(g, t);
            case "aurora" -> aurora(g, t);
            case "capture" -> capture(g, t);
            default -> immersed(g, t);
        }
    }

    private void hammer(GuiGraphics g, float t) {
        float lift = soft(t, 13, 31) - soft(t, 32, 42);
        float strike = soft(t, 34, 42) - soft(t, 42, 57);
        float x = 25 + lift * 2 + strike * 11;
        float y = 32 - 16 * lift - 2 * strike;
        item(g, ingredients.getFirst(), x, y, 1.47f * (1 - soft(t, 57, 72)), -42 * lift + 19 * strike);
        click(g, t, 34, 61, 18);
        burst(g, t - 42, 46, 32, 0xfffac171);
        if (t >= 42) {
            float rise = soft(t, 42, 56);
            boolean keepsRock = page.replacement() == null;
            item(g, page.result(), 48 + 17 * rise, 34 + (keepsRock ? -3 : 9) * rise - 12 * arc(rise)
                    + bob(t), 1.08f * rise, 0);
        }
    }

    private void aurora(GuiGraphics g, float t) {
        float tilt = soft(t, 17, 32) - soft(t, 52, 63);
        item(g, t >= 53 ? bucket : ingredients.getFirst(), 28 + 7 * tilt, 17 + 3 * tilt,
                1.16f * (1 - soft(t, 66, 82)), 62 * tilt);
        click(g, t, 22, 58, 17);
        if (t > 25 && t < 54) {
            for (int i = 0; i < 9; i++) {
                float q = (t - 25 + i * 1.7f) % 14 / 14;
                if (q > (t - 25) / 10 || q < (t - 45) / 9) continue;
                int x = (int)(42 + 7 * q), y = (int)(20 + 15 * q * q);
                g.fill(x - 1, y, x + 3, y + 3, 177, (i & 1) == 0 ? 0xff53efd8 : 0xffad8fed);
                g.fill(x, y, x + 1, y + 3, 178, 0xffd5ffff);
            }
        }
        burst(g, t - 53, 48, 33, 0xff74fff5);
    }

    private void capture(GuiGraphics g, float t) {
        float taken = soft(t, 37, 55);
        float x = 21 + 20 * soft(t, 17, 44) + 7 * soft(t, 54, 68);
        float y = 37 - 9 * soft(t, 15, 43) + 2 * soft(t, 54, 70);
        if (fire != null && t < 55) {
            var p = g.pose();
            p.pushPose();
            try {
                float size = 17 * (1 - taken);
                p.translate(Mth.lerp(taken, 64 - .21f * t, x), Mth.lerp(taken, 34 + 2 * bob(t), y), 118);
                p.scale(size, -size, size);
                p.mulPose(Axis.YP.rotationDegrees(25 + t * 3));
                Lighting.setupForEntityInInventory();
                fire.tickCount = (int)t;
                var r = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(fire);
                r.render(fire, 0, t % 1, p, g.bufferSource(), LIGHT);
                g.flush();
            } finally {
                Lighting.setupFor3DItems();
                p.popPose();
            }
        }
        item(g, t >= 55 ? page.result() : ingredients.getFirst(), x, y + (t >= 63 ? bob(t) : 0),
                1.32f + .23f * taken, -12 * (soft(t, 17, 36) - soft(t, 40, 57)));
        click(g, t, 28, 61, 15);
        burst(g, t - 55, 47, 27, 0xfffc8f32);
    }

    private void immersed(GuiGraphics g, float t) {
        int n = ingredients.size();
        for (int i = 0; i < n; i++) {
            float q = soft(t, 9 + 5 * i, 35 + 5 * i);
            float x = (i - (n - 1) * .5f) * 17;
            float size = (1 - .34f * q) * (1 - soft(t, 40 + 5 * i, 51 + 2 * i));
            item(g, ingredients.get(i), 48 + x * (1 - .84f * q), 13 + 27 * q * q + bob(t + 3 * i),
                    size, -15 * arc(q));
        }
        for (int i = 0; i < 13; i++) {
            float q = (t - 32 - 2 * i) / 16;
            if (q <= 0 || q >= 1) continue;
            int x = 41 + i * 11 % 13, y = (int)(36 + i % 5 - 11 * q);
            g.fill(x, y, x + 2, y + 2, 141, 0xa9cefbff);
            g.fill(x, y, x + 1, y + 1, 142, 0xffffffff);
        }
        burst(g, t - 58, 48, 39, 0xffdcfaff);
        if (!page.result().isEmpty() && t >= 58) {
            float rise = soft(t, 58, 74);
            item(g, page.result(), 48, 40 - 19 * rise + bob(t), rise * 1.12f, 0);
        }
    }

    private static void block(GuiGraphics g, BlockState s) {
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(s, g.pose(), g.bufferSource(), LIGHT,
                OverlayTexture.NO_OVERLAY, net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
    }

    private static void item(GuiGraphics g, ItemStack stack, float x, float y, float size, float angle) {
        if (stack.isEmpty() || size < .025f) return;
        var p = g.pose();
        p.pushPose();
        try {
            p.translate(x, y, 20);
            p.mulPose(Axis.ZP.rotationDegrees(angle));
            p.scale(size, size, 1);
            g.renderItem(stack, -8, -8);
        } finally {
            p.popPose();
        }
    }

    private static void click(GuiGraphics g, float t, int at, int x, int y) {
        if (t < at - 11 || t > at + 10) return;
        int d = Math.abs(t - at) < 3 ? 5 : 7;
        var p = g.pose();
        p.pushPose();
        p.translate(0, 0, 206);
        g.blitSprite(CLICK, x - d, y - d, d * 2, d * 2);
        p.popPose();
    }

    private static void burst(GuiGraphics g, float age, float x, float y, int color) {
        if (age < 0 || age > 17) return;
        float q = age / 17;
        for (int i = 0; i < 13; i++) {
            float r = (10 + i % 5 * 3) * (1 - (1 - q) * (1 - q));
            int u = Math.round(x + r * Mth.cos(i * 2.39996f)), v = Math.round(y + r * Mth.sin(i * 2.39996f) + 4 * q);
            int n = q > .58 ? 1 : 2;
            g.fill(u, v, u + n, v + n, 218, ((i % 3 == 0 ? -1 : color) & 0xffffff) | ((int)(254 * (1 - q * q)) << 24));
        }
    }

    private static float soft(float t, float a, float b) {
        float f = Mth.clamp((t - a) / (b - a), 0, 1);
        return f * f * (3 - 2 * f);
    }
    private static float bob(float t) { return Mth.sin(t * .23f) * 1.4f; }
    private static float arc(float t) { return 4 * (1 - t) * t; }
}
