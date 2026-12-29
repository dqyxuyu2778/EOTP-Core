package dev.eotp.core.compat.aurora.client;

import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import velrondevs.botania.registry.BotaniaItems;
import velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;

/** Optional Botania class, loaded only when the celebration page is present. */
final class CelebrationSpreader extends GuiGameElement.GuiRenderBuilder {
    private final ManaSpreaderBlockEntity spreader;

    static GuiGameElement.GuiRenderBuilder create(BlockEntity tile) {
        return tile instanceof ManaSpreaderBlockEntity spreader ? new CelebrationSpreader(spreader) : null;
    }

    private CelebrationSpreader(ManaSpreaderBlockEntity spreader) {
        this.spreader = spreader;
        // The native renderer adds 90 degrees around Y. Face the eastward link with the -Z aperture.
        spreader.setRotationX(180);
        spreader.setRotationY(0);
        spreader.getItemHandler().setItem(0, BotaniaItems.lensFirework.getDefaultInstance());
    }

    @Override public void render(GuiGraphics graphics) {
        var renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(spreader);
        if (renderer == null) return;
        // The native BER includes the rotating core, lens AND outer shell. GuiGameElement.of(tile)
        // would draw the unrotated block model a second time over the aperture.
        var pose = graphics.pose();
        prepareMatrix(pose);
        try {
            transformMatrix(pose);
            renderer.render(spreader, 0, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            graphics.bufferSource().endBatch();
        } finally {
            cleanUpMatrix(pose);
        }
    }
}
