package dev.eotp.core.engraving;

import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

final class EngravingScreen extends AbstractContainerScreen<EngravingMenu> {
    private final int pitch, firstX, cutColor;
    private int anchor = -1;
    private boolean dragging, moved, waiting;
    private final ItemStack icon, silicon, product;

    EngravingScreen(EngravingMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = menu.mask ? 139 : 176;
        imageHeight = menu.mask ? 176 : 144;
        pitch = menu.mask ? 24 : 19;
        firstX = menu.mask ? 21 : 20;
        cutColor = menu.design == null ? EngravingArt.CERTUS : 0xff000000 | menu.design.color();
        icon = menu.mask ? (menu.preview() ? Circuits.mask(menu.design) : Circuits.BLANK.toStack())
                : new ItemStack(Circuits.item(menu.design.board()));
        silicon = menu.mask ? ItemStack.EMPTY : new ItemStack(Circuits.item(menu.design.silicon()));
        product = menu.mask ? ItemStack.EMPTY : new ItemStack(Circuits.item(menu.design.result()));
    }

    @Override protected void renderLabels(GuiGraphics g, int mx, int my) {}

    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        int x = mx - leftPos, y = my - topPos;
        g.pose().pushPose();
        g.pose().translate(leftPos, topPos, 0);
        EngravingArt.shell(g, imageWidth, imageHeight);
        g.renderItem(icon, 6, 3);
        fitted(g, title, 25, 7, menu.mask ? 92 : 71, EngravingArt.INK);
        EngravingArt.close(g, imageWidth - 19, 5, hit(x,y,imageWidth-19,5,13,13));
        EngravingArt.drawing(g, menu.mask, pitch, Arrays.stream(menu.trace.edges()).boxed().toList(), cutColor,
                anchor, menu.preview() ? -1 : point(x,y));
        if (menu.mask) {
            boolean enabled = !waiting && (menu.preview() || menu.trace.count() > 0);
            boolean hover = enabled && hit(x,y,78,152,54,17);
            fitted(g, Circuits.tr("free",menu.trace.count()), 8, 156, 65, EngravingArt.INK);
            g.fill(78,152,132,169,0xff414052);
            g.fill(79,153,131,168,0xffeeeefa);
            g.fill(80,154,131,168,enabled ? hover ? 0xff847db1 : 0xff686982 : 0xff989caf);
            g.drawCenteredString(font,Circuits.tr(menu.preview() ? "close" : "finish"),105,157,0xffffffff);
        } else drawBoard(g, menu.design, icon, silicon, product, menu.trace.count());
        g.pose().popPose();
        if (menu.mask && !menu.preview() && hit(x,y,78,152,54,17))
            g.renderTooltip(font,Circuits.tr("mask_warning"),mx,my);
        if (!menu.mask && hit(x,y,114,30,55,55))
            g.renderTooltip(font,Circuits.tr("lift"),mx,my);
    }

    static void drawBoard(GuiGraphics g, CircuitPattern pattern, ItemStack icon, ItemStack silicon, ItemStack product, int filled) {
        int cutColor = 0xff000000 | pattern.color();
        EngravingArt.pattern(g,114,30,10,pattern.edges(),cutColor);
        g.fill(130,105,137,107,EngravingArt.RIM); g.fill(130,125,137,127,EngravingArt.RIM);
        g.fill(136,105,138,127,EngravingArt.RIM); g.fill(138,115,143,117,EngravingArt.RIM);
        for (int i=0;i<5;++i) g.fill(141+i,111+i,142+i,121-i,EngravingArt.RIM);
        item(g,114,97,18,icon); item(g,114,117,18,silicon); item(g,147,105,22,product);
        int total=pattern.edges().size();
        fitted(g,Circuits.tr("progress",filled,total),7,131,53,EngravingArt.INK);
        g.fill(62,132,107,138,-1); g.fill(62,132,106,137,EngravingArt.RIM);
        g.fill(63,133,106,137,0xff474959);
        if (filled>0) g.fill(63,133,63+43*filled/total,137,cutColor);
    }

    private static void item(GuiGraphics g,int x,int y,int size,ItemStack stack) {
        g.fill(x,y,x+size,y+size,-1); g.fill(x,y,x+size-1,y+size-1,EngravingArt.RIM);
        g.fill(x+1,y+1,x+size-1,y+size-1,0xffadb0c4);
        g.renderItem(stack,x+size/2-8,y+size/2-8);
    }
    static void fitted(GuiGraphics g,Component label,int x,int y,int width,int color) {
        var font = net.minecraft.client.Minecraft.getInstance().font;
        float scale = Math.min(1F, (float)width / Math.max(1,font.width(label)));
        g.pose().pushPose();
        g.pose().translate(x, y + 4 * (1-scale), 0);
        g.pose().scale(scale,scale,1);
        g.drawString(font,label,0,0,color,false);
        g.pose().popPose();
    }

    private static boolean hit(double x,double y,int l,int t,int w,int h) {
        return x>=l && x<l+w && y>=t && y<t+h;
    }
    private int point(double x,double y) {
        int col = (int)Math.round((x-firstX)/pitch), row = (int)Math.round((y-36)/pitch);
        if (col<0 || col>4 || row<0 || row>4) return -1;
        double dx=x-firstX-col*pitch, dy=y-36-row*pitch;
        return dx*dx+dy*dy<=46 ? row*5+col : -1;
    }

    private void send(int action) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,action);
    }
    private void cut(int next) {
        if (next == anchor || next == -1 || anchor == -1 || waiting) return;
        int action=anchor*25+next;
        var result=menu.trace.connect(anchor,next);
        if (result==CircuitTrace.Result.IGNORED && CircuitTrace.step(anchor,next)==0) return;
        anchor=next;
        if (result!=CircuitTrace.Result.IGNORED) send(action);
        moved=true;
        waiting=result==CircuitTrace.Result.BROKEN || result==CircuitTrace.Result.COMPLETE;
    }
    private void lift() { anchor=-1; dragging=false; moved=false; }

    @Override public boolean mouseClicked(double mx,double my,int button) {
        if (button==1) { lift(); return true; }
        if (button!=0 || waiting) return true;
        double x=mx-leftPos, y=my-topPos;
        if (hit(x,y,imageWidth-19,5,13,13)) { onClose(); return true; }
        if (menu.mask && hit(x,y,78,152,54,17)) {
            if (menu.preview()) onClose();
            else if (menu.trace.count()>0) { waiting=true; send(CircuitTrace.FINISH); }
            return true;
        }
        if (menu.preview()) return true;
        int p=point(x,y);
        if (p<0 || p==anchor) { lift(); return true; }
        if (anchor<0) anchor=p; else cut(p);
        // A sequence of clicks retains the end point. A drag releases it on mouse-up.
        dragging=true;
        moved=false;
        return true;
    }

    @Override public boolean mouseDragged(double mx,double my,int button,double dx,double dy) {
        if (button!=0 || !dragging || waiting) return true;
        // Walk the drag segment so low frame rates cannot skip intermediate sockets.
        int steps = Math.clamp((int)Math.ceil(Math.hypot(dx,dy) / 4.0), 1, 128);
        for (int i=1; i<=steps && !waiting; i++) {
            double remain = 1.0 - (double)i / steps;
            cut(point(mx-leftPos-dx*remain,my-topPos-dy*remain));
        }
        return true;
    }
    @Override public boolean mouseReleased(double mx,double my,int button) {
        if (button==0 && dragging) {
            cut(point(mx-leftPos,my-topPos));
            dragging=false;
            if (moved) lift();
        }
        return true;
    }

    @Override public boolean keyPressed(int key,int scanCode,int modifiers) {
        if (key==GLFW.GLFW_KEY_SPACE) { lift(); return true; }
        return super.keyPressed(key,scanCode,modifiers);
    }
}
