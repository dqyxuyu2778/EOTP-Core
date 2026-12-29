package dev.eotp.core.fusion;

import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerScreen;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import static dev.eotp.core.fusion.FusionLayout.*;
import static dev.eotp.core.fusion.FusionScreen.text;

final class FusionPanel implements IGuiTexture {
    private static final ResourceLocation SKIN = FusionRecipe.id("textures/gui/fusion/fusion_dark.png");
    private static final int INK=0xffe6edf8, SOFT=0xffadb1ca, ACCENT=0xff81dffe, MINT=0xff8bf1ca;
    private static final int[] BAND={0xff5270df,0xff748ff1,0xff9bbcff,0xffa2e2ff};
    private final FusionScreen view;
    FusionPanel(FusionScreen view){this.view=view;}
    private static void centered(GuiGraphics g,Component s,int y,int color) {
        var font=Minecraft.getInstance().font;
        g.drawString(font,s,CENTER_X-font.width(s)/2,y,color,false);
    }
    private static void bevel(GuiGraphics g,int x,int y,int w,int h,int top,int low,int mid) {
        g.fill(x,y,x+w,y+h,low);
        g.fill(x,y,x+w-1,y+h-1,top);
        g.fill(x+1,y+1,x+w-1,y+h-1,mid);
    }
    private static void wire(GuiGraphics g,int side,int fraction,int ink) {
        int x=0,y=0;
        for(int i=0; i<=fraction*51/100; i++){
            x=CENTER_X+side*(66-i);
            y=CENTER_Y-Math.max(0,Math.min(10,Math.min(i-11,42-i)));
            g.fill(x,y,x+1,y+1,ink);
        }
        g.fill(x-1,y-1,x+2,y+2,0xfffbf3ff);
    }
    static void refit(ModularUI ui) {
        // The normal Screen.Init.Pre hook recenters LDLib2 and the vanilla menu together.
        // No new container is opened. Screen initialization also handles the first packet.
        if (ui != null && ui.getScreen() instanceof ModularUIContainerScreen screen
                && screen == Minecraft.getInstance().screen && screen.width > 0 && screen.height > 0) {
            screen.resize(Minecraft.getInstance(),screen.width,screen.height);
        }
    }

    @Override public void draw(GuiGraphics g,float mx,float my,float x,float y,float w,float h,float partial) {
        if (w<=0 || h<=0) return;
        int width = screenWidth(view.sides.size());
        int extra = margin(view.sides.size());
        g.pose().pushPose();
        try {
            g.pose().translate(x,y,0);
            g.pose().scale(w/width,h/SCREEN_H,1);
            g.pose().translate(extra,0,0);
            paint(g,(mx-x)*width/w-extra,(my-y)*SCREEN_H/h,extra);
        } finally {g.pose().popPose();}
    }

    private static void drawSkin(GuiGraphics g, int extra) {
        // Draw at native resolution. Stretch only two plain one-pixel spacers, never a slot.
        final int sourceWidth=234, edge=14, bottom=140;
        g.blit(SKIN,-extra,0,0,0,edge,bottom,sourceWidth,SCREEN_H);
        g.blit(SKIN,edge,0,edge+(sourceWidth-SCREEN_W)/2,0,SCREEN_W-2*edge,bottom,sourceWidth,SCREEN_H);
        g.blit(SKIN,SCREEN_W-edge+extra,0,sourceWidth-edge,0,edge,bottom,sourceWidth,SCREEN_H);
        g.blit(SKIN,-extra,bottom,0,bottom,INVENTORY_X,SCREEN_H-bottom,sourceWidth,SCREEN_H);
        g.blit(SKIN,SCREEN_W-INVENTORY_X+extra,bottom,sourceWidth-INVENTORY_X,bottom,INVENTORY_X,SCREEN_H-bottom,sourceWidth,SCREEN_H);
        if (extra>0) {
            g.blit(SKIN,edge-extra,0,extra,bottom,20f,0f,1,bottom,sourceWidth,SCREEN_H);
            g.blit(SKIN,SCREEN_W-edge,0,extra,bottom,213f,0f,1,bottom,sourceWidth,SCREEN_H);
            g.blit(SKIN,INVENTORY_X-extra,bottom,extra,SCREEN_H-bottom,10f,bottom,1,SCREEN_H-bottom,sourceWidth,SCREEN_H);
            g.blit(SKIN,SCREEN_W-INVENTORY_X,bottom,extra,SCREEN_H-bottom,223f,bottom,1,SCREEN_H-bottom,sourceWidth,SCREEN_H);
        }
        g.blit(SKIN,INVENTORY_X,bottom,36,bottom,162,211-bottom,sourceWidth,SCREEN_H);
        g.blit(SKIN,INVENTORY_X,211,36,210,162,19,sourceWidth,SCREEN_H);
        g.blit(SKIN,INVENTORY_X,230,36,230,162,6,sourceWidth,SCREEN_H);
    }

    private void paint(GuiGraphics g,float mx,float my,int extra) {
        drawSkin(g, extra);
        boolean ready=view.status.equals("ready"), mixing=view.status.equals("mix");
        boolean active=mixing||view.status.equals("charge");
        int color=mixing?MINT:ACCENT;
        centered(g,text("core"),6,INK);
        g.drawString(Minecraft.getInstance().font,Component.translatable("container.inventory"),INVENTORY_X,143,SOFT,false);
        centered(g,text(view.status,view.progress),28,
                ready||view.status.equals("done")?MINT:active?ACCENT:SOFT);
        if(active) {
            wire(g,1,view.progress,color);
            wire(g,-1,view.progress,color);
        }
        view.hoveredSide=net.minecraft.world.item.ItemStack.EMPTY;
        int n=view.sides.size();
        for(int i=0;i<n;++i) {
            var point=gui(i,n);
            int x=point.x()-extra,y=point.y();
            bevel(g,x-1,y-1,18,18,0xff464962,0xff11111c,0xff242534);
            g.fill(x+6,y-1,x+9,y,0xffa197dc);
            int strip=x<CENTER_X?x+17:x-3;
            for(int j=0;j<4;j++) g.fill(strip,y+4*j,strip+2,y+4*j+4,BAND[j]);
            if(active) g.fill(strip,y+16-(mixing?16:16*view.progress/100),strip+2,y+16,color);
            var stack=view.sides.get(i);
            g.renderItem(stack,x,y);
            if(mx>=x-1 && mx<x+17 && my>=y-1 && my<y+17) view.hoveredSide=stack;
        }
        if(view.showsPreview()) {
            g.renderItem(view.preview,CENTER_X-8,CENTER_Y-8);
            g.pose().pushPose();
            g.pose().translate(0,0,300);
            g.fill(CENTER_X-8,CENTER_Y-8,CENTER_X+8,CENTER_Y+8,mixing?0x20191926:0x48191926);
            g.pose().popPose();
        }
        boolean hover=ready && mx>=CRAFT_X && mx<CRAFT_X+80 && my>=116 && my<132;
        g.fill(CRAFT_X,116,CRAFT_X+80,132,0xff11111c);
        bevel(g,CRAFT_X+1,117,78,14,0xff666878,0xff181924,hover?0xff44495e:0xff484856);
        centered(g,text("craft"),120,ready?INK:0xff868a9e);
        if(active) {
            g.fill(CRAFT_X+2,129,CRAFT_X+78,130,0xff181924);
            g.fill(CRAFT_X+2,129,CRAFT_X+2+76*view.progress/100,130,color);
        }
    }
}
