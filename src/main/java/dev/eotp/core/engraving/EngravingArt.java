package dev.eotp.core.engraving;

import java.util.BitSet;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.FastColor;

/** Integer-pixel layout shared by manual engraving, freehand masks and JEI. */
final class EngravingArt {
    static final int CERTUS = 0xff9cd3ff;
    static final int INK = 0xff393a50;
    static final int RIM = 0xff878fa5;
    private EngravingArt() {}

    static void shell(GuiGraphics g, int w, int h) {
        g.fill(0, 0, w, h, 0xff413f54);
        g.fill(1, 1, w-1, h-1, RIM);
        g.fill(1, 1, w-1, h-3, 0xfff2f2f2);
        g.fill(2, 2, w-2, h-4, 0xffcbccd4);
    }
    static void close(GuiGraphics g, int x, int y, boolean hovered) {
        g.fill(x, y, x+13, y+13, -1);
        g.fill(x, y, x+12, y+12, RIM);
        g.fill(x+1, y+1, x+12, y+12, hovered ? 0xffe6b1ad : 0xffadb0c4);
        for (int i = 0; i < 6; i++) {
            g.fill(x+3+i, y+3+i, x+5+i, y+5+i, INK);
            g.fill(x+8-i, y+3+i, x+10-i, y+5+i, INK);
        }
    }

    static void pattern(GuiGraphics g, int x, int y, int pitch, Iterable<Integer> edges, int color) {
        int side = pitch * 4 + 15;
        g.fill(x, y, x+side, y+side, 0xffeff1ff);
        g.fill(x, y, x+side-1, y+side-1, RIM);
        g.fill(x+1, y+1, x+side-1, y+side-1, 0xff1e2334);
        grid(g, x+7, y+7, pitch, edges, 0xff000000 | color, -1, -1, false);
    }

    static void drawing(GuiGraphics g, boolean blank, int pitch, Iterable<Integer> edges, int color, int point, int hover) {
        int x = 7, y = blank ? 22 : 23, side = blank ? 125 : 103;
        int shade = FastColor.ARGB32.lerp(.18F, 0xff141727, color);
        int panel = blank ? 0xff28344a : FastColor.ARGB32.lerp(.68F, shade, 0xff171622);
        g.fill(x, y, x+side, y+side, -1);
        g.fill(x, y, x+side-1, y+side-1, RIM);
        g.fill(x+1, y+1, x+side-1, y+side-1, 0xff111526);
        g.fill(x+3, y+3, x+side-3, y+side-3, panel);
        int d = blank ? 14 : 13;
        for (int i=0; i<5; i++) {
            int a=x+d+i*pitch, b=y+d+i*pitch;
            for (int f : new int[]{3,side-5}) {
                g.fill(a-2,y+f,a+2,y+f+2,0xff111526);
                g.fill(a-1,y+f,a+2,y+f+1,color);
                g.fill(x+f,b-2,x+f+2,b+2,0xff111526);
                g.fill(x+f,b-1,x+f+1,b+2,color);
            }
        }
        grid(g, x+d, y+d, pitch, edges, color, point, hover, true);
    }

    private static void grid(GuiGraphics g, int x, int y, int pitch, Iterable<Integer> edges,
                             int color, int point, int hover, boolean large) {
        var used = new BitSet(25);
        int dark = FastColor.ARGB32.lerp(.32F, 0xff0e0e21, color);
        int light = FastColor.ARGB32.lerp(.68F, color, -1);
        for (int id : edges) {
            int a=id/25, b=id%25;
            used.set(a); used.set(b);
            int x1=x+(a%5)*pitch, y1=y+(a/5)*pitch;
            int dx=Integer.signum(b%5-a%5), dy=Integer.signum(b/5-a/5);
            int r=large ? 2 : 1;
            if (dx==0 || dy==0) {
                int x2=x1+pitch*dx, y2=y1+pitch*dy;
                g.fill(x1-r, y1-r, x2+r+1, y2+r+1, dark);
                g.fill(x1-(r-1), y1-(r-1), x2+r, y2+r, color);
                if (large) g.fill(x1, y1, x2+1, y2+1, light);
            } else {
                for (int j=0; j<pitch; j++) {
                    int u=x1+dx*j, v=y1+j;
                    g.fill(u-r-1, v, u+r+2, v+1, dark);
                    g.fill(u-r+1, v, u+r, v+1, color);
                    if (large) g.fill(u, v, u+1, v+1, light);
                }
            }
        }
        for (int i=0; i<25; i++) {
            int a=x+(i%5)*pitch, b=y+(i/5)*pitch;
            boolean lit=used.get(i) || point==i;
            if (!large) {
                g.fill(a-1,b-1,a+2,b+2,lit?color:0xff535a73);
                g.fill(a,b,a+1,b+1,lit?-1:0xff737b94);
                continue;
            }
            socket(g,a,b,5,0xff111424);
            socket(g,a,b,4,lit?color:0xff79839a);
            g.fill(a-2,b-4,a+3,b-3,lit?light:0xffd9ddea);
            g.fill(a-2,b+3,a+3,b+4,lit?dark:0xff4f556c);
            socket(g,a,b,3,lit?light:0xffb9c0d4);
            socket(g,a,b,2,lit?-1:0xff242939);
            if (i==point || i==hover) g.renderOutline(a-6,b-6,13,13,i==point?light:-1);
        }
    }
    private static void socket(GuiGraphics g, int x, int y, int r, int color) {
        int b=r>3 ? 2 : 1;
        g.fill(x-r+b,y-r,x+r-b+1,y+r+1,color);
        g.fill(x-r,y-r+b,x+r+1,y+r-b+1,color);
    }
}
