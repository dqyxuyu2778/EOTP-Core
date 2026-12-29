package dev.eotp.core.client.fx;

import static java.lang.Math.*;
import static dev.eotp.core.client.fx.InkMesh.*;

/** A field in block units. Only the hand/choreography coordinates are external.
 * All light, optical filaments, gas, shutter and lensing are evaluated at draw time. */
public final class ConvergenceField {
    private static final int WHITE=-1;
    private ConvergenceField(){}
    public interface Orbit {double get(double t,int i,int k);}
    public static void launch(InkMesh o,Sight s,Orbit path,double t){
        if(t<0||t>=4.95)return;
        for(int i=0;i<4;i++){
            if(i==3?t<2.30:t>2.65)continue;
            double r=path.get(t,i,3)/16.;
            if(r<.002)continue;
            double x=path.get(t,i,0)/16.,y=(path.get(t,i,1)-21)/16.,z=path.get(t,i,2)/16.;
            if(i!=3||t>3.4){
                for(int j=0;j<(i==3?3:2);j++){
                    o.select(1,i==3?j:i,t);
                    double lx=x,ly=y,lz=z;
                    for(int k=1;k<=22;k++){
                        double u=k/22.,sample=max(i==3?3.4:0,t-u*(i==3?.297:.23));
                        double a=(i==3?t*12+TAU*j/3.+u*7.:t*7+TAU*i/3.+j*PI+u*3.);
                        double dx=path.get(sample,i,0)/16.;
                        double dy=(path.get(sample,i,1)-21.)/16.+sin(a)*r*(i==3?.52*(1-u):.35*u);
                        double dz=path.get(sample,i,2)/16.+cos(a)*r*(i==3?.56*(1-u):.48*u);
                        double w=r*(i==3?.19:.148)*(1.-u);
                        int c=alpha(-1,pow(1-u,1.28));
                        s.thread(o,lx,ly,lz,dx,dy,dz,w+.003,w,c,c);
                        lx=dx;ly=dy;lz=dz;
                    }
                }
            }
            int sparks=i==3?44:15;
            o.select(2,i,t);
            for(int n=0;n<sparks;n++){
                double q=(seed(43*n+i)+t*(.63+.35*seed(n*367)))%1;
                double a=(seed(n*87+i)*TAU+t*(i==3?-3.65:4.32));
                double d=r*(1.+(1.-q)*(i==3?.674:1.4));
                double jx=sin(a)*d,jy=cos(a)*d,dx=sin(n*.36)*d;
                double size=r*(.069+seed(n*23)*.108);
                s.tile(o,x+dx,y+jy,z+jx,size,size,0,alpha(-1,sin(q*PI)*.77));
            }
            o.select(0,i,t);s.tile(o,x,y,z,2.22*r,2.22*r,0,WHITE);
        }
        for(int k=0;k<2;k++){
            double u=(t-(k==0?2.54:3.45))/.403;if(u<0||u>1)continue;
            double size=.26+.94*ease(u);
            double point=k==0?.445:.75;
            int c=alpha(-1,1.-ease(u));
            o.select(6,k,t);
            s.tile(o,point,0,0,.37*size,size,-.19,c);
            o.select(8,k,t);
            s.tile(o,point,0,0,size*2.,size*1.36,.132,alpha(-1,.82*(1.-gate(u,.14,.63))));
        }
    }
    public static double radius(double t){
        return dev.eotp.core.integration.holy.ConvergenceWave.radius(t);
    }
    private static void cap(InkMesh o,Sight s,double r,double yaw,double h){
        double x=sin(yaw)*cos(h),y=sin(h),z=cos(yaw)*cos(h);
        double u=x*s.ax+y*s.ay+z*s.az,v=x*s.bx+y*s.by+z*s.bz;
        o.vertex(x*r,y*r,z*r,.5+.5*u,.5+.5*v,WHITE);
    }
    private static void belt(InkMesh o,double t,double r,int plane,double lift,double tilt,double offset,double alpha){
        o.select(5,plane,t);
        int c=alpha(-1,alpha);
        for(int i=0;i<72;i++){
            double a=i/72.,b=(i+1.)/72.;
            for(int v=0;v<4;v++){
                double f=v==1||v==2?b:a,ang=TAU*f;
                double u=v>=2?1.:0.;
                double width=plane==0?.134:.063;
                double d=r*(1.+(u-.5)*width*2.);
                double h=(.06*sin(ang*2.+t*2.2+plane)*width);
                double x=cos(ang)*d,z=sin(ang)*d;
                double y=r*(lift+h)+x*sin(tilt)+z*sin(offset);
                o.vertex(x,y,z,f,u,c);
            }
        }
    }
    public static void horizon(InkMesh o,Sight s,double t,boolean depth){
        if(t<0||t>=5.32)return;
        double r=radius(t);
        if(r>.012){
            o.select(3,0,t);
            int sectors=56,m=14;
            for(int ix=0;ix<sectors;ix++)for(int iy=0;iy<m;iy++){
                double a=TAU*ix/sectors,b=TAU*(ix+1)/sectors,h=PI*.5*iy/m,k=PI*.5*(iy+1)/m;
                cap(o,s,r,a,h);cap(o,s,r,b,h);cap(o,s,r,b,k);cap(o,s,r,a,k);
            }
            if(depth)return;
            double d=hypot(s.nx,s.nz);
            double dx=d<1.e-4?1:s.nz/d,dz=d<1.e-4?0:-s.nx/d;
            // Limb glow is a separate halo so it is visible outside the photosphere.
            o.select(7,0,t);
            double q=r/.70;
            o.vertex(-q*dx,0,-q*dz,0,.5,-1);o.vertex(q*dx,0,q*dz,1,.5,-1);
            o.vertex(q*dx,q,q*dz,1,0,-1);o.vertex(-q*dx,q,-q*dz,0,0,-1);
            double g=gate(t,.1,.51)*(1.-gate(t,3.8,4.53));
            belt(o,t,r*1.39,0,.233,.235,.134+.062*sin(t*2.),g);
            belt(o,t,r*1.24,1,.276,-.24,.161,g*.83);
            belt(o,t,r*1.53,2,.187,.162,.084,g*.79);
            for(int i=0;i<118;i++){
                int n=i*27+36;
                double u=(t*(.42+seed(n)*.52)+seed(n+8))%1;
                double a=(2.75*u+u*u*3.1)+seed(n+3)*TAU+jitter(i);
                double l=r*(.72+.935*(1.-u));
                double x=l*sin(a),z=l*cos(a),y=r*(.053+seed(n+2)*.97)*sin(u*2.14);
                double size=r*(.01+.041*seed(n+1));
                int c=alpha(-1,sin(PI*u)*g);
                o.select(2,3,t);
                s.tile(o,x,y,z,size,size,0,c);
                if(i%4==0){
                    o.select(1,3,t);
                    double u0=a-.15;
                    s.thread(o,x,y,z,l*1.031*sin(u0),y*.96,l*1.031*cos(u0),size*.22,.001,c,0xffffff);
                }
            }
        }
        if(depth)return;
        // Shallow pressure fronts lead the expanding dark core by a small margin.
        for(int j=0;j<4;j++){
            boolean tail=j==3;
            double local=t-(tail?4.44:j*.322);
            double u=local/(tail?.88:3.65);
            if(u<0||u>1)continue;
            double size=tail?6.2*(1.-pow(1.-u,2.5)):
                    (radius(min(3.2,local))*(1.205+.14*ease(u))+.23*sin(PI*u))/.687;
            int c=alpha(-1,tail?(1.-ease(u)):(1.-gate(u,.57,1.))*(.89-.202*j));
            o.select(6,j,t);
            o.disk(0,.125+j*.053,0,size,0,c);
            if(j==0||tail){
                o.select(8,0,t);
                double f=tail?1.-gate(u,.03,.38):1.-gate(local,.045,.294);
                if(f>.004)s.tile(o,0,r*.27,0,size*1.94,size*.77,.023,alpha(-1,f));
            }
        }
    }
    private static double jitter(int i){return i*2.399963; }
}
