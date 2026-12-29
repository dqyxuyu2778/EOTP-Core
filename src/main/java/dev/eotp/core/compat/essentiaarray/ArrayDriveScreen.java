package dev.eotp.core.compat.essentiaarray;

import appeng.client.gui.Icon;
import appeng.me.cells.BasicCellInventory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ArrayDriveScreen extends AbstractContainerScreen<ArrayDriveMenu> {
    private static final ResourceLocation DRIVE = ResourceLocation.fromNamespaceAndPath("ae2", "textures/guis/drive.png");
    private static final int INK = 0x393944;
    private int selected;
    private final int detailX;

    public ArrayDriveScreen(ArrayDriveMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        detailX = menu.cellSlots == EssentiaArray.Tier.I.driveSlots ? 178 : 160;
        imageWidth = detailX + 76;
        imageHeight = Math.max(menu.inventoryTop + 78, 150);
        titleLabelY = 5;
        inventoryLabelY = menu.inventoryTop - 10;
    }
    @Override protected void renderBg(GuiGraphics g, float tick, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x,y,x+imageWidth,y+imageHeight,0xff353441);
        g.fill(x+1,y+1,x+imageWidth-1,y+imageHeight-1,0xfff2f2f2);
        g.fill(x+2,y+2,x+imageWidth-2,y+imageHeight-2,0xffcbccd4);
        g.fill(x+detailX-1,y+17,x+detailX+69,y+18,0xff9a9fb4);
        for (Slot s : menu.slots) {
            g.blit(DRIVE,x+s.x,y+s.y,71,14,18,18);
            if (s.index < menu.cellSlots && !s.hasItem()) {
                Icon.BACKGROUND_STORAGE_CELL.getBlitter().dest(x+s.x,y+s.y).blit(g);
            }
            if (s.index < menu.cellSlots && isHovering(s.x,s.y,16,16,mx,my)) selected = s.index;
        }
    }
    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {
        super.renderLabels(g,mx,my);
        int count = 0;
        for (int i=0; i<menu.cellSlots; i++) if (menu.getSlot(i).hasItem()) count++;
        var occupied = label("occupied",count,menu.cellSlots);
        g.drawString(font,occupied,imageWidth-8-font.width(occupied),titleLabelY,INK,false);
        int x=detailX;
        g.drawString(font,label("slot",selected+1),x,23,INK,false);
        ItemStack stack=menu.getSlot(selected).getItem();
        if (stack.isEmpty()) {
            g.drawString(font,label("empty"),x,41,INK,false);
            return;
        }
        g.renderItem(stack,x,36);
        g.drawWordWrap(font,stack.getHoverName(),x,56,68,INK);
        var cell = BasicCellInventory.createInventory(stack, null);
        if (cell != null) {
            long used=cell.getUsedBytes(), total=cell.getTotalBytes();
            g.drawString(font,label("capacity"),x,86,INK,false);
            g.drawString(font,net.minecraft.network.chat.Component.literal(String.format(java.util.Locale.ROOT,"%.1f / %d MiB",used/1048576.0,total/1048576)),x,98,INK,false);
            g.fill(x,111,x+66,114,0xff9a9fb4);
            if(total>0) g.fill(x,111,x+(int)(66*used/total),114,0xff60a99d);
            g.drawString(font,label("types"),x,121,INK,false);
            g.drawString(font,cell.getStoredItemTypes()+" / "+cell.getTotalItemTypes(),x,133,INK,false);
        }
    }
    private static Component label(String key,Object... args) {
        return Component.translatable("gui.eotp_core.arcane_drive."+key,args);
    }
    @Override public void render(GuiGraphics g,int x,int y,float tick) {
        super.render(g,x,y,tick);
        renderTooltip(g,x,y);
    }
}
