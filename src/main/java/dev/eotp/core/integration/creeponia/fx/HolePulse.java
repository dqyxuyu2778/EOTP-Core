package dev.eotp.core.integration.creeponia.fx;

import static dev.eotp.core.integration.creeponia.fx.BlastMesh.*;
import static java.lang.Math.*;

/** All clocks are local to a single server event; positions and radii are in blocks. */
public record HolePulse(Kind kind, double time, double seed, P core, double radius, double power, double spin) {
    private static final double TAU = 2*PI;
    // This scale belongs to the remnant, never to TNT power or the conversion sphere.
    static final double SCALE = 1.25;
    static final double PAIR_HEIGHT = 1.83;
    static final double DETONATION = .34;
    static final P NORMAL = new P(-.215, .968, .129).unit();

    public static HolePulse of(Kind kind, double tick, int id) {
        double t=tick/20., z=(id&65535)*(TAU/65536.);
        return switch(kind) {
            case BLACK_TNT, WHITE_TNT -> {
                boolean white=kind==Kind.WHITE_TNT;
                double c=white?step(1.14,1.50,t):step(1.43,1.93,t);
                double r=SCALE*(.085+1.084*ease(t/.405))*(1-c);
                yield new HolePulse(kind,t,z,UP.mul(SCALE*(.31+1.25*ease(t/.36)+.075*sin(t*4))),
                        r,white?gate(-.012,.11,1.35,1.51,t):gate(-.012,.11,1.815,1.989,t),
                        white?.16*z-t*3.6-5.1*c:.16*z+t*3.6+5.1*c);
            }
            case ANNIHILATION -> new HolePulse(kind,t,z,UP.mul(PAIR_HEIGHT),
                    1.06*(1-step(0,.304,t)), 1-step(.212,.323,t), z+1.7*t+12*t*t);
            default -> throw new IllegalArgumentException("No singularity on "+kind);
        };
    }
    // A camera-facing plane for the baked-in lens projection; the disc and ejecta are world oriented.
    void draw(BlastMesh m, boolean optics) {
        switch(kind) {
            case BLACK_TNT -> accrete(m,optics);
            case WHITE_TNT -> eject(m,optics);
            case ANNIHILATION -> collide(m,optics);
            default -> {}
        }
    }

    private static void path(BlastMesh m, P a, P b, double wa, double wb, int rgb, double opacity) {
        if (opacity<.005) return;
        P n=b.sub(a).cross(m.camera(a)).unit();
        P u=n.mul(wa),v=n.mul(wb);
        int c=alpha(rgb,opacity);
        m.flat(a.sub(u),a.plus(u),b.plus(v),b.sub(v),c);
    }
    private static void flare(BlastMesh m,P pos,P axis,double span,double width,int edge,double a) {
        if(a<.005)return;
        m.stroke(pos.sub(axis.mul(span)),pos,0,width,0xfffaff,edge,a);
        m.stroke(pos,pos.plus(axis.mul(span)),width,0,0xfffaff,edge,a);
    }
    private static void chip(BlastMesh m,P p,double size,int i,double rot,int rgb,double a) {
        m.mote(p,size,i+rot,rgb,a);
        if(!m.reduced && i%6==0)m.halo(p,size*3.6,rgb,a*.37);
    }
    private P infall(P x,P y,int i,double u) {
        double r=radius+SCALE*(.10+(1-u)*(3.2+1.65*noise(i+125)))*(1-step(1.42,1.89,time));
        double angle=seed+i*2.39996+u*(1.18+u*(2.34+noise(17*i+6)*2.2));
        double h=SCALE*(2.87*noise(i*15)-.86)*pow(1-u,2);
        return core.plus(x.mul(cos(angle)*r)).plus(y.mul(sin(angle)*r)).plus(NORMAL.mul(h));
    }
    private void disc(BlastMesh m,boolean white) {
        P n=m.camera(core), right=m.across(n);
        P x=UP.cross(NORMAL).unit(), y=NORMAL.cross(x);
        m.ball(core,radius,white?0xfffcf0:0x030210,white?0xc4f6ff:0x190e21,1,32,16);
        P orient=n.cross(NORMAL);
        P major=orient.dot(orient)<1e-6?right:orient.unit(),minor=n.cross(major);
        // Back of the disk seen round the shadow a second time, with a dimmer underside.
        m.rim(core,major,minor,radius,radius*1.055,white?0x6aceff:0xffedd0,power,power,56);
        m.rim(core,major,minor,radius*1.05,radius*1.62,white?0x3ce8ff:0xff702d,power*.78,0,56);
        m.rim(core,major,minor,radius*1.1,radius*1.8,white?0x3040db:0x8732fd,power*.36,0,56);
        int legs=m.reduced?17:38;
        for(int k=0;k<(m.reduced?4:7);k++) {
            int rgb=white?(k==0?0xe2ffff:k==1?0xa8fff7:k<5?0x3cdffc:0x6143e9):
                    k==0?0xfff6cd:k==1?0xffb65c:k<5?0xff6431:0xb274fa;
            double v=radius*(1.065+.035*k+.012*k*k);
            P last=null;
            for(int j=0;j<=legs;j++) {
                double a=TAU*j/legs, f=sin(a);
                P p=core.plus(major.mul(v*cos(a)*(1+.31*(1-abs(f)))))
                        .plus(minor.mul(v*f*(f>0?.958:1.04))).plus(n.mul(.42*radius));
                if(j>0)path(m,last,p,radius*.022,radius*.022,rgb,power*(.48+.27*sin(3*a-spin+k))*(f>0?.64:1));
                last=p;
            }
        }
        for(int k=0;k<(m.reduced?8:15);k++) {
            int rgb=white?(k<3?0xc6fbff:k<7?0x5ed1ff:k<12?0x449bf6:0xa98afc):
                    k<3?0xffefc6:k<7?0xffa044:k<12?0xde562e:0xa44fd8;
            double d=(1.18+.134*k)*radius, w=radius*(.079-.002*k);
            P last=null;
            int count=m.reduced?22:46;
            for(int j=0;j<=count;j++) {
                double a=TAU*j/count;
                P off=x.mul(cos(a)).plus(y.mul(sin(a)));
                P p=core.plus(off.mul(d+.038*sin(a*2-spin+k)));
                if(j>0)path(m,last,p,w,w,rgb,power*(.65+.34*sin(3*a-spin*(3.-.08*k)+k))*(1-k*.052));
                last=p;
            }
        }
    }
    // The same brief spiked silhouette when scene colour or depth cannot be sampled.
    private void crown(BlastMesh m,P x,P y,double r,double gain,boolean outward) {
        if(r<.11 || gain<.01)return;
        int count=m.reduced?56:116;
        int tint=kind==Kind.ANNIHILATION?0xbba2ff:outward?0x59dbff:0xff8848;
        double w=min(.148,r*.19);
        boolean impact=kind==Kind.ANNIHILATION;
        if(!impact) {
            m.rim(core,x,y,r-w,r,0xfff9ea,0,.91*gain,count);
            m.rim(core,x,y,r,r+w*2.6,tint,.76*gain,0,count);
        } else {
            m.halo(core,r,0xb276ff,.44*gain);
        }
        for(int i=0;i<count;i++) {
            double angle=seed+i*2.39996+.064*sin(i+time*7);
            double h=w*(.92+6.28*noise(5*i+1)*noise(7*i+8));
            double start=impact?r*(.32+.45*noise(7*i+9)):r;
            double span=outward?r+h:max(radius,r-h*.65);
            int colour=i%5==0?0xfffcf3:impact?(cos(angle)>0?0x8aefff:0xff9866):tint;
            P base=planar(core,x,y,angle,start);
            path(m,base,planar(core,x,y,angle,span),w*.24,0,colour,gain*(.38+.54*noise(9*i+6)));
        }
    }
    private void accrete(BlastMesh m,boolean optics) {
        P n=m.camera(core), right=m.across(n), up=n.cross(right);
        P x=UP.cross(NORMAL).unit(), y=NORMAL.cross(x);
        double t=time;
        if(!optics && radius>.008) {
            disc(m,false);
            double v=1-sat((t-(t>1.43?1.43:.10))/.47);
            crown(m,right,up,radius+SCALE*(.072+1.48*v*v),
                    .63*gate(.102,.24,.338,.57,t)+gate(1.48,1.611,1.76,1.904,t),false);
        }
        for(int i=1;i<=(m.reduced?32:110);i++) {
            double start=-.31+noise(i*37+3)*1.61,life=.46+.68*noise(7*i+8);
            double u=(t-start)/life;if(u<=0||u>=1)continue;
            double a=gate(0,.13,.87,1,u)*power*(1-step(1.62,1.90,t));
            if(a<.009)continue;
            P p=infall(x,y,i,u);
            if(optics && p.sub(core).dot(n)<0 && p.sub(core).cross(n).dot(p.sub(core).cross(n))<radius*radius)continue;
            double w=SCALE*(.014+.056*noise(13*i))*(1-.55*u);
            int col=i%7==0?0xf6eaff:i%3==0?0xba8afe:i%2==0?0xffab50:0xff682b;
            if(i%3!=0)chip(m,p,w*a,i,t*8,col,a);
            int steps=m.reduced?3:9;
            double sweep=(.060+.133*noise(i*17))*min(1,u*5);
            for(int j=1;j<=steps;j++) {
                double f=j/(double)steps;
                P l=infall(x,y,i,max(0,u-sweep*f));
                path(m,p,l,w*.50*(1-f+1./steps),w*.50*(1-f),col,a*(1.04-f));
                p=l;
            }
        }
        double finalLight=gate(1.765,1.912,1.93,2.095,t);
        if(finalLight>.001) {
            m.halo(core,2.04*finalLight,0xa451ed,.65*finalLight);
            flare(m,core,right,3.10*finalLight,.048,0xe666f3,finalLight);
            flare(m,core,up,.63*finalLight,.042,0xffb33d,finalLight);
        }
    }

    // Follow the same tilted plane as the inflow. Gas is expelled tangentially
    // at the rim, unwinds clockwise and then leaves the plane ballistically.
    private P release(P x,P y,int i,double u,double launch) {
        double a=seed+i*2.39996-(1.-pow(1-u,2.0))*(1.85+noise(6+17*i)*1.75);
        double h=SCALE*(noise(15*i)*3.60-1.18)*u*u;
        double r=SCALE*(launch+.14+(2.88+noise(i+125)*1.61)*u);
        return planar(core,x,y,a,r).plus(NORMAL.mul(h));
    }

    private void eject(BlastMesh m,boolean optics) {
        double t=time;
        P n=m.camera(core), x=UP.cross(NORMAL).unit(), y=NORMAL.cross(x);
        if(!optics && radius>.008) {
            disc(m,true);
            double v=sat((t-(t>1.08?1.08:.10))/.478);
            P right=m.across(n);
            crown(m,right,n.cross(right),radius+SCALE*(.08+2.1*v),
                    .63*gate(.123,.235,.316,.614,t)+gate(1.099,1.18,1.264,1.50,t),true);
        }

        // Successive fronts are tilted with the disc, including in the geometry-only path.
        for(int i=0;i<3;i++){
            double v=t-(i==0?.132:i==1?.661:1.078);
            double a=gate(0,.151,.365,.714,v);
            if(a<.005) continue;
            double r=SCALE*(.54+5.36*(1-pow(1-sat(v/.74),1.72)));
            double w=SCALE*(.018+.064*a);
            P c=core.plus(NORMAL.mul(.104*i+.097*sin(6*v)));
            int rim=i==1?0xffebbd:0xd8ffff,edge=i==1?0x9b87ff:0x27e6ff;
            m.rim(c,x,y,r-.43*a,r,edge,0,a*.33,78);
            m.rim(c,x,y,r,r+w,rim,a*.96,a*.73,78);
            if(!m.reduced)m.rim(c,x,y,r+w,r+.27*a+.11,edge,.48*a,0,78);
        }
        for(int i=1;i<=(m.reduced?37:117);i++){
            double start=.021+1.106*noise(i*37+3);
            double u=(t-start)/(.46+.413*noise(7*i+8));
            if(u<=0||u>=1)continue;
            double a=gate(0,.134,.655,1,u)*gate(.01,.18,1.41,1.793,t);
            if(a<.009)continue;
            double launch=(.085+1.084*ease(start/.405));
            P p=release(x,y,i,u,launch);
            P rel=p.sub(core);
            if(optics && rel.dot(n)<0 && rel.cross(n).dot(rel.cross(n))<radius*radius)continue;
            double w=SCALE*(.017+.048*noise(13*i))*(.85+.44*u);
            int col=i%7==0?0xffdb93:i%3==0?0xa2adff:i%2==0?0x42ebfe:0xe4fffe;
            if(i%3!=0)chip(m,p,w*a,i,-t*8,col,a);
            int steps=m.reduced?3:8;
            double sweep=(.098+.166*noise(i*17))*min(1,u*4);
            for(int j=1;j<=steps;j++){
                double f=j/(double)steps;
                P l=release(x,y,i,max(0,u-sweep*f),launch);
                double s=w*(1-f+.5/steps);
                if(i%7==0 && !m.reduced)m.stroke(p,l,s*.59,s*.42,0xf9ffff,col,a*(1.-f));
                else path(m,p,l,s*.59,s*.42,col,a*(1.-f));
                p=l;
            }
        }
        double pop=gate(1.237,1.34,1.407,1.71,t);
        if(pop>.002){
            P right=m.across(n);
            m.halo(core,2.11*pop,0x45dfff,.62*pop);
            flare(m,core,right,3.8*pop,.052,0x44d6ff,pop);
            flare(m,core,n.cross(right),.61*pop,.031,0xffe9ac,pop);
        }
    }
    private static P planar(P c,P x,P y,double a,double d) {
        return c.plus(x.mul(cos(a)*d)).plus(y.mul(sin(a)*d));
    }
    private void collide(BlastMesh m,boolean optics) {
        double t=time;
        P n=m.camera(core), x=m.across(n), y=n.cross(x);
        int cold=0x65eaff,hot=0xff8951;
        // The tracked holes have already met. All light contracts to this one point.
        if(power>.002 && radius>.001) {
            if(!optics) {
                m.ball(core,radius,0x090615,0x261934,power,24,12);
                m.rim(core,x,y,radius*.98,radius*1.07,0xffefdc,power,power,48);
                m.rim(core,x,y,radius*1.06,radius*1.95,0x8256fc,power*.71,0,48);
            }
            for(int i=0;i<(m.reduced?27:84);i++) {
                double s=noise(i*17+31), a=i*2.39996+spin*.81;
                double d=radius*(1.06+2.09*s);
                double w=(.011+.041*noise(9*i))*power;
                int color=i%2==0?cold:hot;
                P p=planar(core,x,y,a,d);
                P end=planar(core,x,y,a-.12-s*.17,d*1.42);
                path(m,p,end,w,0,color,power*(1-.57*s));
                if(i%3==0) chip(m,p,w*1.26,i,spin,color,power);
            }
        }
        double k=t-DETONATION;
        // Keep one unresolved star during the dark beat, including in the mesh-only path.
        double pinpoint=gate(-.135,-.059,-.012,.038,k);
        if(pinpoint>.002) {
            m.halo(core,.265*pinpoint,0xb583ff,pinpoint*.63);
            m.mote(core,.086*pinpoint,spin,0xfff7e2,pinpoint);
            if(!optics)flare(m,core,x,1.21*pinpoint,.023,0xb070ff,pinpoint);
        }
        if(k<-.008)return;
        double flash=gate(-.008,.036,.083,.354,k);
        if(!optics && flash>.005) {
            P axis=x.mul(.97).plus(y.mul(.243)), up=n.cross(axis);
            m.halo(core,4.8*flash,0x984cea,flash*.98);
            m.halo(core,2.54*flash,0xfffbfb,flash);
            flare(m,core,axis,5.63*flash,.131,0xf0713d,flash);
            flare(m,core,up,4.05*flash,.076,0x895aff,flash);
        }
        if(k<=0)return;
        // Short uneven jets at the centre. These are not additional shock fronts.
        if(!optics)crown(m,x,y,.22+3.73*ease(k/.56),gate(.004,.066,.20,.561,k),true);
        double burst=gate(0,.042,.164,.604,k);
        if(burst>.005) {
            for(int i=0;i<(m.reduced?33:optics?58:108);i++) {
                double u=sat((k-.045*noise(i*23))/.56);
                if(u<=0 || u>=1)continue;
                double angle=i*2.39996+seed;
                double h=noise(29*i+7)*1.12-.38;
                P dir=polar(angle,sqrt(1-h*h),h);
                double span=(1.5+4.54*noise(7*i+5))*ease(u*1.57);
                double w=(.011+.044*noise(17*i))*burst*(optics?.56:1);
                P tail=core.plus(dir.mul(span*(.072+.83*u)));
                P tip=core.plus(dir.mul(span));
                int hue=i%4==1?0xc0a5ff:i%2==0?hot:cold;
                if(i%4==0 && !m.reduced)m.stroke(tail,tip,w,0,0xfff5ed,hue,burst);
                else path(m,tail,tip,w,0,hue,burst*.89);
            }
        }
        double reach=waveRadius(t);
        double impact=waveStrength(t);
        // The principal front is independent of the screen-space lens. It can be seen
        // edge-on or from inside the blast even when the origin leaves the screen.
        if(reach>.02 && impact>.005) front(m,reach,k,impact,optics);
        for(int i=1;i<=(m.reduced?45:128);i++){
            double frac=(k-.168*noise(35*i))/(.474+.677*noise(i+11));
            if(frac<=0 || frac>=1)continue;
            double a=gate(0,.083,.59,1,frac)*(optics?.78:1.), ang=2.39996*i+seed+.19*sin(i*.92);
            if(a<.004)continue;
            double speed=4.73+10.9*noise(27*i+18),w=(.017+.068*noise(11*i))*(optics?.68:1.);
            double pitch=(i%4==0?.94:.32)*noise(i*57+3)-.146;
            P v=polar(ang,cos(pitch),sin(pitch));
            P pos=core.plus(v.mul(speed*ease(frac))).add(0,-1.61*frac*frac,0);
            if(pos.y()<0)continue;
            P tail=core.plus(v.mul(speed*ease(frac-(optics?.112:.158)))).add(0,-1.61*frac*frac,0);
            int hue=i%7==0?0x82e1ff:i%3==0?0xff7933:i%2==0?0xb888ff:0xffcf87;
            if(i%3==1)m.stroke(tail,pos,0,w*.68,0xfff6fc,hue,a);
            else path(m,tail,pos,0,w*.66,hue,a);
            if(i%2==0)chip(m,pos,w*a,i,t*14,hue,a);
        }
    }
    static final double ANNIHILATION_MAX_RADIUS=16.;
    static double waveRadius(double timeSecs) {
        double u=sat((timeSecs-DETONATION)/1.02);
        return ANNIHILATION_MAX_RADIUS*(1.-pow(1.-u,2.30));
    }

    static double waveStrength(double timeSecs) {
        return gate(0.,.078,1.03,1.85,timeSecs-DETONATION);
    }

    // A single pressure front. The hot lip and the thinner, trailing filaments
    // all belong to the same annulus. Keep a depth-tested silhouette when the
    // colour buffer is unavailable (Iris, distance, or lower particle tiers).
    private void front(BlastMesh m,double r,double k,double strength,boolean optics) {
        int steps=m.reduced?60:128;
        double scale=sat(r*.46), heat=strength*scale;
        double wake=min(3.6,r*.31);
        P a0=null,b0=null,h0=null,l0=null,in0=null,glare0=null,e0=null,shadow0=null,veil0=null;
        int c0=0,glow0=0,gas0=0,wake0=0,dark0=0,spill0=0;
        for(int j=0;j<=steps;j++) {
            double ang=TAU*j/steps;
            double a=ang+seed-1.14*k;
            double fluting=.51*sin(5*a)+.25*sin(11*a+3*k)+.115*sin(25*a-4*k);
            double power=(.73+.25*fluting)*strength;
            double x=r-.084*heat*(.91+fluting), y=.113*heat*fluting;
            double w=(.046+.018*fluting)*heat;
            P edge=core.plus(polar(ang,x,y));
            P high=edge.add(0,w,0),low=edge.add(0,-w,0);
            P h=edge.plus(polar(ang,-.225*heat,(.34+.18*fluting)*heat));
            P l=edge.plus(polar(ang,-.191*heat,-(.42+.19*fluting)*heat));
            P inner=edge.plus(polar(ang,-wake*(.75+.29*fluting),(.32*fluting+.23)*heat));
            P glare=edge.plus(polar(ang,-.23*heat,.015*heat));
            double side=.5+.5*cos(a*2.+.24*sin(a*5.));
            int shade=mix(0xff5319,0x9952fc,step(.22,.92,side));
            int gas=mix(shade,0x62dcff,step(.79,.998,side));
            int c=alpha(mix(gas,0xfff0c3,.71+.28*sin(7*a)),power*(optics?.22:1.04));
            int glow=alpha(gas,power*(optics?.092:.85));
            int along=alpha(mix(gas,0xffade2,.13),power*(optics?.091:.74));
            P shadow=optics?null:edge.plus(polar(ang,-wake*.44,.11*heat));
            P veil=optics?null:edge.plus(polar(ang,-wake*1.21,.057*heat));
            int dark=alpha(0x070414,.84*strength);
            int spill=alpha(mix(gas,0x471677,.63),power*.292);
            if(j>0) {
                m.quad(a0,b0,low,high,c0,c0,c,c);
                m.quad(high,a0,h0,h,glow,glow0,gas0,gas);
                m.quad(low,b0,l0,l,glow,glow0,gas0,gas);
                m.quad(edge,e0,glare0,glare,c,c0,glow0,glow);
                if(optics) m.quad(glare,glare0,in0,inner,along,wake0,gas0,shade);
                else {
                    // Shared edges instead of overlapping, independently sorted rings.
                    m.quad(glare,glare0,shadow0,shadow,along,wake0,dark0,dark);
                    m.quad(shadow,shadow0,in0,inner,dark,dark0,spill0,spill);
                    m.quad(inner,in0,veil0,veil,spill,spill0,gas0,gas);
                }
            }
            dark0=dark;spill0=spill;shadow0=shadow;veil0=veil;
            e0=edge;wake0=along;a0=high;b0=low;h0=h;l0=l;in0=inner;glare0=glare;c0=c;glow0=glow;gas0=gas;
        }
        // Short, co-moving folds of hot gas peel off the rim. No free orbits.
        int filaments=m.reduced?19:47,segments=m.reduced?4:8;
        for(int i=0;i<filaments;i++) {
            double u=(noise(i*39+31)+k*.92)%1.;
            double density=gate(.015,.166,.68,.993,u)*heat;
            if(density<.015)continue;
            double phase=seed+i*2.39996-.115+1.242*(k-u*.33);
            double turn=.295+.83*noise(i*17+8);
            double depth=wake*(.18+.71*noise(i*3+6));
            int color=i%7==0?0x95defc:i%4==0?0xad56ff:i%3==0?0xff7542:0xffcc7b;
            P prev=null;
            for(int j=0;j<=segments;j++){
                double f=(double)j/segments;
                double ang=phase-turn*f;
                double d=r-.134*scale-depth*(.029+.38*u+f*(.26+.39*u));
                double h=scale*(.18+.64*noise(7*i+5))*sin(3.14*f+1.31*u)*(.21+u);
                P p=core.plus(polar(ang,d,h*(i%3==0?-1:1)));
                if(j>0){
                    double bright=density*(1.-f*.84);
                    double width=(.015+.045*noise(i+26))*bright;
                    path(m,prev,p,width*1.2,width*.88,color,bright*(optics?.77:.92));
                }else if(i%3==0)chip(m,p,.056*density,i,ang,color,density*.87);
                prev=p;
            }
        }
    }
}
