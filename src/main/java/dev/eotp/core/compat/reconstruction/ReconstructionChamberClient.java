package dev.eotp.core.compat.reconstruction;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerScreen;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

final class ReconstructionChamberClient {
    private ReconstructionChamberClient() {}

    static void register(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent event) ->
                event.register(ReconstructionChamber.MENU.get(), ModularUIContainerScreen::new));
        bus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerBlockEntityRenderer(ReconstructionChamber.ENTITY.get(), context -> new ContentsRenderer()));
    }

    /** The brief projection is based solely on a completed conversion, including instant exports. */
    private static final class ContentsRenderer implements BlockEntityRenderer<ReconstructionChamberEntity> {
        @Override public void render(ReconstructionChamberEntity entity, float partial, PoseStack pose,
                                     MultiBufferSource buffers, int light, int overlay) {
            var level = entity.getLevel();
            float progress = entity.projectionProgress(partial);
            if (level == null || (entity.displayed().isEmpty() && progress >= 1)) return;
            var renderer = Minecraft.getInstance().getItemRenderer();
            pose.pushPose();
            pose.translate(.5, .5, .5);
            pose.mulPose(Axis.YP.rotationDegrees(4F * ((level.getGameTime() % 90) + partial)));
            if (!entity.displayed().isEmpty()) {
                pose.pushPose();
                pose.scale(.5F, .5F, .5F);
                renderer.renderStatic(entity.displayed(), ItemDisplayContext.NONE, light, overlay,
                        pose, buffers, level, 0);
                pose.popPose();
            }
            if (progress < 1) {
                var sample = entity.projection();
                var model = renderer.getModel(sample, level, null, 0);
                if (!model.isCustomRenderer()) {
                    float enlarged = 1F - (1F - progress) * (1F - progress);
                    float scale = .51F + .24F * enlarged;
                    pose.scale(scale, scale, scale);
                    pose.translate(-.5, -.5, -.5);
                    var tint = new GhostBuffer(buffers.getBuffer(Sheets.translucentItemSheet()), .8F * (1F - progress));
                    renderer.renderModelLists(model, sample, LightTexture.FULL_BRIGHT, overlay, pose, tint);
                }
            }
            pose.popPose();
        }
    }

    private record GhostBuffer(VertexConsumer target, float opacity) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { target.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) {
            target.setColor(r, g, b, Math.round(a * opacity));
            return this;
        }
        @Override public VertexConsumer setUv(float u, float v) { target.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { target.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { target.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { target.setNormal(x, y, z); return this; }
    }
}
