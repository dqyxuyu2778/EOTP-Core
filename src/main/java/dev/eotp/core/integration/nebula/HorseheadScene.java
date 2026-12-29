package dev.eotp.core.integration.nebula;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Variant;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import snownee.lychee.client.gui.RenderElement;
import snownee.lychee.util.ui.ElementRenderer;

import static dev.eotp.core.integration.nebula.HorseheadMotion.*;

/** One non-interactive Lychee decoration per matching recipe layout. */
final class HorseheadScene extends RenderElement {
    private static final ResourceLocation CLICK = ResourceLocation.parse("lychee:right_click");
    private static final ResourceLocation ARM = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");
    private static final BlockPos[] STRIP = { BlockPos.ZERO.north(), BlockPos.ZERO, BlockPos.ZERO.south() };

    private final ItemStack input = item("horsehead_nebula_fragment");
    private final ItemStack output = item("activated_horsehead_nebula_fragment");
    private Level source;
    private PonderLevel stage;
    private Horse actor;
    private long origin;

    static void install() {
        ElementRenderer.register(HorseheadElement.sceneType(), element -> new HorseheadScene());
    }

    private static ItemStack item(String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("kubejs", name)).getDefaultInstance();
    }

    private void changeLevel(Level level) {
        source = level;
        stage = null;
        actor = null;
        if (level == null) return;
        stage = new PonderLevel(BlockPos.ZERO, level);
        for (var pos : STRIP) stage.setBlock(pos, Blocks.GRASS_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        actor = new Horse(EntityType.HORSE, stage);
        actor.setVariant(Variant.CHESTNUT);
        actor.setPos(.5, 1, .5);
        actor.yBodyRot = actor.yBodyRotO = 0;
        origin = Util.getMillis();
    }

    @Override
    public void render(GuiGraphics g) {
        var mc = Minecraft.getInstance();
        if (mc.level != source) changeLevel(mc.level);
        if (actor == null || width() <= 0 || height() <= 0) return;
        float t = ((Util.getMillis() - origin) % (PERIOD * 50L)) / 50f;
        var pose = g.pose();
        g.flush();
        pose.pushPose();
        try {
            // The Lychee JEI adapter subtracts this widget's origin before calling render.
            pose.translate(x(), y(), 0);
            pose.scale(width() / WIDTH, height() / HEIGHT, 1);
            drawStage(g, mc, t);
            drawCues(g, t);
            g.flush();
        } finally {
            pose.popPose();
        }
    }

    private void drawStage(GuiGraphics g, Minecraft mc, float t) {
        actor.yHeadRot = actor.yHeadRotO = turn(t);
        actor.setXRot(pitch(t));
        actor.xRotO = actor.getXRot();
        actor.tickCount = (int)t;
        var pose = g.pose();
        var buffers = g.bufferSource();
        pose.pushPose();
        try {
            pose.translate(ORIGIN_X, ORIGIN_Y, 70);
            pose.scale(BLOCK, -BLOCK, BLOCK);
            pose.mulPose(Axis.XP.rotationDegrees(TILT));
            pose.mulPose(Axis.YP.rotationDegrees(YAW - 90));
            Lighting.setupFor3DItems();
            for (var pos : STRIP) {
                pose.pushPose();
                try {
                    pose.translate(-.5, -1, pos.getZ() - .5);
                    mc.getBlockRenderer().renderSingleBlock(stage.getBlockState(pos), pose, buffers,
                            LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                            net.neoforged.neoforge.client.model.data.ModelData.EMPTY, null);
                } finally {
                    pose.popPose();
                }
            }
            // Keep the 3D depth test on. Do not alter dispatcher's global camera/shadow flags.
            buffers.endBatch();
            Lighting.setupForEntityInInventory();
            mc.getEntityRenderDispatcher().getRenderer(actor).render(actor, 0f, 1f, pose, buffers, LightTexture.FULL_BRIGHT);
            buffers.endBatch();
        } finally {
            pose.popPose();
            Lighting.setupFor3DItems();
        }
    }

    private void drawCues(GuiGraphics g, float t) {
        var pose = g.pose();
        float x = handX(t), y = handY(t), size = handSize(t);
        if (size > .001f) {
            pose.pushPose();
            try {
                pose.translate(x - 3.2f * size, y + 3.2f * size, 102);
                pose.mulPose(Axis.ZP.rotationDegrees(45));
                pose.scale(1.343503f * size, .7424621f * size, 1);
                g.blit(ARM, 0, 0, 4, 12, 44f, 32f, 4, -12, 64, 64);
            } finally {
                pose.popPose();
            }
        }
        drawItem(g, input, x, y, inputSize(t));
        drawItem(g, output, outX(t), outY(t), outputSize(t));
        pose.pushPose();
        try {
            pose.translate(11, clickY(t), 170);
            float clickScale = 1f - press(t) / 8f;
            pose.scale(clickScale, clickScale, 1);
            g.blitSprite(CLICK, -8, -8, 16, 16);
        } finally {
            pose.popPose();
        }
        for (int i = 0; i < SPARKS; i++) {
            float a = sparkAge(t, i);
            if (a <= 0 || a >= 1) continue;
            int radius = a > .17f && a < .58f ? 1 : 0;
            int color = sparkColor(i);
            pose.pushPose();
            try {
                pose.translate(sparkX(a, i) - .5f, sparkY(a, i) - .5f, 180);
                g.fill(-radius, 0, radius + 1, 1, color);
                if (radius > 0) g.fill(0, -1, 1, 2, color);
            } finally {
                pose.popPose();
            }
        }
    }

    private static void drawItem(GuiGraphics g, ItemStack item, float x, float y, float size) {
        if (size <= .001f || item.isEmpty()) return;
        var pose = g.pose();
        pose.pushPose();
        try {
            pose.translate(x, y, 0);
            float scale = 15f * size / 16f;
            pose.scale(scale, scale, 1);
            g.renderItem(item, -8, -8);
        } finally {
            pose.popPose();
        }
    }
}

