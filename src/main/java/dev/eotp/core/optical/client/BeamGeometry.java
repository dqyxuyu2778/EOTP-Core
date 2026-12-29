package dev.eotp.core.optical.client;

/** Axis-local quads. A band is an actual ribbon with a narrow perpendicular edge, not a billboard. */
public final class BeamGeometry {
    private BeamGeometry() {}
    private static final double TAU = Math.PI*2;
    private static final int[][] RUNES = {
        {4,10,17,10,4,4,6}, {17,10,4,14,4,10,17}, {4,14,21,4,4,14,4}, {4,4,6,21,14,4,4}
    };
    @FunctionalInterface public interface Sink { void vertex(float x, float y, float z, int argb); }

    public static void draw(Sink sink, float length, float time, boolean withCore, int color, int a, int b, int c, int glyph) {
        if (!(length > .001f) || length > 129) return;
        if(withCore) {
            tube(sink,length,.052f,(color & 0xffffff) | 0x3c000000);
            tube(sink,length,.022f,(color & 0xffffff) | 0xed000000);
            tube(sink,length,.008f,0xe6f5ffff);
        }
        if(a < 0) return;
        int count = b<0 ? 1 : 3;
        int steps = (int)Math.ceil(length*3.6f);
        for(int i=0; i<count; i++) {
            int tint = i==0 ? a : (i==1 ? b : c);
            double phase = i*TAU/3-time*.075;
            float radius = count==1 ? .085f : .114f;
            float w = count==1 ? .010f : .019f;
            float x=(float)Math.cos(phase),z=(float)Math.sin(phase),y=0;
            for(int j=1;j<=steps;j++) {
                float next=length*j/steps;
                double theta=phase+next*1.36;
                float u=(float)Math.cos(theta),v=(float)Math.sin(theta);
                int alpha = 207 + (int)(38*Math.cos(next*2.2-time*.225));
                ribbon(sink,x,y,z,u,next,v,radius,w*2.2f,tint|0x40000000,false);
                ribbon(sink,x,y,z,u,next,v,radius,w,tint|(alpha<<24),false);
                ribbon(sink,x,y,z,u,next,v,radius,w*.72f,tint|0xd5000000,true);
                x=u; z=v; y=next;
            }
        }
        if(glyph>=0) runes(sink,length,time,glyph);
    }

    /** Counterposed lime and cyan filaments. Keep the inner three hymn ribbons and any arcana runes. */
    public static void alloy(Sink s,float length,float t,int green,int blue,boolean hymn) {
        if (!(length>.001F) || length>128 || green<0 || blue<0) return;
        int steps=(int)Math.ceil(length*6);
        float max=hymn ? .18F : .132F;
        double clock=(t%64)/64D;
        for (int n=0; n<2; n++) {
            int color=n==0?green:blue;
            double phase=(n*.5-clock*2)*TAU;
            float x=0,z=0,y=0;
            for (int j=1; j<=steps; j++) {
                float end=length*j/steps;
                double a=phase+end*(TAU/4);
                float r=max*Math.min(1,end/.38F);
                float u=(float)Math.cos(a),v=(float)Math.sin(a);
                int alpha=180+(int)(69*Math.sin(end*1.7-clock*4*TAU+n*Math.PI));
                ribbon(s,x,y,z,u*r/max,end,v*r/max,max,.031F,0x36000000|color,false);
                ribbon(s,x,y,z,u*r/max,end,v*r/max,max,.012F,(alpha<<24)|color,false);
                ribbon(s,x,y,z,u*r/max,end,v*r/max,max,.008F,0xe0000000|color,true);
                x=u*r/max; z=v*r/max; y=end;
            }
            int marks=Math.max(1,(int)(length*1.2F));
            for (int i=0; i<marks; i++) {
                float h=(float)(((i+.5*n+clock*marks)%marks)/marks*length);
                if (h<.12F || h>length-.08F) continue;
                double a=phase+h*TAU/4;
                float u=(float)Math.cos(a),v=(float)Math.sin(a),r=max*Math.min(1,h/.38F);
                pixel(s,r*u,h,r*v,u,v,.016F,n==0 ? 0xffdbff79:0xff67eefc);
                pixel(s,r*u,h-.031F,r*v,u,v,.011F,color|0xaf000000);
            }
        }
    }
    /** A pair of short, blue-silver glints travel on opposite sides of the optical axis. */
    public static void aluminum(Sink sink, float length, float time) {
        if (!(length > .001f) || length > 129 || !Float.isFinite(time)) return;
        double travel = (time % 720000f) * .092;
        int cycle = (int)Math.floor(travel / 1.6);
        float shift = (float)(travel - cycle * 1.6);
        for (int i = -1; i * 1.6f + shift < length; ++i) {
            float start = i * 1.6f + shift;
            float low = Math.max(0, start), high = Math.min(length, start + .38f);
            if (high <= low) continue;
            double phase = (i - cycle) * 2.40 + time * .052;
            float x = (float)Math.cos(phase), z = (float)Math.sin(phase);
            for (int side = -1; side <= 1; side += 2) {
                float u = side * x, v = side * z;
                ribbon(sink,u,low,v,u,high,v,.114f,.021f,0x98558ee3,false);
                ribbon(sink,u,low,v,u,high,v,.114f,.008f,0xe4ceffff,true);
                float glint = Math.min(.028f,(high-low) * .45f);
                pixel(sink,u*.114f,high-glint,v*.114f,u,v,glint,0xfaefffff);
            }
        }
    }

    private static void tube(Sink s,float length,float r,int rgba) {
        float x=r,z=0;
        for(int j=1;j<=8;j++) {
            float u=r*(float)Math.cos(TAU*j/8),v=r*(float)Math.sin(TAU*j/8);
            s.vertex(x,0,z,rgba); s.vertex(u,0,v,rgba);
            s.vertex(u,length,v,rgba); s.vertex(x,length,z,rgba);
            x=u; z=v;
        }
    }
    private static void ribbon(Sink s,float x,float y,float z,float u,float next,float v,
                               float r,float w,int rgba,boolean edge) {
        float dx=(edge?x:-z)*w, dz=(edge?z:x)*w;
        float du=(edge?u:-v)*w, dv=(edge?v:u)*w;
        s.vertex(x*r-dx,y,z*r-dz,rgba); s.vertex(u*r-du,next,v*r-dv,rgba);
        s.vertex(u*r+du,next,v*r+dv,rgba); s.vertex(x*r+dx,y,z*r+dz,rgba);
    }
    private static void runes(Sink s,float length,float time,int ink) {
        int first = (int)Math.floor(time*.024/1.35);
        for(int j=-first; ; j++) {
            float y=(float)(j*1.35+time*.024);
            if(y>length) break;
            if(y<.13f || y>length-.13f) continue;
            double theta = j*2.40 - time*.029;
            float x=(float)Math.cos(theta),z=(float)Math.sin(theta);
            float radius=.228f+(float)Math.sin(time*.08+j)*.025f;
            int[] shape=RUNES[j & 3];
            for(int row=0; row<7; row++) {
                for(int col=0;col<5;col++) {
                    if((shape[row] & 1<<col)==0) continue;
                    float side=(col-2)*.032f, at=y+(.096f-row*.032f);
                    float px=x*radius-z*side,pz=z*radius+x*side;
                    int rgba=row==2 ? 0xfff8eaff : (0xf0000000|ink);
                    pixel(s,px,at,pz,x,z,.0162f,rgba);
                }
            }
            pixel(s,-x*radius,y+.042f,-z*radius,-z,x,.016f,0xffe9c4ff);
            pixel(s,-x*radius,y-.083f,-z*radius,x,z,.011f,ink|0xbc000000);
        }
    }
    private static void pixel(Sink s, float x, float y, float z, float u, float v, float d, int color) {
        s.vertex(x-v*d,y-d,z+u*d,color); s.vertex(x+v*d,y-d,z-u*d,color);
        s.vertex(x+v*d,y+d,z-u*d,color); s.vertex(x-v*d,y+d,z+u*d,color);
    }
}
