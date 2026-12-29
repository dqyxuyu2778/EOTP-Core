package dev.eotp.core.client.fx;

import static java.lang.Math.*;
import dev.eotp.core.integration.holy.AetherVolume;
import org.joml.Matrix4fc;
import static dev.eotp.core.client.fx.InkMesh.*;

/**
 * Supplemental light only. Shot indices use the spell's actual hit schedule,
 * the ritual impacts use the authored frame numbers. No game-state effects.
 */
public final class AetherImpact {
    private AetherImpact(){}

    /** Gather the same shot clocks before terrain depth is saved. Combat glows
     * have a finite 3D extent, and use no camera translation or facing card. */
    public static void contact(AetherVolume out, Matrix4fc pose,int type,double ticks,int rank,double first,double step) {
        if(ticks<first || step<=0.)return;
        for(int i=max(0,(int)floor((ticks-first-16.)/step));i<rank;i++) {
            double t=(ticks-first-step*i)/20.;
            if(t<0.)break;
            if(type==0 && t<.79) {
                out.contact(pose,3,0,.273,0,1.59+t*.59,.84*exp(-t*6.6));
            } else if(type==1 && t<.507) {
                double q=exp(-t*9.1)+.81*(1.-gate(t,.052,.243));
                out.contact(pose,32,0,1.096,0,1.36*(1.+.39*t),q);
            }
        }
    }

    public static void gammaContact(AetherVolume out,Matrix4fc pose,double t){
        if(t<0. || t>=2.85)return;
        double gain=gate(t,0.,.066)*(1.-gate(t,1.94,2.734));
        double r=2.51*(.82+.21*gate(t,0.,.327));
        out.contact(pose,9,0,.261,0,r,gain*(.672+.26*cos(8.1*t)));
    }

    public static void focusContact(AetherVolume out,Matrix4fc pose,int i,double t,double x,double y,double z) {
        double p=.5+.5*cos(t*18.52+2.51*i);
        out.contact(pose,36,x,y,z,.51+.21*p,.61+.27*p);
    }

    private static void aura(InkMesh m,Sight s,int type,double t,double x,double y,double z,double radius,double op){
        if(radius<=0||op<.004)return;
        m.select(42,type,t);
        double bias=min(.377,radius*.325);
        s.tile(m,x+s.nx*bias,y+s.ny*bias,z+s.nz*bias,radius,radius,0.,alpha(-1,op));
    }
    private static void wash(InkMesh m,int type,double t,double y,double radius,double op) {
        if(radius<=0||op<.004)return;
        m.select(41,type,t);
        m.disk(0,y,0,radius,0.,alpha(-1,op));
    }

    // The jets originate at the lip of the collision, not at screen centre.
    private static void tide(InkMesh m,Sight s,double t,int seq,boolean rite) {
        if(t<0.||t>.79)return;
        double omega=t*.74+seq*1.27,scale=rite?1.38:1.;
        double rise=rite?.91:.103, speed=1.-gate(t,.26,.736);
        if(!rite)wash(m,0,t,.071,1.79+1.79*gate(t,0.,.56),speed);
        if(rite)aura(m,s,0,t,0,rise+.17,0,(1.59+t*.59)*scale,.36*exp(-t*6.6));
        int n=rite?30:24;
        m.select(43,0,t);
        for(int i=0;i<n;i++){
            int k=i+seq*67;
            double u=t-.108*seed(k+287);
            double life=.29+.28*seed(k+194);
            if(u<=.0||u>=life)continue;
            double f=u/life;
            double a=i*2.399963+omega;
            double h=.19+.75*seed(k+476);
            double w=.55+1.04*seed(k+689);
            double alpha=gate(f,0.,.058)*(1.-gate(f,.45,.999));
            double prevX=0,prevY=0,prevZ=0,prevF=0,prevW=0;
            // Particles carry a short tapered ribbon, preserving the falling arc.
            for(int p=0;p<=4;p++){
                double v=p*.25;
                double q=max(.0,f-.399*(1.-v)),theta=a-.19*q;
                double r=(.517+w*q)*scale;
                double x=cos(theta)*r,z=sin(theta)*r;
                double y=rise+4.*h*q*(1.-q)*scale-(rite?.64:.054)*q;
                double width=scale*(.019+.031*seed(k+10))*(.14+.86*sin(2.71*v));
                double gain=alpha*v*(.44+.56*v);
                if(p>0)s.thread(m,prevX,prevY,prevZ,x,y,z,prevW,width,alpha(-1,prevF),alpha(-1,gain));
                prevX=x;prevY=y;prevZ=z;prevW=width;prevF=gain;
            }
            double sz=(.036+.058*seed(k+53))*scale;
            m.select(44,0,t);
            s.tile(m,prevX,prevY,prevZ,sz,sz*1.29,a,alpha(-1,alpha));
            m.select(43,0,t);
        }
    }
    private static void lance(InkMesh m,Sight s,double t,int seq,boolean rite){
        if(t<0.||t>=.507)return;
        double height=rite?1.03:1.124;
        double op=exp(-t*9.1);
        if(!rite)wash(m,1,t,.078,1.33+1.46*gate(t,0,.4),.59*(1.-gate(t,.1,.5)));
        if(rite)aura(m,s,1,t,0,height,0,1.29*(1.+.64*t),op);
        m.select(44,1,t);
        for(int j=0;j<18;j++){
            int k=j+seq*47;
            double v=(t-.077*seed(k+847))/(.199+.218*seed(k+31));
            if(v<=.0||v>=1)continue;
            double a=k*2.399963+seq;
            double r=.27+(.41+.47*seed(k+171))*(1.-pow(1.-v,2));
            double y=height+v*(1.51*seed(k+158)-.68)-.134*v*v;
            double size=(.054+.107*seed(k+441))*sin(PI*v);
            s.tile(m,r*cos(a),y,r*sin(a),size,size*1.29,.28*(a+t),alpha(-1,1.-v*.687));
        }
    }
    public static void gamma(InkMesh m,Sight s,double t,boolean rite){
        if(t<0.||t>=2.85)return;
        double gain=gate(t,0.,.066)*(1.-gate(t,1.94,2.734));
        double floor=rite?.955:.105;
        double rotation=.44*t;
        double growth=gate(t,0.,.327);
        double decay=1.-gate(t,1.57,2.11);
        wash(m,2,t,rite?.082:.064,(1.99+1.77*growth)*(rite?1.42:1.),gain);
        if(rite)aura(m,s,2,t,0,floor+.156,0,2.28*(.82+.21*growth),gain*(.672+.26*cos(8.1*t)));
        m.select(43,2,t);
        int n=rite?48:62;
        for(int j=0;j<n;j++){
            double v=t-.487*seed(383+j);
            double life=.324+.33*seed(j+26);
            if(v<0.)continue;
            double generation=floor(v/life);
            double u=v/life-generation, begin=t-life*u;
            if(begin>2.02)continue;
            double a=2.39996*j+generation*1.219+rotation;
            double r=.51+(.73+seed(j+271)*1.38)*u*(1.66-.66*u);
            double y=floor+u*(1.298+1.38*seed(j+918))-1.261*u*u;
            double rx=cos(a),rz=sin(a);
            double x=r*rx,z=r*rz;
            double len=.042+.181*seed(493+j);
            double op=.83*gain*sin(PI*u);
            double w=.018+.029*seed(j+231);
            s.thread(m,x-len*rx,y-len*(1.3-u),z-len*rz,x,y,z,w*.72,w*1.38,0xffffff,alpha(-1,op));
            if((j&3)==0){
                m.select(44,2,t);
                s.tile(m,x,y,z,len*.53,len*.76,rotation,alpha(-1,op));
                m.select(43,2,t);
            }
        }
        // A few ropes lift in the turbulence of the jet. Phase is deterministic.
        if(decay>0)for(int j=0;j<8;j++){
            double a=j*TAU/8.-3.29*t;
            double r=decay*(1.08+.12*sin(t*6.+j));
            double x0=0,y0=0,z0=0,yp=0,wp=.01;
            for(int i=0;i<=13;i++){
                double u=i/13.,angle=a+u*(.89+.51*sin(1.79*t+j));
                double q=r*(1.+.16*sin(u*9.4+t*11.-j*1.9)-.184*u);
                double x=q*cos(angle),z=q*sin(angle);
                double y=floor+u*(1.025+.913*seed(j+28)+.269*sin(4.*t+a));
                double w=(.033+.052*(1.-u))*decay;
                double op=gain*sin(u*PI)*(.56+.27*sin(5.*u+6.*t+j));
                if(i>0)s.thread(m,x0,y0,z0,x,y,z,wp,w,alpha(-1,yp),alpha(-1,op));
                x0=x;y0=y;z0=z;yp=op;wp=w;
            }
        }
    }
    public static void focus(InkMesh m,Sight s,int i,double t,double x,double y,double z){
        m.select(44,2,t);
        for(int j=0;j<7;j++){
            double f=t*(1.38+seed(i*29+j+41))+seed(i*127+j+7);
            double u=f-floor(f),a=j*2.399963+1.85*floor(f);
            double r=.11+u*.382;
            double w=(.043+.031*seed(i*21+j+1))*sin(u*PI);
            s.tile(m,x+cos(a)*r,y+u*.56,z+sin(a)*r,w,w*1.37,a+t,alpha(-1,.81));
        }
    }
    public static void ritual(InkMesh m,Sight s,int type,double t){
        if(type==0)tide(m,s,t,0,true);
        else if(type==1)lance(m,s,t,0,true);
        else gamma(m,s,t,true);
    }
    public static void pulses(InkMesh m,Sight s,int type,double ticks,int rank,double first,double step){
        if(ticks<first||step<=0.)return;
        int min=max(0,(int)floor((ticks-first-16.)/step));
        for(int i=min;i<rank;i++){
            double t=(ticks-first-step*i)/20.;
            if(t<0.)break;
            if(type==0)tide(m,s,t,i,false);
            else if(type==1)lance(m,s,t,i,false);
        }
    }
}