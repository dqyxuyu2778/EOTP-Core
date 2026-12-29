package dev.eotp.core.optical.client;

import dev.eotp.core.optical.LensStar;
import static java.lang.Math.*;

/** Local +Y is the actual direction of propagation. All motifs use the beam's existing
 * depth-tested batch. No entities, particle packets, persistent trails or camera-facing textures. */
public final class StellarBeams {
    private static final double TAU = 2 * PI;
    private StellarBeams() {}

    public static void draw(BeamGeometry.Sink sink, float length, float tick, int mask) {
        mask &= LensStar.MASK;
        if (mask == 0 || !(length > .001f) || length > 128 || !Float.isFinite(tick)) return;
        var pen = new Pen(sink, length);
        int layers = Integer.bitCount(mask);
        // Bound total geometry on long beams with several superimposed constellations.
        int limit = max(3, 36 / layers);
        while (mask != 0) {
            int i = Integer.numberOfTrailingZeros(mask);
            mask &= mask - 1;
            var star = LensStar.ALL.get(i);
            double clock = (tick % 120.0) / 120.0;
            double offset = layers == 1 ? 0 : (i * .381966);
            pen.color = star.lens().color();
            pen.alpha = layers <= 2 ? 1 : max(.56, 1.6 / sqrt(layers));
            int repeats = min(limit, max(1, (int)ceil(length * density(star))));
            if (star == LensStar.OCTANS || star == LensStar.PELOTRIO)
                current(pen, star == LensStar.PELOTRIO, clock + offset, layers);
            for (int n=0; n<repeats; n++) {
                double h = repeats == 1 ? .50 + .26 * sin(TAU * (clock * speed(star) + offset))
                        : (n + fract(clock * speed(star) + offset)) / repeats;
                double phase = TAU * (clock + offset + h * max(1,repeats/3));
                double y = length * h;
                double size = min(1, min(y,length-y) * 5);
                if (size < .01) continue;
                pen.opacity = min(1,size * 2);
                switch(star) {
                    case AEVITAS -> leaves(pen, y, phase, size);
                    case ARMARA -> shield(pen, y, phase, size);
                    case DISCIDIA -> thrust(pen, y, phase, size);
                    case EVORSIO -> rupture(pen, y, phase, size);
                    case VICIO -> streaks(pen, y, phase, size);
                    case LUCERNA -> shine(pen, y, phase, size);
                    case MINERALIS -> facets(pen, y, phase, size);
                    case HOROLOGIUM -> dial(pen, y, phase, size);
                    case OCTANS -> tide(pen, y, phase, size);
                    case BOOTES -> train(pen, y, phase, size);
                    case FORNAX -> furnace(pen, y, phase, size);
                    case PELOTRIO -> cloud(pen, y, phase, size);
                }
            }
        }
    }
    private static double density(LensStar s) {
        return switch (s) {
            case HOROLOGIUM -> .43;
            case ARMARA -> .59;
            case VICIO, MINERALIS, LUCERNA, EVORSIO -> 1.18;
            case BOOTES, DISCIDIA -> .82;
            default -> 1.05;
        };
    }
    private static int speed(LensStar s) {
        return switch (s) {
            case HOROLOGIUM, ARMARA -> 1;
            case DISCIDIA -> 5;
            case VICIO -> 10;
            case FORNAX, EVORSIO, BOOTES -> 4;
            case LUCERNA -> 2;
            default -> 3;
        };
    }
    private static double fract(double n) { return n-floor(n); }
    private static int mix(int a,int b,double t) {
        int u = (int)(min(1, max(0,t))*256);
        return ((((a&0xff00ff)*(256-u) + (b&0xff00ff)*u) >>> 8) & 0xff00ff)
                | ((((a&0xff00)*(256-u) + (b&0xff00)*u) >>> 8) & 0xff00);
    }

    private static final class Pen {
        final BeamGeometry.Sink sink;
        final double len;
        int color;
        double opacity=1, alpha=1;
        Pen(BeamGeometry.Sink s, double len) { this.sink=s; this.len=len; }
        int rgba(int rgb, int a) {return (int)(a*opacity*alpha) << 24 | rgb & 0xffffff;}
        void v(double x,double y,double z,int rgba) {
            sink.vertex((float)x,(float)min(len,max(0,y)),(float)z,rgba);
        }
        // Widths are independently set at either end. Two crossed faces keep streaks
        // and points visible when the camera rotates around the propagation axis.
        void plume(double x, double y, double z, double u, double h, double w,
                   double r, double end, double angle, int c0, int c1) {
            double dx=cos(angle), dz=sin(angle);
            for (int face=0; face<2; face++) {
                v(x-r*dx,y,z-r*dz,c0); v(x+r*dx,y,z+r*dz,c0);
                v(u+end*dx,h,w+end*dz,c1); v(u-end*dx,h,w-end*dz,c1);
                double tmp=dx; dx=-dz;dz=tmp;
            }
        }
        void gem(double x, double y, double z, double width, double height, double spin, int ink) {
            int mid=rgba(ink,240), white=rgba(mix(ink,0xffffff,.9),255);
            plume(x,y-height,z,x,y,z,.0001,width,spin,rgba(color,90),mid);
            plume(x,y,z,x,y+height,z,width,.0001,spin,white,rgba(ink,205));
        }
        // Edge of a ring in a plane normal to the beam, with an axial thickness.
        void arc(double y, double a, double b, double r, double w, int rgb, int opacity) {
            double x=cos(a), z=sin(a), u=cos(b), v=sin(b);
            int c=rgba(rgb,opacity);
            v(r*x,y-w,r*z,c); v(r*x,y+w,r*z,c); v(r*u,y+w,r*v,c); v(r*u,y-w,r*v,c);
            v((r-w)*x,y,(r-w)*z,c); v((r+w)*x,y,(r+w)*z,c);
            v((r+w)*u,y,(r+w)*v,c); v((r-w)*u,y,(r-w)*v,c);
        }
        void spoke(double y,double a,double start,double end,double w,int ink) {
            double x=cos(a),z=sin(a);
            int c=rgba(ink,242);
            v(start*x,y-w,start*z,c);v(start*x,y+w,start*z,c);
            v(end*x,y+w,end*z,c);v(end*x,y-w,end*z,c);
            v(start*x+w*z,y,start*z-w*x,c);v(start*x-w*z,y,start*z+w*x,c);
            v(end*x-w*z,y,end*z+w*x,c);v(end*x+w*z,y,end*z-w*x,c);
        }
    }

    private static void leaves(Pen p,double y,double a,double s) {
        for(int n=0;n<2;n++){
            double b=a+n*PI, u=cos(b), v=sin(b), r=s*(.135+.025*sin(2*a));
            p.plume(.037*u,y-.16*s,.037*v,u*r,y,v*r,.004,.046*s,b+.95,p.rgba(0x1BE27E,52),p.rgba(p.color,220));
            p.plume(u*r,y,v*r,u*(r+.03),y+.095*s,v*(r+.03),.046*s,0,b+.95,p.rgba(p.color,230),p.rgba(0xE4FFC2,250));
            p.gem(.215*s*u,y+.16*s,.215*s*v,.015*s,.027*s,b,0xCBFFAA);
        }
    }
    private static void shield(Pen p,double y,double a,double s) {
        double r=s*(.225+.016*sin(a*3));
        for(int k=0;k<6;k++) {
            double t=a+TAU*k/6;
            p.arc(y,t,t+TAU/6,r,.012*s,k%3==0?0xD4FAFF:p.color,248);
            p.arc(y-.055*s,t,t+TAU/6,r*.86,.025*s,p.color,70);
            p.arc(y+.039*s,t+.03,t+TAU/6-.03,r*.94,.005*s,0xC8EFFF,190);
            if(k%2==0) p.gem(r*cos(t),y,r*sin(t),.018*s,.035*s,t,0xE2FCFF);
        }
    }
    private static void thrust(Pen p,double y,double a,double s) {
        for(int i=0;i<5;i++){
            double b=a+.4*i+TAU*i/5, u=cos(b), v=sin(b);
            p.plume(.20*u*s,y-.18*s,.20*v*s,.024*u,y+.18*s,.024*v,.036*s,.004,b,p.rgba(p.color,44),p.rgba(0xFFCCD6,245));
            p.plume(.177*u*s,y-.125*s,.177*v*s,.05*u,y+.14*s,.05*v,.012*s,.006,b,p.rgba(0xFF1837,236),p.rgba(p.color,244));
        }
        p.gem(0,y+.115*s,0,.073*s,.165*s,a,0xFFE3C0);
    }
    private static void rupture(Pen p,double y,double a,double s) {
        for(int i=0;i<5;i++){
            double b=a+.83+TAU*i*.382, t=.5+.5*sin(b*2+i), r=(.077+.154*t)*s;
            double x=r*cos(b),z=r*sin(b),h=y+(.18-.33*t)*s;
            p.plume(x*.58,h+.07*s,z*.58,x,h,z,.006,.034*s,b,p.rgba(p.color,82),p.rgba(p.color,244));
            p.plume(x,h,z,x*1.15,h-(.04+.034*cos(b))*s,z*1.15,.034*s,.001,b,p.rgba(0xFFE5AB,240),p.rgba(0xF47631,201));
        }
    }
    private static void streaks(Pen p,double y,double a,double s) {
        for(int i=0;i<4;i++){
            double b=a+TAU*i/4, r=(.102+.043*cos(3*b))*s;
            double x=cos(b)*r,z=sin(b)*r, h=y+sin(b*2)*.235*s;
            p.plume(x,h-(.40+.16*sin(b))*s,z,x,h,z,.001,.016*s,b,p.rgba(p.color,0),p.rgba(p.color,232));
            p.plume(x,h-.13*s,z,x,h+.021*s,z,.004*s,.007*s,b,p.rgba(p.color,201),p.rgba(0xE9FFFF,252));
        }
    }
    private static void shine(Pen p,double y,double a,double s) {
        double b=a*2.0, size=s*(.72+.28*sin(3*a));
        double x=cos(b)*.135*s,z=sin(b)*.135*s;
        p.gem(x,y,z,.027*size,.205*size,a,p.color);
        p.gem(x,y,z,.122*size,.026*size,a,0xFFF3B0);
        p.gem(x,y,z,.043*size,.056*size,a,0xFFFFED);
        p.gem(-x,y+.235*s,-z,.027*s,.046*s,b,0xFFF9DF);
    }
    private static void facets(Pen p,double y,double a,double s) {
        double x=cos(a)*.153*s,z=sin(a)*.153*s;
        for(int k=0;k<4;k++){
            double b=3*a+TAU*k/4,c=b+TAU/4,r=.065*s;
            double u=x+r*cos(b),v=z+r*sin(b),m=x+r*cos(c),n=z+r*sin(c);
            int face=p.rgba(k%2==0?p.color:0xFFF5AC,243);
            p.v(x,y+.135*s,z,p.rgba(0xFFFDCE,250));p.v(u,y,v,face);
            p.v(x,y-.115*s,z,p.rgba(0xC6711E,223));p.v(m,y,n,p.rgba(k%2==0?0xE89434:p.color,225));
        }
        p.gem(-x,y-.16*s,-z,.029*s,.064*s,a,0xFFFBAA);
    }
    private static void dial(Pen p,double y,double a,double s) {
        for(int k=0;k<12;k++){
            double t=TAU*k/12+.2*sin(a);
            p.arc(y,t+.035,t+TAU/12-.035,.216*s,.007*s,p.color,200);
            p.spoke(y,t,k%3==0?.18*s:.203*s,.244*s,.009*s,k%3==0?0xFFF0AA:0xF9E1FF);
        }
        p.spoke(y,4*a,.025*s,.195*s,.012*s,0xFFF6D0);
        p.spoke(y,a,.025*s,.122*s,.014*s,p.color);
        p.gem(.22*s*cos(4*a),y,.22*s*sin(4*a),.02*s,.041*s,a,0xFFEDBF);
    }
    private static void tide(Pen p,double y,double a,double s) {
        double r=.18*s, x=cos(a)*r,z=sin(a)*r;
        p.gem(x,y,z,.021*s,.045*s,a,0x9EE9FF);
        p.gem(-.74*x,y+.05*s,-.74*z,.014*s,.026*s,a,0xBADBFF);
    }
    private static void train(Pen p,double y,double a,double s) {
        double x=.135*s*cos(a), z=.135*s*sin(a), h=y;
        p.gem(x,y,z,.043*s,.073*s,a,0xE9FFFF);
        for(int i=1;i<5;i++) {
            double b=a-i*1.33, r=(.11+.02*i)*s, u=cos(b)*r,v=sin(b)*r,t=h-.14*s;
            p.plume(x,h,z,u,t,v,.006*s,.004*s,b,p.rgba(0x70B7FF,174),p.rgba(p.color,129));
            p.gem(u,t,v,(.032-.004*i)*s,(.055-.007*i)*s,b,(i==2)?0xFFF6C0:p.color);
            x=u;z=v;h=t;
        }
    }
    private static void furnace(Pen p,double y,double a,double s) {
        for(int i=0;i<4;i++){
            double b=a+TAU*i/4, r=(.115+.04*cos(b*3))*s,u=cos(b),v=sin(b);
            p.plume(.034*u,y-.23*s,.034*v,r*u,y,r*v,.017*s,.047*s,b,p.rgba(0xCB1B16,0),p.rgba(0xFF5621,220));
            p.plume(r*u,y,r*v,.057*cos(b+.92),y+(.235+.12*sin(b*3))*s,.057*sin(b+.92),.047*s,.001,b,
                    p.rgba(0xFF9229,225),p.rgba(0xFF3927,5));
            p.gem(.18*s*u,y+.18*s,.18*s*v,.011*s,.025*s,b,0xFFD560);
        }
        p.gem(0,y,0,.06*s,.14*s,a,0xFFBB6D);
    }
    private static void cloud(Pen p,double y,double a,double s) {
        for(int i=0;i<5;i++) {
            double b=a+i*2.42, r=s*(.144+.084*sin(b*3));
            double x=r*cos(b),z=r*sin(b),h=y+.14*s*cos(b*2);
            p.gem(x,h,z,.013*s,.021*s,a,i%2==0?0xFFE0FF:0xB994FF);
        }
    }
    private static void current(Pen p,boolean cloud,double phase,int layers) {
        int count=min(256/layers+4,max(5,(int)ceil(p.len*8)));
        p.opacity=1;
        for(int j=0;j<2;j++) {
            double x=0,z=0,y=0,r=0;
            for(int k=1;k<=count;k++){
                double h=p.len*k/count, b=TAU*phase+j*PI-h*(cloud?2.32:1.87);
                double s=min(1,min(h,p.len-h)*4);
                double radius=(cloud?.16+.037*sin(b*3):.098+.065*sin(2*b))*s;
                double u=cos(b)*radius,v=sin(b)*radius;
                double w=(cloud?.07+.029*sin(5*b):.028+.012*sin(b))*s;
                int c=cloud?(j==0?0x8E49FF:p.color):(j==0?0x4F64FF:0x49C8FF);
                p.plume(x,y,z,u,h,v,r,w,b,p.rgba(c,cloud?57:93),p.rgba(c,cloud?80:122));
                p.plume(x,y,z,u,h,v,r*.23,w*.23,b,p.rgba(c,cloud?128:214),p.rgba(c,cloud?142:240));
                x=u;y=h;z=v;r=w;
            }
        }
    }
}
