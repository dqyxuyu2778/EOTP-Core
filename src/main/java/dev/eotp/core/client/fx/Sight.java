package dev.eotp.core.client.fx;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import static java.lang.Math.*;

/** Inverse-view basis in an effect's object space. The trajectory is never billboarded,
 * only the cross section of a thin bright fillet and free sparks face the eye. */
public final class Sight {
    public final double ax,ay,az,bx,by,bz,nx,ny,nz;
    public Sight(Quaternionf eye) {
        Vector3f v=new Vector3f();
        eye.transformPositiveX(v);ax=v.x;ay=v.y;az=v.z;
        eye.transformPositiveY(v);bx=v.x;by=v.y;bz=v.z;
        eye.transformPositiveZ(v);nx=v.x;ny=v.y;nz=v.z;
    }
    public void tile(InkMesh o,double x,double y,double z,double w,double h,double roll,int c){
        double co=cos(roll),si=sin(roll);
        double xx=(ax*co+bx*si)*w,xy=(ay*co+by*si)*w,xz=(az*co+bz*si)*w;
        double yx=(bx*co-ax*si)*h,yy=(by*co-ay*si)*h,yz=(bz*co-az*si)*h;
        o.vertex(x-xx+yx,y-xy+yy,z-xz+yz,0,0,c);o.vertex(x+xx+yx,y+xy+yy,z+xz+yz,1,0,c);
        o.vertex(x+xx-yx,y+xy-yy,z+xz-yz,1,1,c);o.vertex(x-xx-yx,y-xy-yy,z-xz-yz,0,1,c);
    }
    public void thread(InkMesh o,double x,double y,double z,double ex,double ey,double ez,
                       double w0,double w1,int c0,int c1){
        double dx=ex-x,dy=ey-y,dz=ez-z;
        double ux=ny*dz-nz*dy,uy=nz*dx-nx*dz,uz=nx*dy-ny*dx;
        double k=sqrt(ux*ux+uy*uy+uz*uz);
        if(k<1.e-7)return;
        o.strip(x,y,z,ex,ey,ez,ux/k,uy/k,uz/k,w0,w1,c0,c1);
    }
    public double angle(double x,double y,double z) {return atan2(bx*x+by*y+bz*z,ax*x+ay*y+az*z);}
}
