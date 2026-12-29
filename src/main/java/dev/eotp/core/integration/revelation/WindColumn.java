package dev.eotp.core.integration.revelation;

import dev.eotp.core.client.fx.InkMesh;
import static dev.eotp.core.client.fx.InkMesh.*;
import static java.lang.Math.*;

/** A real, hollow vortex. The dragon is still a depth-writing cutout. Elements of
 * the vortex and the dragon sort at the individual fragment, not the centre of a tile. */
public final class WindColumn {
    private static final int N=64, H=18;
    private static final double[] X=new double[N+1], Z=new double[N+1];
    private static final ThreadLocal<double[]> ROWS=ThreadLocal.withInitial(()->new double[(N+1)*6]);
    static {
        for(int i=0;i<=N;i++){X[i]=cos(i*TAU/N); Z[i]=sin(i*TAU/N);}
    }
    private WindColumn(){}

    public static void draw(InkMesh out,double t,boolean cover){
        if(t<.015||t>=9.88)return;
        double fall=.16*gate(t,.26,.95)+.60*gate(t,.90,1.34)+.24*gate(t,1.36,1.72);
        double release=gate(t,8.54,9.88), bottom=36.-35.91*fall+release*4.7;
        double width=.73+.27*gate(t,0,.77);
        double[] v=ROWS.get();
        // Inner mist, unbroken pressure wall, outer detached streamers. Only the wall covers clouds.
        for(int layer=cover?1:0;layer<(cover?2:3);layer++){
            out.select(layer,0,t);
            int row=0,prev=0;
            int rows=layer==1?H:12;
            for(int j=0;j<=rows;j++){
                row=(j&1)*(N+1)*3;prev=(1-(j&1))*(N+1)*3;
                double u=(double)j/rows, y=36.+(bottom-36.)*u,h=y/36.;
                double pressure=0;
                for(int k=0;k<3;k++){
                    double age=t-.40-k*.23,q=unit(age/1.24);
                    if(age<=0||age>1.39)continue;
                    double d=(y-36.*(1-q*q))/2.1;
                    pressure+=exp(-d*d)*gate(age,0,.1)*(1-gate(age,1.22,1.39));
                }
                double radius=10.28+.7*h+3.64*h*h*h+1.2*exp(-.61*y);
                double base=radius*width*(layer==0?.74:layer==2?1.105:1.)+pressure*.87+release*2.73;
                double ax=(.93*sin(h*3.4+t*.60)-.65*sin(t*.60))*(.24+.76*h);
                double az=.53*cos(h*4.2-t*.48)*(.24+.76*h);
                for(int i=0;i<=N;i++){
                    double a=TAU*i/N;
                    double plume=.44*sin(2*a-.19*y+1.4*t)+.29*sin(3*a+.345*y-1.18*t)+.15*sin(5*a-y*.57+t*2.1);
                    double dy=.26*sin(2*a+y*.25-t*1.27)+.12*sin(4*a-.35*y-t*1.8);
                    int o=row+3*i;
                    v[o]=ax+(base+plume)*X[i];
                    v[o+1]=max(.085,y+dy*min(1,y*.37));
                    v[o+2]=az+(base+plume)*Z[i];
                }
                if(j==0)continue;
                for(int i=0;i<N;i++){
                    int i0=prev+i*3,i1=row+i*3;
                    double k=(double)i/N,l=(i+1.)/N;
                    out.vertex(v[i0],v[i0+1],v[i0+2],k,v[i0+1],-1);
                    out.vertex(v[i1],v[i1+1],v[i1+2],k,v[i1+1],-1);
                    out.vertex(v[i1+3],v[i1+4],v[i1+5],l,v[i1+4],-1);
                    out.vertex(v[i0+3],v[i0+4],v[i0+5],l,v[i0+4],-1);
                }
            }
        }
        if(cover)return;
        out.select(3,0,t);
        out.disk(0,36.03,0,17.4*width,0,-1);
        if(t>1.45){
            out.select(4,0,t);
            out.disk(0,bottom+.019,0,19,0,-1);
        }
        // Airborne frost follows the local tangent, so streaks are not stationary sparks.
        if(fall<.08)return;
        out.select(5,0,t);
        for(int i=0;i<110;i++){
            double age=(seed(i*37)+t*(.39+.29*seed(i*59)))%1.;
            double h=age*28.+.2;
            if(h<bottom)continue;
            double a=seed(i*317)*TAU+(2.7+seed(i*141)*2.8)*t-.38*h;
            double r=11.72+2.*seed(i*937)+h*h*h*.000114;
            double end=a-.012-.21*seed(i*889);
            double w=.023+.057*seed(i*43);
            int c=alpha(0xc7ffff,gate(h-bottom,0,2.)*gate(age,0,.08)*(1-gate(age,.54,1.))*(1-release));
            out.strip(cos(a)*r,h,sin(a)*r,cos(end)*r,h-.26,sin(end)*r,0,1,0,w,.05*w,c,c);
        }
    }

    /** Eight concussive wavefronts, anchored to the existing roar keys. Local +Z faces the summoner. */
    public static void roar(InkMesh out,double t){
        if(t<10.08||t>14.75)return;
        for(int k=0;k<8;k++){
            double age=(t-10.08-.51*k)/.78;
            if(age<0||age>=1)continue;
            double r=(1.-pow(1.-age,1.33))*5.1+.2;
            double dz=2.3+age*8.1;
            out.select(6,k,t);
            double x=4.91+dz*.177,y=6.38-dz*.078+.105*sin(13.*t);
            int c=alpha(0xffffff,gate(age,0,.10)*(1.-gate(age,.63,1.)));
            for(int i=0;i<4;i++){
                int u=i==1||i==2?1:0,v=i<2?0:1;
                double dx=(u*2.-1.)*r*1.44,dy=(1.-2.*v)*r*1.44;
                out.vertex(x+dx,y+dy,17.5+dz-dx*.177+dy*.078,u,v,c);
            }
        }
    }
}
