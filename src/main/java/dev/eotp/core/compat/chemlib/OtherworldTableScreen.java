package dev.eotp.core.compat.chemlib;

import com.mojang.logging.LogUtils;
import com.smashingmods.chemlib.registry.ItemRegistry;
import dev.eotp.core.EOTPCore;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;

final class OtherworldTableScreen extends Screen {
    private static final ResourceLocation BOARD = EOTPCore.id("textures/gui/otherworld_periodic_table.png");
    private static final ResourceLocation INDEX = EOTPCore.id("periodic/otherworld.json");
    private record Entry(TableLayout.Slot slot, ResourceLocation card) {}
    private List<Entry> elements = List.of();
    private TableLayout layout;

    OtherworldTableScreen() {
        super(Component.translatable("item.eotp_core.otherworld_periodic_table").withStyle(ChatFormatting.BOLD));
    }

    @Override
    protected void init() {
        layout = TableLayout.fit(width, height);
        var active = new ArrayList<Entry>();
        var occupied = new HashSet<Integer>();
        try (var reader = minecraft.getResourceManager().openAsReader(INDEX)) {
            var index = GsonHelper.parse(reader);
            for (var entry : index.entrySet()) {
                String name = entry.getKey();
                int position = GsonHelper.getAsInt(entry.getValue().getAsJsonObject(), "slot");
                if (ItemRegistry.getElementByName(name).isEmpty()) continue;
                if (!occupied.add(position)) throw new IllegalArgumentException("Repeated table slot " + position);
                var card = EOTPCore.id("textures/gui/elements/" + name + "_tooltip.png");
                active.add(new Entry(TableLayout.slot(position), card));
            }
        } catch (IOException | RuntimeException error) {
            LogUtils.getLogger().error("Cannot read otherworld periodic table {}", INDEX, error);
        }
        elements = List.copyOf(active);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, Math.min(24, Math.max(3, layout.top() - 15)), 0xFFFFFF);
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.translate(layout.left(), layout.top(), 0);
            pose.scale(layout.scale(), layout.scale(), 1);
            // The board and tooltip share the same three-source-pixels-per-GUI-pixel grid.
            blit(graphics, BOARD, 0, 0, TableLayout.WIDTH, TableLayout.HEIGHT);
            for (var entry : elements) {
                var slot = entry.slot();
                if (!layout.contains(slot, mouseX, mouseY)) continue;
                blit(graphics, entry.card(), 60, 2, 272, 80);
                graphics.renderOutline(slot.x(), slot.y(), TableLayout.CELL, TableLayout.CELL, 0xFFFFFEF5);
                break;
            }
        } finally {
            pose.popPose();
        }
    }

    private static void blit(GuiGraphics graphics, ResourceLocation image, int x, int y, int w, int h) {
        graphics.blit(image, x, y, w, h, 0f, 0f, w * 3, h * 3, w * 3, h * 3);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
