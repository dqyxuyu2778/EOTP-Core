package dev.eotp.core.integration.creeponia.fx;

import static java.lang.Math.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * One tick-driven, texture-free mesh for both the preview and the client.
 * Positions are expressed in blocks relative to the actual explosion centre.
 * All colour inputs are sRGB and final vertex data use straight alpha.
 */
public final class BlastMesh {
    public enum Kind {
        BLACK_HOLE("black_hole", 42), WHITE_HOLE("white_hole", 36),
        NUCLEAR("nuclear", 68), STORMFLASH("stormflash", 32),
        BLACK_TNT("black_hole", 42), WHITE_TNT("white_hole", 36), ANNIHILATION("hole_annihilation", 44);
        public final String stem;
        public final int ticks;
        Kind(String stem, int ticks) { this.stem = stem; this.ticks = ticks; }
        public static Kind find(String namespace, String path) {
            if (!"eotp_core".equals(namespace)) return null;
            return switch (path) {
                case "black_hole_tnt" -> BLACK_TNT;
                case "white_hole_tnt" -> WHITE_TNT;
                case "hole_annihilation" -> ANNIHILATION;
                case "black_hole_creeper" -> BLACK_HOLE;
                case "white_hole_creeper" -> WHITE_HOLE;
                case "nuclear_tnt", "nuclear_creeper" -> NUCLEAR;
                case "stormflash_tnt", "stormflash_creeper" -> STORMFLASH;
                default -> null;
            };
        }
        boolean optical() {
            return this == BLACK_TNT || this == WHITE_TNT || this == ANNIHILATION;
        }
    }
    public record P(double x, double y, double z) {
        public P plus(P p) { return add(p.x, p.y, p.z); }
        public P add(double a, double b, double c) { return new P(x + a, y + b, z + c); }
        public P sub(P p) { return add(-p.x, -p.y, -p.z); }
        public P mul(double f) { return new P(x*f, y*f, z*f); }
        public double dot(P b) { return x*b.x + y*b.y + z*b.z; }
        public P cross(P p) { return new P(y*p.z - z*p.y, z*p.x - x*p.z, x*p.y - y*p.x); }
        public P unit() { double n = sqrt(dot(this)); return n < 1e-9 ? UP : mul(1/n); }
        public P towards(P p, double f) { return plus(p.sub(this).mul(f)); }
    }
    public record Quad(P a, P b, P c, P d, int ca, int cb, int cc, int cd, double depth) {}
    public static final P ZERO = new P(0,0,0), UP = new P(0,1,0);
    private static final double TURN = 2 * PI;
    public final List<Quad> solids = new ArrayList<>(1536);
    public final List<Quad> soft = new ArrayList<>(2048);
    private P eye, forward, origin;
    private double seed;
    boolean reduced;
    public BlastMesh(P eye, P forward) { reset(eye,forward); }
    public void reset(P eye, P forward) {
        solids.clear(); soft.clear(); this.eye = eye; this.forward = forward.unit(); origin = ZERO;
    }
    public void order() { soft.sort(Comparator.comparingDouble(Quad::depth).reversed()); }
    public void add(Kind kind, P base, double age, int id, boolean lowDetail) {
        add(kind, base, age, id, lowDetail, false);
    }
    void add(Kind kind, P base, double age, int id, boolean lowDetail, boolean optics) {
        if (kind == null || !(age >= 0 && age < kind.ticks)) return;
        origin = base;
        seed = (id & 65535) * (TURN/65536.);
        reduced = lowDetail;
        double s = age / 20.;
        switch(kind) {
            case BLACK_HOLE -> collapse(s);
            case WHITE_HOLE -> fountain(s);
            case NUCLEAR -> cloud(s);
            case STORMFLASH -> discharge(s);
            case BLACK_TNT, WHITE_TNT, ANNIHILATION -> HolePulse.of(kind, age, id).draw(this, optics);
        }
    }
    public static double noise(int i) {
        int x = i * 0x45d9f3b + 0x6d2b79f5;
        x = (x ^ x >>> 16) * 0x45d9f3b;
        return ((x ^ x >>> 16) & 0xffff) / 65535.;
    }
    static double sat(double x) { return max(0,min(1,x)); }
    static double step(double a,double b,double t) { double x=sat((t-a)/(b-a));return x*x*(3-2*x); }
    static double gate(double start, double in, double out, double end, double t) {
        return step(start,in,t)*(1-step(out,end,t));
    }
    static double ease(double u) { u=1-sat(u);return 1-u*u*u; }
    static P polar(double angle,double r,double y) { return new P(cos(angle)*r,y,sin(angle)*r); }
    public static int alpha(int rgb, double opacity) { return (rgb & 0xffffff) | ((int)round(255*sat(opacity)) << 24); }
    public static int mix(int rgb,int other,double d) {
        int f=(int)(sat(d)*256),g=256-f;
        int rb = (rgb & 0xff00ff)*g+(other & 0xff00ff)*f;
        int gr = (rgb & 0xff00)*g+(other & 0xff00)*f;
        return ((rb >>> 8)&0xff00ff) | ((gr >>> 8)&0xff00);
    }
    private P at(P p) { return origin == ZERO ? p : p.plus(origin); }
    public void quad(P a,P b,P c,P d,int ca,int cb,int cc,int cd) {
        int mask=ca|cb|cc|cd;
        if ((mask>>>24)==0) return;
        a=at(a); b=at(b); c=at(c); d=at(d);
        boolean opaque=((ca&cb&cc&cd)>>>24)==255;
        double z=opaque ? 0 : .25*(a.dot(forward)+b.dot(forward)+c.dot(forward)+d.dot(forward));
        (opaque ? solids : soft).add(new Quad(a,b,c,d,ca,cb,cc,cd,z));
    }
    public void flat(P a,P b,P c,P d,int color) { quad(a,b,c,d,color,color,color,color); }
    private void strip(P a,P b,P c,P d,int first,int last) { quad(a,b,c,d,first,first,last,last); }
    P camera(P p) { return eye.sub(origin).sub(p).unit(); }
    P across(P n) { return (abs(n.y)>.99 ? new P(0,0,1):UP).cross(n).unit(); }
    int segments(int n) { return reduced ? max(6,n/2) : n; }

    // A wire is a view-facing solid filament nested in an independent, wider soft band.
    void stroke(P a,P b,double w0,double w1,int core,int edge,double opacity) {
        if (opacity<.008 || w0+w1<.001) return;
        P dir=b.sub(a);
        if(dir.dot(dir)<1e-9) return;
        P n=dir.cross(camera(a)).unit();
        P l=n.mul(w0),r=n.mul(w1);
        flat(a.sub(l),a.plus(l),b.plus(r),b.sub(r),alpha(core,opacity));
        if (edge<0 || reduced && max(w0,w1)<.018) return;
        P ll=l.mul(3.6),rr=r.mul(3.6);
        int e=alpha(edge,opacity*.55);
        quad(a.sub(ll),a.sub(l),b.sub(r),b.sub(rr),edge,e,e,edge);
        quad(a.plus(ll),a.plus(l),b.plus(r),b.plus(rr),edge,e,e,edge);
    }
    void halo(P p, double radius, int color, double strength) {
        if(strength<.006 || radius<.002) return;
        P n=camera(p), x=across(n).mul(radius),y=n.cross(x);
        P prev=p.plus(x);
        int count=segments(20);
        for(int i=1;i<=count;i++){
            double t=TURN*i/count; P next=p.plus(x.mul(cos(t))).plus(y.mul(sin(t)));
            strip(p,p,prev,next,alpha(color,strength),color);
            prev=next;
        }
    }
    void rim(P c,P u,P v,double inner,double outer,int pigment,double ai,double ao,int steps) {
        if (outer<.004 || max(ai,ao)<.003) return;
        P l=c.plus(u.mul(inner)),r=c.plus(u.mul(outer));
        int a=alpha(pigment,ai),b=alpha(pigment,ao);
        int n=segments(steps);
        for(int i=1;i<=n;i++) {
            double t=i*TURN/n;
            P radial=u.mul(cos(t)).plus(v.mul(sin(t)));
            P l2=c.plus(radial.mul(inner)),r2=c.plus(radial.mul(outer));
            strip(l,l2,r2,r,a,b);
            l=l2; r=r2;
        }
    }
    private void corona(P c,double r,int color,int light,double k) {
        P n=camera(c), x=across(n), y=n.cross(x);
        rim(c,x,y,r*.976,r*1.07,light,k,k*.9,56);
        rim(c,x,y,r*1.06,r*1.51,color,k*.65,0,56);
        rim(c,x,y,r*1.05,r*1.18,light,k*.46,0,48);
    }
    void wave(double r,double h,double w,int front,int mist,double k) {
        if (r<.12 || k<.006) return;
        P c=UP.mul(h),u=new P(1,0,0),v=new P(0,0,1);
        rim(c,u,v,max(0,r-w*3.2),r,mist,0,k*.46,56);
        rim(c,u,v,max(0,r-w*.4),r+w*.4,front,k*.6,k,56);
        rim(c,u,v,r+w*.4,r+w*1.2,mist,k*.29,0,56);
    }
    private static P sph(double a,double b) { return polar(a,cos(b),sin(b)); }
    void ball(P centre,double r,int col,int edge,double opacity,int sectors,int rings) {
        if (r<.001 || opacity<.004) return;
        P n=camera(centre);
        sectors=segments(sectors); rings=reduced ? max(4,rings/2):rings;
        for(int j=0;j<rings;j++){
            double a=PI*(j/(double)rings-.5), b=a+PI/rings;
            P lo=sph(0,a), hi=sph(0,b);
            for(int i=1;i<=sectors;i++) {
                double t=TURN*i/sectors;
                P nextLo=sph(t,a),nextHi=sph(t,b);
                double facing=max(0,lo.plus(hi).plus(nextLo).plus(nextHi).dot(n)*.25);
                int rgb=mix(col,edge,pow(1-facing,3.));
                flat(centre.plus(lo.mul(r)),centre.plus(hi.mul(r)),centre.plus(nextHi.mul(r)),centre.plus(nextLo.mul(r)),alpha(rgb,opacity));
                lo=nextLo;hi=nextHi;
            }
        }
    }
    /** Back faces are omitted for the tiny opaque and fading voxel puffs. */
    public void voxel(P p,double dx,double dy,double dz,double angle,int cap,int east,int south,double opacity) {
        if (opacity<.004 || min(dx,min(dy,dz))<.001) return;
        P u=polar(angle,dx,0),v=polar(angle+PI/2,dz,0),y=UP.mul(dy),e=eye.sub(origin).sub(p);
        if(e.dot(u)<0) u=u.mul(-1);
        if(e.dot(v)<0) v=v.mul(-1);
        if(e.y<0) {y=y.mul(-1);cap=mix(east,0x180c24,.4);}
        P a=p.plus(u).plus(v),b=p.sub(u).plus(v),c=p.sub(u).sub(v),d=p.plus(u).sub(v);
        flat(a.plus(y),b.plus(y),c.plus(y),d.plus(y),alpha(cap,opacity));
        flat(a.plus(y),b.plus(y),b.sub(y),a.sub(y),alpha(south,opacity));
        flat(a.plus(y),d.plus(y),d.sub(y),a.sub(y),alpha(east,opacity));
    }
    void mote(P p,double size,double spin,int color,double opacity) {
        voxel(p,size,size,size,spin,mix(color,0xffffff,.45),color,mix(color,0x261833,.31),opacity);
    }
    private static P disc(double angle,double radius,double y) {
        P p=polar(angle,radius,y);
        return new P(p.x*.981-p.y*.194,p.x*.194+p.y*.981+p.z*.085,p.z*.996-p.y*.085);
    }
    // Clockwise inward transport. Lanes have individual launch times and travel rates.
    private P infall(int i,double u,double squeeze,P c) {
        double phi=i*2.3999632+seed+u*(2.35+u*3.83);
        double r=(.77+(1-u)*(2.2+noise(13*i)*2.85))*squeeze;
        double h=(noise(43*i+2)*3.2-1.1)*(1-u)*(1-u);
        return c.plus(disc(phi,r,h*squeeze));
    }
    private void collapse(double s) {
        double k=gate(-.02,.14,1.69,2.08,s), scale=(.18+.82*ease(s/.33))*(1-step(1.49,1.97,s));
        P c=UP.mul(.30+1.03*ease(s/.39)+s*.06);
        double radius=(.917+.023*sin(s*12))*scale;
        ball(c,radius,0x080610,0x281043,1,32,14);
        corona(c,radius,0xb644f2,0xffc580,k);
        // A second high arc follows the apparent edge of the sphere. The tilted
        // accretion disc itself remains in world coordinates when the viewer moves.
        P n=camera(c), x=across(n), y=n.cross(x);
        rim(c,x,y,radius*1.29,radius*1.315,0xe19bff,.52*k,.12*k,64);
        for(int lane=0; lane<(reduced?6:12); lane++) {
            double r=(1.013+lane*.112)*scale, a0=seed+lane*3.89+s*(5.8-lane*.27);
            int pigment=lane<2?0xffe1a4:lane<5?0xff8036:lane<9?0xc2455f:0x993be1;
            double wide=(.015+.024*noise(lane+15))*scale;
            int steps=segments(30);
            P prev=null,lo=null,hi=null;
            for(int j=0;j<=steps;j++) {
                double f=(double)j/steps,a=a0+f*(3.8+2.45*noise(lane+1003));
                double v=r+.06*scale*sin(3*a+lane),h=.042*scale*sin(a*2+lane);
                P p=c.plus(disc(a,v,h));
                P lower=c.plus(disc(a,v-wide*2.8,h)),upper=c.plus(disc(a,v+wide*2.8,h));
                if(j>0) {
                    double alpha=k*pow(sin(PI*(f-.5/steps)),.55);
                    flat(lo,hi,upper,lower,alpha(pigment,alpha*.32));
                    stroke(prev,p,wide,wide,lane<2?0xffefc4:pigment,lane<5?0xff8e3d:-1,alpha);
                }
                prev=p; lo=lower; hi=upper;
            }
        }
        for(int i=1;i<=(reduced?32:84);i++){
            double launch=noise(i+15)*1.03-.25, life=.48+noise(116+i)*.53;
            double u=(s-launch)/life;
            if(u<0||u>=1) continue;
            double a=gate(0,.13,.90,1,u)*k, squeeze=1-step(1.52,1.93,s);
            P p=infall(i,u,squeeze,c);
            int col=i%5==0 ? 0xffaf4e : i%3==0 ? 0xff793c : 0xc899ff;
            double size=(.036+noise(i*3)*.088)*(1-u*.68)*a;
            mote(p,size,5*u+i,col,a);
            if(i%3==0) halo(p,size*3,col,a*.43);
            for(int j=0;j<7;j++){
                double v=max(0,u-(j+1)*.026);
                P old=infall(i,v,squeeze,c);
                stroke(p,old,size*(7-j)*.088,size*(6-j)*.088,col,-1,a*(7-j)*.13);
                p=old;
            }
        }
        double pulse=gate(1.73,1.91,1.93,2.1,s);
        if (pulse>0) {
            halo(c,.54*pulse,0xfc9965,.76*pulse);
            stroke(c.sub(x.mul(1.3*pulse)),c,.001,.045,0xffdbbf,0xe554ff,pulse);
            stroke(c.plus(x.mul(1.3*pulse)),c,.001,.045,0xffdbbf,0xe554ff,pulse);
        }
    }
    private P spray(int i,double f,P centre) {
        double a=seed+i*2.399963+f*.23, spread=noise(17*i+31),up=noise(i+137);
        double radius=(i%4==0 ? .35+spread*.9 : 2.65+spread*3.71)*(1-pow(1-f,1.6));
        double y=(i%4==0? 4.5+up*1.9 : .14+up*4.16)*f-1.35*f*f;
        return centre.plus(polar(a,radius,y));
    }
    private void fountain(double s) {
        double k=gate(-.02,.11,.71,1.44,s),r=(.35+.66*ease(s/.25))*(1-step(.55,1.22,s));
        P c=UP.mul(.39+.73*ease(s/.3));
        ball(c,r,0xfffce1,0x87f6ff,1,24,12);
        corona(c,r,0x48c8fc,0xfffce3,k);
        // A shell separates from the core and travels outward, independently of the jets.
        wave(5.5*ease(s/.91),.12,.27,0xe0ffff,0x1baffb,gate(.01,.09,.33,1.04,s));
        wave(4.8*ease((s-.14)/1.02),.32,.13,0xffebad,0x43e8e4,gate(.14,.25,.53,1.19,s));
        for(int i=0;i<(reduced?4:8);i++) {
            double born=.02+(i%4)*.058, u=s-born;
            double a=gate(.0,.15,.54,1.05,u);
            if(a<.01) continue;
            double height=(3.5+noise(i+12)*1.74)*ease(u/.51);
            int steps=segments(18);
            P prev=c;
            for(int j=1;j<=steps;j++) {
                double f=j/(double)steps, angle=seed+i*TURN/8+1.25*f+s*1.65;
                P p=c.plus(polar(angle,(.17+f*f*(1.45+noise(i+5)*.95))*a,height*f));
                double w=.079*a*(1-f);
                stroke(prev,p,w+.012*a,w, i%4==0?0xffedb8:0xd4ffff,0x43d4ff,a);
                prev=p;
            }
            mote(prev,.076*a,2*s+i,0x74ffff,a);
        }
        for(int i=1;i<=(reduced?42:100);i++){
            double birth=.017+noise(i*2)*.405, life=.58+noise(5*i)*.61;
            double u=(s-birth)/life;
            if(u<0||u>=1) continue;
            double a=gate(0,.085,.52,1,u);
            P launch=UP.mul(.39+.73*ease(birth/.3)),p=spray(i,u,launch);
            int col=i%5==0?0xffdf90:i%3==0?0x68dfff:0xdfffff;
            double size=(.035+noise(i+42)*.089)*a;
            if(i%4!=1) {
                mote(p,size,9*u+i,col,a);
                if(i%3==0) halo(p,size*4,0x54e9ff,.52*a);
            } else {
                P axis=p.sub(launch).unit();
                double d=size*2.58;
                stroke(p.sub(axis.mul(d)),p,0,size,col,0x1ba7fe,a);
                stroke(p,p.plus(axis.mul(d)),size,0,0xfffce2,0x28e1ff,a);
            }
            P tail=spray(i,max(0,u-.253*(1-u)),launch);
            stroke(tail,p,0,size*.45,col,0x2eb4fb,a*.91);
        }
    }

    // A cooling voxel plume. Volume is built out of transient cubes, never block states.
    private void puff(P p,double size,int i,double heat,double alpha,double spin) {
        int ash=mix(0x291d29,0xa8907c,noise(i)*.48);
        int ember=mix(0xff5016,0xffec40,noise(i+43));
        int light=mix(ash,ember,heat);
        int top=mix(light,0xfff1ac,.13+heat*.41);
        int east=mix(light,0x6e2633,.24-.18*heat);
        int front=mix(light,0x211a34,.32-.20*heat);
        voxel(p,size,size*(.71+.44*noise(i+71)),size*.91,spin,top,east,front,alpha);
    }
    private void cloud(double s) {
        double k=gate(-.03,.09,.89,2.94,s), hot=1-step(.35,2.42,s);
        double rise=ease(s/1.8),h=.44+4.93*rise+.43*s;
        double spread=(.56+2.1*ease(s/1.64))*(1+.12*step(1.51,2.96,s));
        // Ignition, then low pressure fronts at two distinct rates.
        double first=gate(-.02,.07,.175,.63,s);
        if(first>.001) {
            P c=UP.mul(.38+s*2);
            ball(c,.22+1.45*first,0xfff8c4,0xffac36,first,20,10);
            halo(c,3.55*first,0xffab27,.71*first);
        }
        wave(6.3*ease(s/1.47),.18,.43,0xfff79c,0xf67a10,gate(.02,.095,.89,1.74,s));
        wave(5.35*ease((s-.13)/1.52),.29,.24,0xf4bb43,0xb7ce3f,gate(.13,.25,.51,1.69,s));
        for(int i=0;i<(reduced?28:64);i++){
            double u=(s-.034-noise(i)*.15)/(1.18+.61*noise(i+27));
            if(u<0||u>=1) continue;
            double angle=i*2.4+seed,a=gate(0,.13,.46,1,u);
            P p=polar(angle,(4.8+noise(i+27)*1.38)*ease(u*1.18),.13+(.33+.52*noise(i+51))*sin(PI*u));
            puff(p,(.13+.31*noise(3*i))*a,i,.13+.63*(1-u),a*.82,angle+.32*u);
        }
        // Successive parcels of hot gas rise through the narrower stem.
        int levels = reduced ? 10 : 16;
        for(int j=0;j<levels;j++){
            double f=(j+.5)/levels, y=f*h;
            for(int i=0;i<(reduced?3:5);i++){
                int q=j*9+i;
                double a=gate(.02*f,.28*f+.036,1.33+f*.66,2.25+f*.77,s);
                double radius=(.46+.49*pow(abs(2*f-1),3.))*(.93+.16*sin(8*f-s*5));
                double angle=seed+i*2.39+j*.8+s*(1.6-f);
                double lift=.09*sin(11*f-5*s);
                P p=polar(angle,radius*(.43+.48*noise(q+29)),y+lift);
                double fire=sat(hot*1.23+.25*sin(13*f-s*5+noise(q)*2.7));
                puff(p,radius*(.59+.34*noise(q+301))*(.48+.52*a),q,fire,a,angle);
            }
        }
        // The torus turns over as it rises. Smaller soot blocks overtake the upper edge.
        int capCount=reduced?105:242;
        for(int i=1;i<=capCount;i++){
            double a=gate(.07+noise(i)*.08,.28+noise(i)*.12,1.68+noise(i)*.54,2.67+.73*noise(i+200),s);
            double angle=seed+i*2.399963+.21*s,f=noise(i+27),around=TURN*noise(i+8)+s*1.25;
            double radius=(.62+.31*cos(around)+.21*(f-.5))*spread;
            double lift=(.36*sin(around)+.13*(f-.43))*spread;
            if(i%4==0){radius*=.59;lift+=spread*.29;}
            P p=polar(angle,radius,h+lift+.23*noise(i)*s);
            double size=spread*(.113+.162*noise(i+103))*(.55+.45*a);
            double heat=sat(hot*(.52+.76*noise(39*i))-.97*lift/spread-.065);
            puff(p,size,i,heat,a,angle+.13*s);
        }
        // Broken, hot underside followed by cooling ash detached from the upper lip.
        for(int i=1;i<=(reduced?34:90);i++){
            double u=(s-.16-noise(5*i)*.48)/(1.15+noise(i+15)*1.14);
            if(u<=0||u>=1) continue;
            double angle=seed+i*2.399963+.18*s;
            double a=gate(0,.125,.59,1,u);
            double ringRadius=spread*(.86+.38*noise(i*39)+.13*u);
            double y=h+spread*(.24*noise(i+31)-.35)+u*u*(i%3==0?1.7:-2.1);
            P p=polar(angle,ringRadius,y);
            int color=i%9==0?0xc8db3e:i%7==0?0xfffac7:0xff9b27;
            if (i%3==0) puff(p,(.12+.11*noise(i+11))*a,i,.33*hot,a,angle);
            else mote(p,(.029+.042*noise(i+6))*a,angle,color,a);
        }
        double belt=gate(.18,.36,.92,2.14,s);
        wave(spread*1.28,h*.73,.126,0xffdd64,0xe67322,belt*.89);
        for(int i=1;i<=(reduced?46:104);i++){
            double begin=.055+noise(42+i)*.62, u=(s-begin)/(.89+noise(3*i)*1.36);
            if(u<=0||u>=1) continue;
            double a=gate(0,.12,.68,1,u);
            double angle=i*2.3999632+seed, height=(4.8+noise(i+42)*7.94),len=(2.04+noise(i+28)*3.51);
            P p=polar(angle,len*ease(u),.2+height*u-9.15*u*u);
            P tail=polar(angle,len*ease(u-.084),.2+height*(u-.084)-9.15*(u-.084)*(u-.084));
            int color=i%4==0?0xc4eb3a:i%3==0?0xffef62:0xff8a23;
            mote(p,.053*a,angle+s,color,a);
            stroke(p,tail,.027*a,.002,color,0xff651d,.82*a);
        }
    }

    private static double restless(int i,double t) {
        int n=(int)floor(t);
        double f=step(.20,.90,t-n);
        return 2*(noise(i+151*n)*(1-f)+noise(i+151*(n+1))*f)-1;
    }
    private void fork(P a,P b,double width,double opacity,int id,double s,int parts,boolean amber,boolean branching) {
        if(opacity<.006) return;
        int core=amber?0xfff7b6:0xf6ffff, glow=amber?0xffb425:0x268bff;
        P delta=b.sub(a),u=across(delta.unit()),v=delta.unit().cross(u);
        double w=sqrt(delta.dot(delta))/parts*.52;
        P prev=a;
        for(int j=1;j<=parts;j++){
            double f=(double)j/parts;
            P p=j==parts ? b : a.towards(b,f).plus(u.mul(restless(43*id+j,s*7.4)*w)).plus(v.mul(restless(153*id+j,s*7.4)*w));
            double edge=width*(1-.43*f);
            stroke(prev,p,edge*1.1,edge,core,glow,opacity);
            if(branching&&j==parts/2){
                P target=p.plus(delta.mul(.28)).plus(u.mul(w*1.9*restless(135+id,s*2))).plus(v.mul(w*1.35));
                fork(p,target,width*.49,opacity*.84,id+44,s,4,amber,false);
            }
            prev=p;
        }
    }
    private void discharge(double s) {
        double k=gate(-.01,.11,.81,1.51,s);
        double radius=(.19+1.99*ease(s/.41))*(1-step(.89,1.52,s));
        P c=UP.mul(.36+1.92*ease(s/.39));
        double down=gate(-.02,.065,.16,.49,s)+.72*gate(.57,.61,.66,.86,s);
        if(down>.003) {
            P top=c.add(-.57,6.92,0),knee=c.add(.35,3.64,-.11),mid=c.add(-.6,3.48,.1);
            fork(top,knee,.082*down,down,13,s,6,true,true);
            fork(knee,mid,.073*down,down,18,s,2,true,false);
            fork(mid,c,.092*down,down,17,s,7,true,true);
            fork(c,UP.mul(.08),.058*down,down,21,s,5,true,false);
        }
        if(k>.003) {
            P n=camera(c),x=across(n),y=n.cross(x);
            rim(c,x,y,radius*.25,radius,0x1571fc,.075*k,.31*k,40);
            rim(c,x,y,radius,radius*1.22,0x268bff,.34*k,0,40);
            halo(c,radius*.81,0x1d67ff,.49*k);
            ball(c,.19*k+.10*down,0xfffeeb,0x82fdff,1,16,8);
            halo(c,.89*k,0x6de8ff,.65*k);
            // All paths share nodes at intersections. Earth contacts are fixed within a discharge.
            int lanes = reduced?5:8, rows=6;
            P[][] nodes = new P[lanes][rows+1];
            for(int i=0;i<lanes;i++) for(int j=0;j<=rows;j++) {
                double a=seed+i*TURN/lanes+.85*s+.21*sin(s*4+.7*j)+.12*restless(i*12+j,s*4.7);
                double b=(j/(double)rows-.5)*PI+((j==0||j==rows)?0:.085*restless(16*i+j,s*4.3));
                nodes[i][j]=c.plus(sph(a,b).mul(radius));
            }
            for(int i=0;i<lanes;i++) {
                for(int j=0;j<rows;j++){
                    int id=53*i+j;
                    P p=nodes[i][j];
                    double a=k*(.79+.21*sin(s*8+id));
                    fork(p,nodes[i][j+1],.031,a,id,s,3,false,false);
                    if(j>0 && ((i+j)%3!=0))
                        fork(p,nodes[(i+1)%lanes][j],.022,.92*a,221+id,s,3,false,false);
                    if(j>0 && j<5 && (j+i)%4==0) {
                        mote(p,.061*k,s+i,0x9cffff,a);
                        halo(p,.28*k,0x4ddfff,.60*a);
                    }
                }
                fork(c,nodes[i][2+i%3],.043,k,i+601,s,6,i%4==0,true);
                double u=gate(.016+i*.024,.17+i*.025,.51+i*.048,.93+i*.044,s);
                P tip=polar(seed+i*TURN/lanes,2.9+noise(341+i)*1.67,.076);
                fork(nodes[i][1],tip,.038,u,i+501,s,7,i%3==0,true);
                halo(tip,.39,0x6de8ff,u*.74);
            }
        }
        wave(4.73*ease((s-.1)/1.21),.116,.18,0x91f5ff,0x2373fd,gate(.1,.22,.66,1.51,s));
        for(int i=0;i<(reduced?19:47);i++){
            double u=(s-.077-noise(i+331)*.65)/(.43+.45*noise(i+28));
            double a=gate(0,.125,.45,1,u);
            if(a<.002) continue;
            double angle=i*2.399963+seed;
            P p=polar(angle,1.3+ease(u)*(1.7+noise(i+112)),.18+(1-u)*noise(i+452)*2.95);
            mote(p,.061*a,s*8+i,i%5==0?0xffce52:0x7beaff,a);
        }
    }
}
