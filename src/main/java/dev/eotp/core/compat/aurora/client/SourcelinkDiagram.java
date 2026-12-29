package dev.eotp.core.compat.aurora.client;

/** Scene commands use positions relative to the vertical centre of a single row. */
final class SourcelinkDiagram {
    interface Paint {
        void stage(int center, int ground, float unit);
        void block(int x, int y, int z, String id, int state);
        void cow(int x, int feet, int scale, boolean baby);
        void sample(int x, int y, int size);
        void effect(int index, int x, int y);
        void wisp(float x, float y, float diameter, int rgb);
        void box(int x, int y, int w, int h, int rgb);
    }

    private final Paint out;
    private final int t, half;

    SourcelinkDiagram(Paint out, int time, int height) {
        this.out = out;
        t = time;
        half = height/2;
    }

    void draw(SourcelinkPage page) {
        switch (page) {
            case AGRONOMIC -> {
                out.stage(33, 0, Math.min(15F, (half-2)/1.24F));
                for (int x = -1; x <= 1; x++) {
                    block(x, -1, 0, "minecraft:farmland");
                    out.block(x, 0, 0, "minecraft:wheat", Math.min(7, (t+64-7*x)%64/6));
                }
                if (t%64 > 35) star(36,-9,0xfef795);
                trail(page, 51);
            }
            case VITALIC -> {
                int feet = Math.min(7,half-9);
                out.stage(33, feet, Math.min(9,half-8));
                for (int x = -2; x <= 2; x++) block(x, -1, 0, "minecraft:grass_block");
                int size = Math.min(13,(half+feet-3)*2/3);
                out.cow(22,feet,size,false);
                out.cow(44,feet,size,t%80 < 52);
                int age = t%40;
                if (age < 30) heart(36,-5-age/4);
                trail(page,52);
            }
            case ALCHEMICAL -> {
                int base = Math.min(12,half-4);
                out.stage(32,base,Math.min(23F,(half + base - 4)/1.2F));
                out.block(0,0,0,"ars_nouveau:potion_jar",11-t%220/20);
                out.effect((t/60)%3, 9, -5);
                out.effect((t/60+1)%3, 53, -7);
                trail(page,46);
            }
            case MYCELIAL -> {
                int base = Math.min(6,half-10);
                out.stage(45,base,Math.min(14,half-5));
                block(-1,-1,0,"minecraft:mycelium");
                block(-1,0,0,"minecraft:red_mushroom");
                block(0,-1,0,"ars_nouveau:arcane_pedestal");
                block(1,-1,0,"minecraft:mycelium");
                block(1,0,0,"minecraft:brown_mushroom");
                feed(40,base-9,page);
            }
            case AURORIAN -> {
                int base = Math.min(9,half-8);
                aurora();
                out.stage(34,base,Math.min(8F,(base+half-1)/3.4F));
                for (int i=-2;i<=2;i++) block(i,-1,0,"theaurorian:aurorian_grass");
                block(-1,0,0,"theaurorian:silentwood_log");
                block(-1,1,0,"theaurorian:silentwood_log");
                for (int x=-2; x<=0; x++) block(x, x==-1 ? 2 : 1,0,"theaurorian:silentwood_leaves");
                star(47,-8,0xc3fffa);
                trail(page,46);
            }
            case RADIATION -> {
                out.stage(30, 0, Math.min(11.8F,(half-1)/1.47F));
                for (int x = -1; x <= 1; x++) block(x,-1,0,"minecraft:grass_block");
                block(0,0,0,"nuclearcraftneohaul:geiger_counter_block");
                for (int i=0; i<7; i++) {
                    double u = (t+8*i)%40/40.0;
                    if (u < .13 || u > .92) continue;
                    int x = 30 + (i%2==0 ? 1 : -1)*(int)(9 + i%3*2.5 + 1.5*Math.sin(4.7*u+i));
                    int y = 1-(int)(u*Math.min(half-1,13));
                    if (i%3==0 && u<.74) star(x,y,0x99c42f);
                    else out.box(x,y,1,1,i%3==2 ? 0xe5f86e : 0x6fa039);
                }
                trail(page, 52);
            }
            case CELEBRATION -> CelebrationScene.draw(out, t);
            case BUBBLE -> {
                for (int i=0; i<8; i++) {
                    double step = ((t+i*7)%52)/52.0;
                    int x = 38+(int)(28*step);
                    int y = (int)(7*Math.sin(i*8.1 + step*4.5) - 3*Math.sin(step*Math.PI));
                    int r = i%3+1;
                    int color = i%2==0 ? 0xe64690 : 0x8e49b5;
                    out.box(x-r+1,y-r,2*r-1,1,color);
                    out.box(x-r+1,y+r,2*r-1,1,color);
                    out.box(x-r,y-r+1,1,2*r-1,color);
                    out.box(x+r,y-r+1,1,2*r-1,color);
                    out.box(x-r+1,y-r+1,1,1,0xfff5fe);
                }
            }
            case DRAGON, VOLCANIC, AMBROSIUM, DISTILLATION, FERMENTATION -> { /* Native JEI drawables and slots. */ }
        }
    }

    private void block(int x,int y,int z,String id) { out.block(x,y,z,id,-1); }
    private void feed(int cycle,int y,SourcelinkPage page) {
        float p = Math.max(0,(t%cycle)/(float)cycle*2-1);
        out.sample(Math.round(45+23*p), Math.round(y-3*(float)Math.sin(Math.PI*p)),
                Math.round(14*(1-p*.78F)));
        if (p > .42F) star(66,2,page.tint);
    }
    private void star(int x,int y,int color) {
        out.box(x-2,y,5,1,color);
        out.box(x,y-2,1,5,color);
        out.box(x,y,1,1,0xffffff);
    }
    private void trail(SourcelinkPage page,int from) {
        for (int i=0;i<3;i++) {
            double age = (t+8*i)%24/24.0;
            int x = from + (int)((69-from)*age);
            int y = (int)(2-6*Math.sin(Math.PI*age)+2*Math.sin(.2*t+i*2));
            if (i==0) star(x,y,page.tint);
            else out.box(x,y,2,2,page.tint);
        }
    }
    private void heart(int x,int y) {
        out.box(x-3,y,3,2,0xf15375);
        out.box(x+1,y,3,2,0xf15375);
        out.box(x-2,y+2,5,1,0xda3857);
        out.box(x-1,y+3,3,1,0xb42551);
        out.box(x,y+4,1,1,0xb42551);
        out.box(x-2,y,1,1,0xffd4d6);
    }
    private void aurora() {
        for (int x=7; x<60; x++) {
            int y = (int)(-6+2.8*Math.sin(x*.16+t*.06)+1.4*Math.sin(x*.3-t*.03));
            int high = (int)(3+1.9*Math.sin(.4*x+.1*t));
            out.box(x,y-high,1,high,0x476eac);
            out.box(x,y,1,2,0x26bcbb);
            out.box(x,y+2,1,1,0x8affd8);
        }
    }
}
