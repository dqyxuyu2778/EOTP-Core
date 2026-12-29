package dev.eotp.core.compat.aurora.client;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SourcelinkDiagramTest {
    @Test void exactlyThreeRowsAtAllPackScales() {
        for (var centered : new boolean[] { false, true }) {
            for (int h=175;h<=1600;h++) {
                int row = SourcelinkPage.rowHeight(h,centered,272);
                int actual = Math.min(272,Math.max(175,h-(centered?76:58)))-40;
                assertEquals(3,(actual+4)/(row+12));
                assertTrue(row>=SourcelinkPage.LINK_SIZE);
            }
        }
        assertEquals(36,SourcelinkPage.rowHeight(240,false,272));
        assertEquals(66,SourcelinkPage.rowHeight(360,false,272));
    }

    @Test void thirteenSeparateKeysWithSevenPonderScenesAndFourItemRows() {
        var pages = SourcelinkPage.values();
        assertEquals(13,Arrays.stream(pages).map(SourcelinkPage::key).distinct().count());
        assertEquals(7,Arrays.stream(pages).filter(SourcelinkPage::ponder).count());
        assertEquals(java.util.List.of(SourcelinkPage.VOLCANIC, SourcelinkPage.AMBROSIUM, SourcelinkPage.DISTILLATION, SourcelinkPage.FERMENTATION),
                Arrays.stream(pages).filter(SourcelinkPage::carousel).toList());
        assertFalse(SourcelinkPage.DRAGON.ponder());
        assertFalse(SourcelinkPage.BUBBLE.ponder());
        assertEquals(50,SourcelinkPage.DRAGON.amount);
        assertTrue(SourcelinkPage.RADIATION.ponder());
        assertTrue(SourcelinkPage.RADIATION.ids.isEmpty());
        assertEquals(50, SourcelinkPage.RADIATION.amount);
        var celebration = SourcelinkPage.CELEBRATION;
        assertEquals("eotp_core:celebration_sourcelink", celebration.id);
        assertEquals(java.util.List.of("botania:lens_firework"), celebration.ids);
        assertEquals(50, celebration.amount);
        assertTrue(celebration.ponder());
        assertFalse(celebration.carousel());
        assertEquals(SourcelinkPage.Role.FIREWORK, celebration.role);
        assertEquals(20,SourcelinkPage.BUBBLE.amount);
        assertEquals(SourcelinkPage.DISTILLATION.amount,SourcelinkPage.FERMENTATION.amount);
        assertEquals(java.util.List.of("kaleidoscope_tavern:barrel"),SourcelinkPage.FERMENTATION.ids);
    }

    @Test void scenesAndParticlesStayInTheirOwnRow() {
        for (int h : new int[]{34,35,36,42,66}) {
            for (SourcelinkPage page : SourcelinkPage.values()) {
                for (int tick=0;tick<440;tick++) {
                    var probe = new Probe(h, page == SourcelinkPage.CELEBRATION);
                    new SourcelinkDiagram(probe,tick,h).draw(page);
                    assertEquals(page.ponder(),probe.blocks>0);
                    if (page == SourcelinkPage.DRAGON || page.carousel()) assertEquals(0,probe.pixels);
                    if (page == SourcelinkPage.BUBBLE) assertTrue(probe.pixels>0);
                    if (page == SourcelinkPage.CELEBRATION) {
                        assertEquals(2,probe.blocks);
                        assertTrue(probe.spreader && probe.link);
                        assertEquals(tick % CelebrationScene.PERIOD < 38, probe.wisps+probe.pixels>0);
                    }
                }
            }
        }
    }

    @Test void theSpreaderTooltipClearsTheLensSlotEvenAtMinimumHeight() {
        int radius = CelebrationScene.SPREADER_SIZE / 2;
        int x = Math.round(CelebrationScene.x(-CelebrationScene.DISTANCE));
        int y = Math.round(CelebrationScene.y(-CelebrationScene.DISTANCE));
        int h = SourcelinkPage.rowHeight(175, false, 272);
        assertTrue(x - radius > SourcelinkPage.INPUT_X + 16);
        assertTrue(x + radius < SourcelinkPage.LINK_X - SourcelinkPage.LINK_SIZE / 2);
        assertTrue(h/2 + y - radius >= 0);
        assertTrue(h/2 + y + radius <= h);
    }

    @Test void burstStartsAtLensAndEndsInsideTheChannelBeforeTheFirework() {
        float last = 0;
        for (int t = 0; t < CelebrationScene.PERIOD; t++) {
            var probe = new Probe(34,true);
            new SourcelinkDiagram(probe,t,34).draw(SourcelinkPage.CELEBRATION);
            if (t <= 20) {
                assertEquals(0,probe.pixels);
                assertTrue(probe.wisps > 0);
                if (t <= 6) assertEquals(43.56F,probe.lastX,.1F);
                else assertTrue(probe.lastX > last);
                assertTrue(probe.lastX < CelebrationScene.x(CelebrationScene.IMPACT));
                last = probe.lastX;
            } else if (t == 21) {
                assertTrue(probe.lastX > last);
                assertEquals(80.59F,probe.lastX,.1F);
                assertEquals(1.8F,probe.lastY,.1F);
                assertEquals(2,probe.wisps);
            } else if (t == 27) {
                assertEquals(26,probe.wisps);
            } else if (t >= 38) {
                assertEquals(0,probe.pixels+probe.wisps);
            }
        }
    }

    private static final class Probe implements SourcelinkDiagram.Paint {
        int blocks,pixels;
        final int height;
        final boolean celebration;
        boolean spreader, link;
        int wisps;
        float lastX, lastY;
        Probe(int h, boolean celebration) { height=h; this.celebration = celebration; }
        public void stage(int x,int y,float u) { assertTrue(u>0); }
        public void block(int x,int y,int z,String id,int state) {
            blocks++;
            if (celebration) {
                assertEquals(0, y);
                assertEquals(0, z);
                if (x == -3 && id.equals("botania:mana_spreader")) spreader=true;
                if (x == 0 && id.equals("eotp_core:celebration_sourcelink")) link=true;
            }
            if (id.endsWith(":wheat")) assertTrue(state>=0 && state<=7);
            if (id.endsWith(":potion_jar")) assertTrue(state>=0 && state<=11);
        }
        public void wisp(float x, float y, float diameter, int rgb) {
            assertTrue(celebration && spreader && link && diameter>0);
            assertTrue(x-diameter/2>=22 && x+diameter/2<=99);
            assertTrue(y-diameter/2>=-height/2 && y+diameter/2<=height/2);
            lastX=x;
            lastY=y;
            wisps++;
        }
        public void box(int x,int y,int w,int h,int rgb) {
            pixels++;
            assertTrue(x >= (celebration ? 22 : 0) && x+w <= (celebration ? 99 : SourcelinkPage.LINK_X));
            assertTrue(y+height/2>=0 && y+height/2+h<=height);
        }
        public void sample(int x,int y,int size) { assertTrue(size>0 && y-size/2>=-height/2); }
        public void effect(int index,int x,int y) { assertTrue(index>=0 && index<3); }
        public void cow(int x,int y,int size,boolean baby) { assertTrue(size>0); }
    }
}
