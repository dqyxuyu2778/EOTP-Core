package dev.eotp.core.client.fx;

import static java.lang.Math.*;

/** CPU-side centre lines and silhouettes only. UV domains and the phase are shared with
 * the offline GL check. Colours are straight ARGB. Vertices always come in groups of four. */
public interface InkMesh {
    void select(int kind,int variant,double time);
    void vertex(double x,double y,double z,double u,double v,int argb);

    static double unit(double x){return max(0,min(1,x));}
    static double ease(double x){double u=unit(x);return u*u*(3.-2.*u);}
    static double gate(double x,double a,double b){return ease((x-a)/(b-a));}
    static int alpha(int color,double value){return (color&0xffffff)|((int)round(255*unit(value))<<24);}
    static double seed(int n){
        n^=n>>>16; n*=0x7feb352d; n^=n>>>15; n*=0x846ca68b; n^=n>>>16;
        return (n&0x7fffffff)/2147483648.;
    }

    default void card(double x,double y,double z,double w,double h,double roll,int c) {
        double dx=cos(roll)*w,dy=sin(roll)*w,hx=-sin(roll)*h,hy=cos(roll)*h;
        vertex(x-dx+hx,y-dy+hy,z,0,0,c);
        vertex(x+dx+hx,y+dy+hy,z,1,0,c);
        vertex(x+dx-hx,y+dy-hy,z,1,1,c);
        vertex(x-dx-hx,y-dy-hy,z,0,1,c);
    }
    default void disk(double x,double y,double z,double radius,double angle,int c) {
        double dx=cos(angle)*radius,dz=sin(angle)*radius;
        vertex(x-dx+dz,y,z-dz-dx,0,0,c);
        vertex(x+dx+dz,y,z+dz-dx,1,0,c);
        vertex(x+dx-dz,y,z+dz+dx,1,1,c);
        vertex(x-dx-dz,y,z-dz+dx,0,1,c);
    }
    /** A true circular section, including in axial views. Local axis +Y. */
    default void sleeve(double y0,double y1,double r0,double r1,int sides,int argb) {
        double x=1,z=0;
        for(int i=1;i<=sides;i++){
            double s=(i-1.)/sides,t=i/(double)sides;
            double u=cos(t*TAU),v=sin(t*TAU);
            vertex(x*r0,y0,z*r0,s,0,argb);vertex(x*r1,y1,z*r1,s,1,argb);
            vertex(u*r1,y1,v*r1,t,1,argb);vertex(u*r0,y0,v*r0,t,0,argb);
            x=u;z=v;
        }
    }
    /** Camera-tangent strip with arbitrary world-space endpoints. */
    default void strip(double x,double y,double z,double dx,double dy,double dz,
                       double bx,double by,double bz,double w0,double w1,int c0,int c1){
        vertex(x-bx*w0,y-by*w0,z-bz*w0,0,0,c0);
        vertex(dx-bx*w1,dy-by*w1,dz-bz*w1,1,0,c1);
        vertex(dx+bx*w1,dy+by*w1,dz+bz*w1,1,1,c1);
        vertex(x+bx*w0,y+by*w0,z+bz*w0,0,1,c0);
    }
    default void streak(double x,double y,double z,double dx,double dy,double dz,double w,int c){
        double r=hypot(dx-x,dy-y);
        if(r<1.e-5)return;
        strip(x,y,z,dx,dy,dz,(dy-y)/r,(x-dx)/r,0,w,w,c,c);
    }
}
