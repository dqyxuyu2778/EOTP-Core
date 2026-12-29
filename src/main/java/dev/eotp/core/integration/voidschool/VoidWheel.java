package dev.eotp.core.integration.voidschool;

import dev.eotp.core.client.fx.InkMesh;
import dev.eotp.core.client.fx.Sight;
import dev.eotp.core.integration.aoaspells.ScrollOrbit;
import static dev.eotp.core.client.fx.InkMesh.*;
import static java.lang.Math.*;

/** All gates and runes use original artwork. Only their placements and the ejected light are dynamic.
 * Projectile sockets are taken from the actual scroll anchors, including crouching
 * and thumbnail pose transforms supplied by the Curio renderer. */
public final class VoidWheel {
    private VoidWheel(){}
    private static final double SCALE=.002926125, UNIT=1/.012;
    private static final double[] BEARINGS={-67.5,-30,-15,15,30,60,75,112.5,150,165,195,210,240,255};
    private static int realm(int k){return Math.floorMod(k,23);}
    private static final double[][] CARDINAL={{329,-58},{329,-40},{348,-40},{348,-22},{369,-22},{369,22},{348,22},{348,40},{329,40},{329,58}},
         COMPASS={{225,-44},{217,-44},{217,-32},{232,-18},{232,18},{217,32},{217,44},{225,44}};
    private static void socket(InkMesh out,double a,double[][] xy){
        double c=cos(a),s=sin(a);
        for(int j=1;j<xy.length;j++) {
            double[] p=xy[j-1],q=xy[j];
            out.streak(c*p[0]-s*p[1],s*p[0]+c*p[1],0,c*q[0]-s*q[1],s*q[0]+c*q[1],0,5.2,-1);
        }
    }
    public static void ring(InkMesh o,double sec,Tiles ink){
        // All free-running oscillators on the wheel close at 90 seconds like ScrollOrbit.
        double t=sec%90.;
        o.select(0,0,t);o.card(0,0,0,383,383,0,-1);
        o.select(1,0,t);
        for(int i=0;i<8;i++){
            double a=i*PI/4;
            if((i&1)==0)socket(o,a,CARDINAL);
            socket(o,a,COMPASS);
            o.streak(220*cos(a)+9*sin(a),220*sin(a)-9*cos(a),0,220*cos(a)-9*sin(a),220*sin(a)+9*cos(a),0,4,-1);
        }
        for(int j=0;j<2;j++){
            int n=j==0?8:15;double r=j==0?188:337;
            for(int k=0;k<n;k++){
                double a=TAU*(k+.5)/n-PI/2;
                ink.tile(0,(k+2*j)%5,t,r*cos(a),r*sin(a),.018*UNIT,22,0);
            }
        }
        ink.tile(0,4,t,0,0,.008*UNIT,110,0);
        double a0=toRadians(16*t);
        for(int i=0;i<14;i++){
            double a=toRadians(BEARINGS[i])+a0;
            ink.tile(1,i,t,262.5*cos(a),262.5*sin(a),.064*UNIT,40,a0);
        }
        for(int i=0;i<23;i++){
            double x=ScrollOrbit.right(i,t)/SCALE,y=-ScrollOrbit.up(i,t)/SCALE;
            double r=i>=15?22:20;
            ink.tile(2,i>=15?i-15:i+8,t,x,y,.044*UNIT,r,toRadians(t*(i>=15?24:8)));
        }
    }
    public interface Tiles {
        void tile(int layer,int index,double time,double x,double y,double z,double radius,double roll);
    }
    public static void bloom(InkMesh o,double opening,int openRGB,double fired,int fireRGB) {
        if(opening>=0&&opening<6.8){
            double p=opening/6.8,s=pow(1-p,.72),r=.31+.92*s;
            o.select(6,0,p);
            o.card(0,0,.029,r,r,.08*p,alpha(openRGB,s));
        }
        if(fired>=0&&fired<7.6){
            double p=fired/7.6,r=1.08-.64*p;
            o.select(6,1,p);
            o.card(0,0,.045,r,r,0,alpha(fireRGB,(1-p)*1.32));
            o.select(7,0,p);
            for(int i=0;i<4;i++){
                double a=PI*(.25+i*.5),d=.46+.45*p;
                o.card(d*cos(a),d*sin(a),.053,.13,.13,0,alpha(fireRGB,1-p));
            }
        }
    }
    public static void trail(InkMesh o,double x0,double y0,double z0,double x1,double y1,double z1,
                           double bx,double by,double bz,int index,int rgb,double sec){
        double u=1-(index-1)*.2,v=1-index*.2;
        o.select(8,0,sec%90.);
        o.strip(x0,y0,z0,x1,y1,z1,bx,by,bz,.207*u,.207*v,alpha(rgb,u),alpha(rgb,v));
    }
    static final double[] FRAMES={0,.48,1.15,2.,2.65,4.,5.6,7.4};
    static final double[] SIZE={0,.31,.64,.90,1.,1.,1.,1.};
    static final double[] POWER={0,.94,1.,.99,.90,.74,.38,0.};
    private static double phase(double[] values,double t){
        for(int i=1;i<FRAMES.length;i++)if(t<=FRAMES[i])
            return values[i-1]+(values[i]-values[i-1])*(t-FRAMES[i-1])/(FRAMES[i]-FRAMES[i-1]);
        return values[values.length-1];
    }
    public static void shock(InkMesh o,Sight eye,int k,double sec){
        if(sec<=0||sec>=.37)return;
        int id=realm(k);
        double p=sec/.37,r=FrontBarrage.RADIUS*phase(SIZE,sec*20.),power=phase(POWER,sec*20.);
        o.select(9,id,p);
        o.disk(0,.021,0,r*1.42,0,alpha(-1,power));
        o.select(10,id,p);
        // View-weighted meridians. The rim intensity travels with the physical curved surface.
        int slices=32,rings=9;
        double delta=TAU/slices,co=cos(delta),si=sin(delta);
        for(int j=0;j<rings;j++){
            double a=PI*j/(2.*rings),b=PI*(j+1)/(2.*rings);
            double r0=r*cos(a),r1=r*cos(b),y0=r*sin(a),y1=r*sin(b);
            double cx=1,cz=0;
            int left0=tone(eye,1,0,cos(a),sin(a),power),left1=tone(eye,1,0,cos(b),sin(b),power);
            for(int i=1;i<=slices;i++){
                double u=(i-1.)/slices,v=i/(double)slices,dx=co*cx-si*cz,dz=si*cx+co*cz;
                int right0=tone(eye,dx,dz,cos(a),sin(a),power),right1=tone(eye,dx,dz,cos(b),sin(b),power);
                o.vertex(cx*r0,y0,cz*r0,u,y0/r,left0);
                o.vertex(dx*r0,y0,dz*r0,v,y0/r,right0);
                o.vertex(dx*r1,y1,dz*r1,v,y1/r,right1);
                o.vertex(cx*r1,y1,cz*r1,u,y1/r,left1);
                cx=dx;cz=dz;left0=right0;left1=right1;
            }
        }
        o.select(11,id,p);
        if(p<.48){
            double d=(r+.14)*1.31;
            eye.tile(o,0,.17*r,0,d,d*.79,0,alpha(-1,gate(p,.48,.09)));
        }
        // Heated chips ejected from the breaking shell rather than suspended glyphs.
        for(int i=0;i<17;i++){
            int n=id*67+i*13;
            double f=unit((p-.04-.20*seed(n))/.77);
            if(f<=0||f>=1)continue;
            double ang=i*2.4-.39*f,bt=.10+.89*seed(n+2);
            double motion=1.-pow(1.-f,1.63);
            double l=1.94*(.56+motion*(.46+.55*seed(n+9)));
            double x=l*cos(bt)*cos(ang),z=l*cos(bt)*sin(ang);
            double y=l*sin(bt)+.65*f-1.00*f*f;
            double d=.139*(.55+seed(n+8))*sqrt(sin(PI*f));
            o.select(12+(i%3),id,p);
            eye.tile(o,x,y,z,d*1.18,d*.91,f*2.34+i,alpha(-1,gate(f,.99,.64)));
        }
    }
    private static int tone(Sight s,double x,double z,double radius,double h,double strength){
        double d=(s.nx*x+s.nz*z)*radius+s.ny*h;
        int a=(int)round(255*strength*(.19+.81*gate(d,-.23,.05)));
        int glow=(int)round(255*exp(-13.*d*d));
        return (a<<24)|(glow<<16)|65535;
    }
}
