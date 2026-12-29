package dev.eotp.core.client.fx;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import static java.lang.Math.*;
import static dev.eotp.core.client.fx.InkMesh.*;

/** Spinning twin-lipped bands with soft eye tracery. The main material wraps around
 * a real cylinder. Radial bevels remain visible from above and below. */
public final class TrinityBand {
    private TrinityBand(){}
    private static final double[] R={12.738,11.716,10.803}, H={.551,.502,.469};
    private static final double[] SPEED={4,-6,3}, ROLL={-8,5,12}, PITCH={8,-12,7};
    public static void halo(InkMesh o,double seconds){
        for(int i=0;i<3;i++) {
            Quaternionf q=new Quaternionf().rotationZ((float)toRadians(ROLL[i])).rotateX((float)toRadians(PITCH[i]))
                    .rotateY((float)(TAU*SPEED[i]*seconds/28.8));
            band(o,0,(i-1)*.38,0,q,i,R[i],H[i],seconds,1.);
        }
    }
    public static void band(InkMesh o,double x,double y,double z,Quaternionf q,int i,double r,double h,double time,double alpha){
        Vector3f a=q.transformPositiveX(new Vector3f()),b=q.transformPositiveZ(new Vector3f()),v=q.transformPositiveY(new Vector3f());
        int segments=r>16?112:80;
        int c=alpha(-1,alpha);
        o.select(17,i,time);
        // Section with a flat luminous ribbon and two narrow sloping lips.
        for(int k=0;k<segments;k++){
            double t=k/(double)segments,u=(k+1.)/segments;
            double cos0=cos(t*TAU),sin0=sin(t*TAU),cos1=cos(u*TAU),sin1=sin(u*TAU);
            double ax=a.x*cos0+b.x*sin0,ay=a.y*cos0+b.y*sin0,az=a.z*cos0+b.z*sin0;
            double bx=a.x*cos1+b.x*sin1,by=a.y*cos1+b.y*sin1,bz=a.z*cos1+b.z*sin1;
            double d=h*2.36;
            o.vertex(x+ax*r-v.x*d,y+ay*r-v.y*d,z+az*r-v.z*d,t,1,c);
            o.vertex(x+ax*r+v.x*d,y+ay*r+v.y*d,z+az*r+v.z*d,t,0,c);
            o.vertex(x+bx*r+v.x*d,y+by*r+v.y*d,z+bz*r+v.z*d,u,0,c);
            o.vertex(x+bx*r-v.x*d,y+by*r-v.y*d,z+bz*r-v.z*d,u,1,c);
        }
        o.select(18,i,time);
        for(int k=0;k<segments;k++){
            double t=k/(double)segments,u=(k+1.)/segments;
            double cos0=cos(t*TAU),sin0=sin(t*TAU),cos1=cos(u*TAU),sin1=sin(u*TAU);
            double ax=a.x*cos0+b.x*sin0,ay=a.y*cos0+b.y*sin0,az=a.z*cos0+b.z*sin0;
            double bx=a.x*cos1+b.x*sin1,by=a.y*cos1+b.y*sin1,bz=a.z*cos1+b.z*sin1;
            for(int sign=-1;sign<=1;sign+=2){
                double d=sign*h*.88;
                double ri=r-h*.532,ro=r+h*.202;
                double xi=x+v.x*d,yi=y+v.y*d,zi=z+v.z*d;
                o.vertex(xi+ax*ri,yi+ay*ri,zi+az*ri,t,0,c);o.vertex(xi+ax*ro,yi+ay*ro,zi+az*ro,t,1,c);
                o.vertex(xi+bx*ro,yi+by*ro,zi+bz*ro,u,1,c);o.vertex(xi+bx*ri,yi+by*ri,zi+bz*ri,u,0,c);
            }
        }
    }
}
