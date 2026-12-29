package dev.eotp.core.dimension.machine;


import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import javax.xml.parsers.DocumentBuilderFactory;

final class FurnacePanel {
    static final ResourceLocation LIT = ResourceLocation.withDefaultNamespace("container/furnace/lit_progress");
    static final ResourceLocation ARROW = ResourceLocation.withDefaultNamespace("container/furnace/burn_progress");
    private static final ResourceLocation SMELTER = ResourceLocation.parse("betterend:textures/gui/smelter_gui.png");
    private final ModularUI panel;
    private final UIElement flameOrigin;
    private final UIElement arrowOrigin;
    private final Indicator flame;
    private final Indicator arrow;

    @FunctionalInterface
    private interface Indicator {
        void draw(GuiGraphics graphics, int x, int y);
    }

    private FurnacePanel(String xml, Indicator flame, Indicator arrow) {
        this.flame = flame;
        this.arrow = arrow;
        try (var input = FurnacePanel.class.getResourceAsStream("/assets/betterend/ui/" + xml + ".xml")) {
            UI ui = UI.of(DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(input));
            flameOrigin = ui.selectId("flame", UIElement.class).findFirst().orElseThrow();
            arrowOrigin = ui.selectId("arrow", UIElement.class).findFirst().orElseThrow();
            panel = ModularUI.of(ui);
            panel.init(176, 166);
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load furnace panel " + xml, e);
        }
    }

    static FurnacePanel smelter(EndStoneSmelterMenu menu) {
        return new FurnacePanel("end_stone_smelter", (graphics, x, y) -> {
            if (menu.isBurning()) {
                int amount = Mth.clamp(menu.getFuelProgress(), 0, 13);
                graphics.blit(SMELTER, x, y + 12 - amount, 176, 12 - amount, 14, amount + 1);
            }
        }, (graphics, x, y) -> graphics.blit(SMELTER, x, y, 176, 14,
                Mth.clamp(menu.getSmeltProgress(), 0, 24) + 1, 16));
    }

    static FurnacePanel ordinary(FurnaceMenus.Ordinary menu) {
        return new FurnacePanel("dimension_furnace", (graphics, x, y) -> {
            if (menu.isLit()) {
                int rows = Mth.ceil(menu.getLitProgress() * 13) + 1;
                graphics.blitSprite(LIT, 14, 14, 0, 14 - rows, x, y + 14 - rows, 14, rows);
            }
        }, (graphics, x, y) -> graphics.blitSprite(ARROW, 24, 16, 0, 0,
                x, y, Mth.ceil(menu.getBurnProgress() * 24), 16));
    }

    void render(GuiGraphics graphics, int left, int top, int mouseX, int mouseY, float delta) {
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(left, top, 0);
            panel.getWidget().render(graphics, mouseX - left, mouseY - top, delta);
            graphics.flush();
            flame.draw(graphics, Math.round(flameOrigin.getPositionX()), Math.round(flameOrigin.getPositionY()));
            arrow.draw(graphics, Math.round(arrowOrigin.getPositionX()), Math.round(arrowOrigin.getPositionY()));
        } finally {
            graphics.pose().popPose();
        }
    }

    void close() { panel.onRemoved(); }
}
