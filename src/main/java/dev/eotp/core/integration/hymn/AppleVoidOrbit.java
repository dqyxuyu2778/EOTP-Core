package dev.eotp.core.integration.hymn;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.eotp.core.EOTPCore;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Apple-ice output overlay for the existing void-conversion JEI category. */
enum AppleVoidOrbit implements IDrawable {
    INSTANCE;

    private static final ResourceLocation TEXTURE = EOTPCore.id("textures/gui/hymn_void/apple_orbits.png");
    private static final int SIZE = 28;
    private static final int CELL = 2 * SIZE;
    private static final int COLUMNS = 8;
    private static final int ATLAS = CELL * COLUMNS;
    private static final int FRAMES = 60;
    private static final int FRAME_MS = 40;

    @Override
    public int getWidth() { return SIZE; }

    @Override
    public int getHeight() { return SIZE; }

    static int frameAt(long millis) {
        return Math.floorMod(millis, FRAME_MS * FRAMES) / FRAME_MS;
    }

    @Override
    public void draw(GuiGraphics graphics, int x, int y) {
        int frame = frameAt(Util.getMillis());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            graphics.blit(TEXTURE, x, y, SIZE, SIZE, (frame % COLUMNS) * (float) CELL,
                    (frame / COLUMNS) * (float) CELL, CELL, CELL, ATLAS, ATLAS);
        } finally {
            RenderSystem.disableBlend();
        }
    }
}
