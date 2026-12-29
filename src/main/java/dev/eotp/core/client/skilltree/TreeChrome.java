package dev.eotp.core.client.skilltree;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

final class TreeChrome {
    static final int BAR = 36, FACE = 0xff42434b, SLOT = 0xff2d2f3c, EDGE = 0xff1d2029,
            LIGHT = 0xff8e8e8e, WHITE = 0xfff2f2f2, TEXT = 0xffc6c8d6, SELECT = 0xffaaa5cd;

    static void box(GuiGraphics g, int x, int y, int w, int h, int color, boolean inset) {
        g.fill(x,y,x+w,y+h,color);
        g.fill(x,y,x+w,y+1,inset ? EDGE : LIGHT);
        g.fill(x,y+1,x+1,y+h,inset ? EDGE : LIGHT);
        g.fill(x+w-1,y+1,x+w,y+h,inset ? LIGHT : EDGE);
        g.fill(x+1,y+h-1,x+w,y+h,inset ? LIGHT : EDGE);
    }

    private static final ResourceLocation[] ICONS = {
        ResourceLocation.parse("aoa3:textures/gui/aoaskill/hunter.png"),
        ResourceLocation.parse("jitl:textures/gui/knowledge/knowledge_sprites.png"),
        ResourceLocation.parse("astralsorcery:textures/item/tome.png"),
        ResourceLocation.parse("thaumaturge:textures/item/thaumonomicon.png"),
        ResourceLocation.parse("apotheosis:textures/gui/book/haven_icon.png")
    };

    static void header(GuiGraphics g,int width,TreeTab tab) {
        var font=Minecraft.getInstance().font;
        box(g,0,0,width,BAR,FACE,false);
        g.drawString(font,TreeTab.text("title"),6,4,WHITE,false);
        TreeTab[] tabs=TreeTab.values();
        for (int i=0;i<tabs.length;i++) {
            int x=3+i*(width-6)/tabs.length, end=3+(i+1)*(width-6)/tabs.length;
            TreeTab t=tabs[i]; boolean active=t==tab;
            box(g,x,16,end-x-1,17,active?SLOT:FACE,active);
            if(active) g.fill(x+1,30,end-2,32,SELECT);
            int tw=font.width(t.title());
            if(t.available() && end-x>=tw+22) {
                int left=(x+end-tw-14)/2;
                if(t==TreeTab.KNOWLEDGE) g.blit(ICONS[i],left,18,12,12,32,10,32,32,256,256);
                else g.blit(ICONS[i],left,18,12,12,0,0,1,1,1,1);
                g.drawString(font,t.title(),left+15,20,WHITE,false);
            } else g.drawCenteredString(font,t.title(),(x+end)/2,20,t.available()?WHITE:LIGHT);
        }
    }

    static boolean headerClick(int w,double x,double y,int button,TreeTab current) {
        if (y>=BAR) return false;
        if(button==0 && y>=16 && y<33 && x>=3 && x<w-3) {
            TreeTab[] tabs=TreeTab.values();
            for(int i=0;i<tabs.length;i++) if(x<3+(i+1)*(w-6)/tabs.length) {
                if(tabs[i]!=current && tabs[i].available()) SkillTreeClient.open(tabs[i]);
                break;
            }
        }
        return true;
    }
}
