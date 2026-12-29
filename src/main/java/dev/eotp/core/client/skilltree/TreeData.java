package dev.eotp.core.client.skilltree;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import java.util.List;

record TreeData(String id, Component name, int level, float xp, float required, Icon icon,
                List<Row> rows, Component extra) {
    interface Icon { void draw(GuiGraphics g,int x,int y,int size); }
    record Row(Component name, Component value, Component tooltip, Runnable action) {}
}
