package dev.eotp.core.client.fx;

import static dev.eotp.core.client.fx.InkMesh.*;
import static java.lang.Math.*;

/** Sharp scarf cuts. Material samples the hit-test data instead of owning another copy
 * of a timeline. Glyph facets have world-space thickness, not camera-dependent width. */
public final class LiveCuts {
    public interface Path { void sample(int piece,double frame,double[] xyzw); }
    private LiveCuts(){}
    private static final double[] LO={-.121,-.130,-.181,-.129,-.119,-.184,-.205};
    private static final double[] HI={.138,.135,.193,.123,.111,.177,.194};
    private static final double[] ARM={.084,.082,.139,.114,.106,.093,.062};
    public static void material(InkMesh o,Sight s,Path path,double f){
        if(f<0||f>=84)return;
        double[] d=new double[4];
        double lx=0,ly=0,lz=0,lr=0;
        for(int i=0;i<7;i++){
            path.sample(i,f,d);
            double x=d[0],y=d[1],z=d[2],scale=d[3];
            if(scale<.003){lr=0;continue;}
            double lo=LO[i]*scale,hi=HI[i]*scale,w=ARM[i]*scale;
            double ax=x+.5*lo,ay=y+.8660254*lo,az=z-w*.44;
            double bx=x+.5*hi,by=y+.8660254*hi,bz=z+w*.42;
            double m=(ax+bx)*.5,n=(ay+by)*.5,k=z+w*.91;
            // The emissive centre follows the common diagonal; retain the jagged outer shell.
            double za=z+.261*lo,zb=z+.261*hi;
            int c=alpha(-1,unit(scale*2.)),faint=alpha(-1,unit(scale*1.4)*.75);
            o.select(3,i,f/60);
            // Wedge, leading ridge and back. Shape keeps exact holes as segments ablate.
            double depth=(.23+.133*sin(i*28.+f*.31))*scale;
            for(int sign=1;sign>=-1;sign-=2){
                double off=sign*w*.33;
                o.vertex(ax,ay,az,0,0,c);
                o.vertex(m,n,k,.5,0,c);
                o.vertex(m+.866*off,n-.5*off,z-depth,.5,1,c);
                o.vertex(ax+.55*off,ay-.35*off,az-depth*.79,0,1,faint);
                o.vertex(m,n,k,.5,0,c);
                o.vertex(bx,by,bz,1,0,c);
                o.vertex(bx+.55*off,by-.35*off,bz-depth*.6,1,1,faint);
                o.vertex(m+.866*off,n-.5*off,z-depth,.5,1,c);
            }
            o.select(0,i,f/60);
            double r=(i==0||i==6?.142:.185)*scale;
            if(lr>.98&&scale>.98){
                ax=lx;ay=ly;za=lz;
            }
            s.thread(o,ax,ay,za,bx,by,zb,r*.89,r*.94,c,c);
            lx=bx;ly=by;lz=zb;lr=scale;
            o.select(4,i,f/60);
            o.strip(ax,ay,za,bx,by,zb,-.866,.5,0,r*.86,r,c,c);
            if(i==1||i==4||i==5){
                double a=.25+.65*abs(sin(.131*f+i*.93));
                o.select(2,0,f/60);
                s.tile(o,m,n,k,r*a,r*.55*a,s.angle(.5,.866,.25),c);
            }
        }
        // Detached sharp flecks, with the original nonuniform progress, anchored to old poses.
        for(int i=0;i<79;i++){
            int h=i*27+417;double start=seed(h)*59.+1.;
            double t=(f-start)/(5.+12*seed(h+1));if(t<0||t>1)continue;
            int j=(i*19)%7;path.sample(j,start,d);
            double r=(.064+seed(h+2)*.092)*(1.-.4*t);
            double x=d[0]+(seed(h+3)-.5)*(.16+.54*t),y=d[1]+(seed(h+4)-.5)*(.28+.58*t)-.13*t*t,z=d[2]+.45*t;
            int a=alpha(-1,gate(t,0,.09)*(1-gate(t,.32,.99)));
            if(i%3==0){o.select(10,i%9,f/60);s.tile(o,x,y,z,r,r*.42,i+t,a);}
            else{o.select(1,0,f/60);s.thread(o,x,y,z,x+.018,y+.024,z+r*(1.+seed(h+5)*1.74),.024,.032,a,a);}
        }
    }
    public static void contact(InkMesh o,Sight s,double f){
        if(f<0||f>=17)return;
        double r=(.17+1.37*(1-pow(1-unit(f/3.1),3)))*(1-gate(f,4.,16.));
        int c=alpha(-1,1.-gate(f,3.,14.));
        o.select(2,0,f/60);
        s.tile(o,s.nx*.048,s.ny*.048,s.nz*.048,r,r,.067+.005*f,c);
        for(int i=0;i<13;i++){
            double a=i*2.399+.083;
            double dx=cos(a),dy=sin(a),dz=seed(i*19)*1.68-.84;
            double u=(f+.7)/(8.+8.*seed(i*41+1));if(u>1)continue;
            double x0=unit(u*u)*.87,x1=pow(u,.52)*1.25;
            o.select(4,0,f/60);
            s.thread(o,x0*dx,x0*dy,x0*dz,x1*dx,x1*dy,x1*dz,.09*(1.-u),.032,c,c);
        }
    }
    public static void melee(InkMesh o,double secs){
        double t=secs/.286;
        if(t<0||t>=1)return;
        double k=1.-pow(1-unit((t+.018)/.33),3),front=-1.04+k*2.24;
        double back=-1.04+gate(t,.32,1.)*2.02;
        double span=front-back;
        o.select(8,0,secs);
        o.card((front+back)*.5,.014,.0,span*.5,.363*(1.-gate(t,.47,1.)),.0,alpha(-1,1-gate(t,.41,.95)));
        o.select(2,0,secs);
        double radius=.76*(1.-gate(t,.21,.71));
        o.card(front-.19,.0,.01,radius,radius*.72,.09,alpha(-1,1-gate(t,.22,.72)));
        for(int i=0;i<22;i++){
            int n=i*55+6;
            double u=(t-seed(n)*.12)/(.5+.39*seed(n+1));if(u<=0||u>=1)continue;
            o.select(10,i&7,secs);
            double r=seed(n+3)*.135*(1.-u);
            o.card((seed(n+4)-.5)*2.+u*.54,(seed(n+2)-.5)*(u*1.63),.05+u*seed(n+5)*.55,r*1.2,r*.45,(seed(n+4)-.5)*1.5+u,alpha(-1,1-gate(u,.46,1)));
        }
    }
    private static void facet(InkMesh o,double t,double v,int n,double progress,double tail,double amp,int color){
        double q=tail+(progress-tail)*t;
        double a=(n==1?-1:1)*(-2.07+q*4.14);
        double bulge=pow(max(.0001,sin(PI*t)),.67);
        double inner=.84*amp*bulge;
        double r=(n==2?1.85:1.62)-inner*v;
        double y=(.14*bulge+.15*sin(a))*v;
        double tilt=n==0?.69:n==1?-.87:.24;
        double x=r*sin(a),z=r*cos(a)-.31;
        o.vertex(x*cos(tilt)-y*sin(tilt),x*sin(tilt)+y*cos(tilt),z,t,v,color);
    }
    /** Blade travels in an arc in the attacker's space. Each impact peaks on frames 5, 16, 27. */
    public static void gem(InkMesh o,Sight s,double f){
        for(int n=0;n<3;n++){
            double u=f-11*n;
            if(u<0||u>=23.)continue;
            double lead=1.-pow(1-unit(u/10.4),1.63);
            double tail=pow(unit((u-3.)/11.2),1.5);
            if(lead>tail+.01){
                int c=alpha(-1,gate(u,0,2)*(1.-gate(u,9,14)));
                double strength=(.42+.58*gate(u,0,4.6))*(1.-gate(u,6.,14.));
                for(int k=0;k<34;k++){
                    double lo=k/34.,hi=(k+1.)/34.;
                    o.select(5,n,u/60.);
                    facet(o,lo,0,n,lead,tail,strength,c);facet(o,hi,0,n,lead,tail,strength,c);
                    facet(o,hi,1,n,lead,tail,strength,c);facet(o,lo,1,n,lead,tail,strength,c);
                    o.select(7,n,u/60.);
                    // Split pale air-trails outside the jewel.
                    for(int m=1;m<=2;m++){
                        double a=-.039*m-.129*sin(PI*lo)*m;
                        double b=-.039*m-.129*sin(PI*hi)*m;
                        int d=alpha(-1,.66*strength*sin(PI*hi));
                        facet(o,lo,a-.023,n,lead,tail,strength,d);facet(o,hi,b-.023,n,lead,tail,strength,d);
                        facet(o,hi,b+.023,n,lead,tail,strength,d);facet(o,lo,a+.023,n,lead,tail,strength,d);
                    }
                }
            }
            for(int i=0;i<28;i++){
                int h=n*6842+i*39;
                double a=seed(h);
                double t=(u-a*8.-1.)/(6.+9.*seed(h+1));if(t<=0||t>=1)continue;
                double theta=(a-.5)*3.85*(n==1?-1:1),roll=n==0?.69:n==1?-.87:.24;
                double r=1.3+(.25+.76*seed(h+2))*sqrt(t);
                double x=sin(theta)*r*cos(roll),y=sin(theta)*r*sin(roll)-.74*t*t+(seed(h+3)-.5)*1.1*t;
                double z=cos(theta)*r-.31;
                double size=(.031+.144*pow(seed(h+4),1.7))*(1.-.56*t);
                o.select(i%6==0?9:6,i&7,u/60);
                s.tile(o,x,y,z,size,size*(i%6==0?1.:.61),h+.83*t,alpha(-1,(1.-gate(t,.53,1))*gate(t,0,.07)));
            }
        }
    }
}
