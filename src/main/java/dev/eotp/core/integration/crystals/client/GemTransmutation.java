package dev.eotp.core.integration.crystals.client;

/** Deterministic geometry in blocks, relative to the central gem. Also used by the offline turntable. */
public final class GemTransmutation {
    private static final double TAU = Math.PI * 2;
    private static final int GOLD = 0xffd683, LIGHT = 0xfff7d5, LILAC = 0xe2a8ff;
    private static final int[] FACETS = {0xedcbff, 0x925aee, 0x7440ba, 0xbd8dff, 0xffeeff, 0xe1adff};
    private GemTransmutation() {}

    @FunctionalInterface public interface Mesh {
        void vertex(double x, double y, double z, int argb);
    }
    private static double ramp(double a, double b, double x) {
        double k = Math.clamp((x - a)/(b - a), 0, 1);
        return k*k*(3-2*k);
    }
    private static int tint(int rgb, double opacity) {
        return ((int)(255*Math.clamp(opacity, 0, 1)) << 24) | rgb;
    }
    private static void polar(Mesh out, double angle, double radius, double y, int color) {
        out.vertex(Math.cos(angle)*radius, y, Math.sin(angle)*radius, color);
    }
    private static void band(Mesh out, double start, double end, double r, double y, double width, int color) {
        polar(out,start,r-width,y,color); polar(out,end,r-width,y,color);
        polar(out,end,r+width,y,color); polar(out,start,r+width,y,color);
    }
    private static void gem(Mesh out, double angle, double r, double y, double size, double alpha) {
        double x = Math.cos(angle)*r, z = Math.sin(angle)*r;
        double a = angle*2;
        for (int i=0;i<6;i++,a+=TAU/6) {
            int color = tint(FACETS[i],.96*alpha);
            out.vertex(x,y+size*1.66,z,tint(0xfffaff,alpha));
            out.vertex(x+size*Math.cos(a), y, z+size*Math.sin(a), color);
            out.vertex(x,y-size*1.36,z,tint(0x723fc7,alpha));
            out.vertex(x+size*Math.cos(a+TAU/6),y,z+size*Math.sin(a+TAU/6),color);
        }
    }
    /** A sweep of gold, four small reagent crystals, then a brief inward pulse. No terrain edits. */
    public static void draw(Mesh out, double tick, double duration) {
        double t = Math.clamp(tick / Math.max(duration, 1), 0, 1);
        double show = ramp(0,.06,t)*(1-ramp(.955,1,t));
        if(show < .001) return;
        double gather = ramp(.81,.965,t);
        double y = .295*Math.sin(t*TAU*2 - Math.PI/2) * (1-gather);
        double radius = 1.08 + .07*Math.sin(t*TAU*3) - .39*gather;
        double turn = TAU*(t*1.45 + .16*gather);
        for(int i=0;i<48;i++) {
            double a = turn + TAU*i/48, b = a + TAU/48;
            if(i%12 != 0) {
                band(out,a,b,radius,y,.032,tint(GOLD,.19*show));
                band(out,a,b,radius,y+.002,.010,tint(LIGHT,.98*show));
            }
            if(i%4==1) band(out,a,a+.032,radius-.032,y,.058,tint(GOLD,.88*show));
            if(i%8 < 6) band(out,a-2*turn,b-2*turn,radius-.132,y-.036,.009,tint(LILAC,.92*show));
        }
        for(int i=0;i<4;i++){
            double a = turn + TAU*i/4 + TAU/96;
            gem(out,a,radius,y+.08*Math.sin(t*TAU*4+i*Math.PI),.102*show,show);
            // Thin alchemical rhombus just outside the turning ring.
            double m=radius+.128;
            polar(out,a,m+.082,y,tint(LIGHT,show)); polar(out,a+.042,m,y,tint(GOLD,show));
            polar(out,a,m-.082,y,tint(GOLD,show)); polar(out,a-.042,m,y,tint(LIGHT,show));
        }
        // A narrow illuminated band climbs the four faces of the actual source gem.
        double scan = t < .82 ? -.48 + .96*(.5-.5*Math.cos(TAU*2*t/.82)) : -.48 + .96*gather;
        double pulse = Math.exp(-Math.pow((t-.93)/.038,2)) * show;
        for(int i=0;i<4;i++){
            int ax=(i==0?1:i==2?-1:0), az=(i==1?1:i==3?-1:0);
            double x=ax*.503, z=az*.503;
            for(int n=0;n<3;n++){
                double w=n==0?.073:n==1?.013:.505, h=n==2?0:scan;
                int shade=n==0?tint(LILAC,.25*show):n==1?tint(0xffedff,.78*show):tint(0xffddff,.54*pulse);
                if((shade>>>24)==0) continue;
                double low=Math.max(-.501,h-w),high=Math.min(.501,h+w);
                out.vertex(x-z,low,z+x,shade); out.vertex(x+z,low,z-x,shade);
                out.vertex(x+z,high,z-x,shade); out.vertex(x-z,high,z+x,shade);
            }
        }
    }
}
