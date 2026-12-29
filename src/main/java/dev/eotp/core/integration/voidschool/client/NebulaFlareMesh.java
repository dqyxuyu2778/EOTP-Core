package dev.eotp.core.integration.voidschool.client;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import static dev.eotp.core.client.fx.InkMesh.*;
import static java.lang.Math.*;

/** Tick-domain geometry shared by the level renderer and the offline rasterizer.
 * The shot and its recorded trail are in world axes. Only the glints face the camera. */
final class NebulaFlareMesh {
    static final int LIFE = 12;
    static final P X = new P(1,0,0), Y = new P(0,1,0), Z = new P(0,0,1);
    record P(double x, double y, double z) {
        P plus(P b) { return new P(x+b.x, y+b.y, z+b.z); }
        P minus(P b) { return new P(x-b.x, y-b.y, z-b.z); }
        P mul(double s) { return new P(x*s, y*s, z*s); }
        P at(P b,double s) { return new P(x+s*b.x, y+s*b.y, z+s*b.z); }
        double dot(P b) { return x*b.x+y*b.y+z*b.z; }
        P cross(P b) { return new P(y*b.z-z*b.y, z*b.x-x*b.z, x*b.y-y*b.x); }
        double length() { return sqrt(dot(this)); }
        P unitOr(P fallback) { double n=length(); return n>1.e-7 ? mul(1/n) : fallback; }
    }
    record Face(P a,P b,P c,P d, int ca,int cb,int cc,int cd, double z) {}
    record Tint(int ink, int mist, int rim, int hot, int spark, int edge) {}
    private static final Tint ROSE = new Tint(0x431475,0xa533ff,0xf622a7,0xff82d4,0x85edff,0xffddf6);
    private static final Tint AZURE = new Tint(0x282281,0x6543ff,0x207efc,0x4fe9ff,0xffa9fa,0xdbffff);
    private static final int WHITE=0xfffcff;
    final List<Face> solid=new ArrayList<>(), vapour=new ArrayList<>();
    private P right=X,up=Y,eye=Z;
    private Tint tint;
    private boolean reduced, cameraSpace;
    private int seedKey;
    private double scale;

    void begin(P horizontal, P vertical) {
        solid.clear();
        vapour.clear();
        cameraSpace=false;
        right=horizontal.unitOr(X);
        up=vertical.unitOr(Y);
        eye=right.cross(up).unitOr(Z);
    }

    /** The handheld shot starts at eye height. Keep the camera outside all opaque geometry. */
    void beginCamera(P horizontal,P vertical) {
        begin(horizontal,vertical);
        cameraSpace=true;
    }
    private int nearEye(P p,int c) {
        double depth=-p.dot(eye);
        return depth>=1.60?c:alpha(c,(c>>>24)/255.*gate(depth,.45,1.60));
    }
    void order() { vapour.sort(Comparator.comparingDouble(Face::z)); }
    private void style(int variant, int key, boolean low) {
        tint=variant==1?AZURE:ROSE;
        scale=variant==1?1.27:1;
        seedKey=key;
        reduced=low;
    }
    private void face(P a,P b,P c,P d,int ca,int cb,int cc,int cd) {
        if(cameraSpace) {
            ca=nearEye(a,ca); cb=nearEye(b,cb); cc=nearEye(c,cc); cd=nearEye(d,cd);
        }
        if (((ca|cb|cc|cd)>>>24)==0) return;
        double z=(a.dot(eye)+b.dot(eye)+c.dot(eye)+d.dot(eye))*.25;
        vapour.add(new Face(a,b,c,d,ca,cb,cc,cd,z));
    }
    private static int blend(int a,int b,double t) {
        int c=0;
        for(int i=0;i<24;i+=8) c|=(int)round(((a>>i)&255)*(1-t)+((b>>i)&255)*t)<<i;
        return c;
    }
    private static P radial(P u,P v,double a) {return u.mul(cos(a)).at(v,sin(a));}
    private static P first(P axis) {
        return axis.cross(abs(axis.y)<.96?Y:Z).unitOr(X);
    }

    /** Soft centre fan, with a transparent perimeter that writes no depth. */
    private void halo(P o,double radius,int colour,double opacity) {
        if(radius<.002 || opacity<.004)return;
        int n=reduced?8:14;
        P prev=o.at(right,radius);
        for(int j=1;j<=n;j++) {
            P next=o.at(radial(right,up,TAU*j/n),radius);
            face(o,prev,next,o,alpha(colour,opacity),colour,colour,alpha(colour,opacity));
            prev=next;
        }
    }
    private void line(P a,P b,double wa,double wb,int ca,int cb) {
        P n=eye.cross(b.minus(a)).unitOr(up);
        face(a.at(n,-wa),b.at(n,-wb),b.at(n,wb),a.at(n,wa),ca,cb,cb,ca);
    }
    // Adjacent quads share the same end cross-section, even on a sharp steering correction.
    private P strip(P a,P b,P last,double wa,double wb,int ca,int cb) {
        P n=eye.cross(b.minus(a)).unitOr(last==null?up:last);
        if(last==null)last=n;
        if(n.dot(last)<0)n=n.mul(-1);
        face(a.at(last,-wa),b.at(n,-wb),b.at(n,wb),a.at(last,wa),ca,cb,cb,ca);
        return n;
    }
    private void glint(P o,double radius,double angle,int colour,double fade) {
        if(radius<.002 || fade<.007)return;
        int a=alpha(colour,fade);
        for(int j=0;j<4;j++) {
            P n=radial(right,up,angle+j*TAU*.25);
            P w=n.cross(eye);
            P tip=o.at(n,radius*((j&1)==0?1:.72));
            face(o.at(w,-radius*.155),tip,tip,o.at(w,radius*.155),a,alpha(colour,fade*.42),alpha(colour,fade*.42),a);
        }
    }

    /** Two poles and three to five latitude bands make an opaque, faceted core visible end-on. */
    private void nucleus(P o,P axis,P u,P v,double radius,double phase) {
        if(cameraSpace) {
            radius*=gate(-o.dot(eye),.45,1.38);
            if(radius<.002)return;
        }
        int n=reduced?6:10, bands=reduced?3:5;
        for(int j=0;j<n;j++) {
            P f0=radial(u,v,phase+j*TAU/n),f1=radial(u,v,phase+(j+1)*TAU/n);
            P a=o.at(axis,-1.48*radius),b=a;
            int prev=alpha(tint.hot,1);
            for(int k=1;k<=bands;k++) {
                double t=PI*k/bands;
                P mid=o.at(axis,-cos(t)*radius*(k*2<bands?1.48:1.08));
                P c=mid.at(f1,sin(t)*radius),d=mid.at(f0,sin(t)*radius);
                int col=alpha(k*2<bands?tint.edge:WHITE,1);
                solid.add(new Face(a,b,c,d,prev,prev,col,col,0));
                a=d;b=c;prev=col;
            }
        }
    }
    /** Distances are measured backwards along actual client samples, never velocity extrapolation. */
    static final class Trace {
        final P[] points=new P[7];
        final double[] length=new double[7];
        int size;
        double extent;
        Trace(P origin) {points[0]=origin;size=1;}
        boolean append(P point) {
            if(size>=points.length)return false;
            double d=point.minus(points[size-1]).length();
            if(!Double.isFinite(d)||d>3.25)return false;
            if(d<.001)return true;
            points[size]=point;
            extent+=d;length[size]=extent;size++;
            return extent<4.2;
        }
        P sample(double dist) {
            for(int i=1;i<size;i++) if(length[i]>=dist)
                return points[i-1].at(points[i].minus(points[i-1]),(dist-length[i-1])/(length[i]-length[i-1]));
            return points[size-1];
        }
        P forward(P fallback) {return size>1?points[0].minus(points[1]).unitOr(fallback):fallback;}
    }

    void flight(Trace path,P direction,double tick,int variant,int key,boolean low) {
        style(variant,key,low);
        P o=path.points[0],axis=path.forward(direction.unitOr(X)),u=first(axis),v=axis.cross(u);
        double phase=seed(key)*TAU+tick*.71, breath=1+.05*sin(phase*1.52);
        double size=scale*breath;
        wake(path,axis,u,v,phase,tick,1,false);
        // The light is a small corona and crossing rays over a solid, three-dimensional core.
        nucleus(o,axis,u,v,.116*size,phase);
        halo(o,.47*size,tint.mist,.49);
        halo(o.at(eye,.08*size),.33*size,tint.rim,.75);
        halo(o.at(eye,.125*size),.207*size,tint.hot,.80);
        halo(o.at(eye,.138*size),.136*size,WHITE,.96);
        glint(o.at(eye,.155*size),.336*size,.145*sin(phase*.62)+PI*.5,WHITE,.98);
        if(!reduced) glint(o.at(eye,.150*size),.21*size,phase*.23,tint.edge,.72);
        // A short discharge stays at the first observed muzzle. Never re-spawn it while moving.
        if(tick>=0 && tick<2.9 && path.extent<4.1) {
            P start=path.points[path.size-1];
            double f=unit(tick/2.9);
            arc(start,u,v,.12+.25*f,.042*(1-f),phase*.3,TAU*.86,tint.hot,.95*(1-f));
            halo(start,.3*size,tint.rim,.68*(1-f));
        }
    }

    private void wake(Trace path,P axis,P u,P v,double phase,double tick,double fade,boolean contact) {
        double length=min(path.extent,3.12*scale);
        if(length<.01 || fade<=0)return;
        int n=reduced?9:contact?14:20;
        P last=null;
        P old=path.points[0];
        double oldWidth=.146*scale;
        int c0=alpha(tint.ink,.62*fade),c1=alpha(tint.rim,.95*fade),c2=alpha(tint.edge,fade);
        for(int j=1;j<=n;j++) {
            double f=(double)j/n,d=f*length;
            P pos=path.sample(d);
            double w=scale*(.146+.036*sin(phase*1.7+16*f))*(1-f)*(.95+.18*sin(phase-34*f));
            int b0=alpha(tint.mist,.30*fade*(1-f)), b1=alpha(blend(tint.rim,tint.mist,f),.87*fade*(1-f*f));
            int b2=alpha(blend(tint.edge,tint.rim,min(1,2*f)),fade*(1-f)*(1-f));
            if(!reduced && !contact) strip(old,pos,last,oldWidth*1.85,w*1.85,c0,b0);
            strip(old,pos,last,oldWidth,w,c1,b1);
            last=strip(old,pos,last,oldWidth*.48,w*.48,c2,b2);
            old=pos;oldWidth=w;c0=b0;c1=b1;c2=b2;
        }
        // Three asymmetric sheets corkscrew around the bent spine and split into hooked tips.
        for(int arm=0;arm<(reduced?2:3);arm++) {
            double start=phase+TAU*arm/3,limit=min(length,(2.74-.51*arm)*scale);
            old=path.points[0];
            int colour=alpha(tint.edge,.92*fade);
            double half=0;last=null;
            for(int j=1;j<=n;j++) {
                double f=(double)j/n,d=f*limit;
                double turn=start+4.8*f+1.25*sin(4.3*f+.37*phase+arm);
                double radius=scale*pow(sin(PI*pow(f,.63)),.67)*(.238+.05*sin(10*f+start));
                P pos=path.sample(d).at(radial(u,v,turn),radius);
                double width=scale*(.037+.021*sin(17*f+phase))*(1-f)*min(1,8*f);
                double opacity=fade*(1-f*f);
                int col=alpha(blend(arm==2?tint.spark:tint.hot,tint.rim,f),opacity);
                if(!reduced && !contact) strip(old,pos,last,half*2.4,width*2.4,alpha(tint.rim,opacity*.4),alpha(tint.mist,opacity*.36));
                last=strip(old,pos,last,half,width,colour,col);
                old=pos;colour=col;half=width;
            }
        }
        // Seed each glint by emission index, so a long or repeated frame neither emits nor skips geometry.
        for(int j=0;j<(reduced?5:20);j++) {
            double a=tick*.315+seed(seedKey+71*j);
            int token=seedKey+173*j+973*(int)floor(a);
            double age=a-floor(a),d=age*3.12*scale;
            if(d>length)continue;
            double angle=seed(token+13)*TAU;
            P pos=path.sample(d).at(radial(u,v,angle),scale*(.11+.3*age)*(.5+seed(token+27)));
            double power=sin(age*PI)*fade;
            double w=(.016+.052*seed(token+49))*power*scale;
            int colour=j%4==1?tint.spark:j%4==2?tint.hot:tint.edge;
            if(j%3==0 && !reduced)glint(pos,w*1.38,angle+age,colour,power);
            else line(pos.at(axis,-2*w),pos.at(axis,w),0,w*.47,alpha(tint.mist,.4*power),alpha(colour,power));
        }
    }

    private void arc(P centre,P u,P v,double radius,double w,double angle,double span,int rgb,double opacity) {
        int n=reduced?11:24;
        P prev=centre.at(radial(u,v,angle),radius);
        double half=0;int prevC=rgb;P last=null;
        for(int j=1;j<=n;j++) {
            double f=(double)j/n,k=sin(PI*f);
            P b=centre.at(radial(u,v,angle+span*f),radius);
            int c=alpha(rgb,opacity*k);
            last=strip(prev,b,last,half,w*k,prevC,c);
            prev=b;half=w*k;prevC=c;
        }
    }

    void burst(Trace path,P direction,double flightAge,double tick,int variant,int key,boolean low) {
        if(tick<0 || tick>=LIFE)return;
        style(variant,key,low);
        P centre=path.points[0], axis=path.forward(direction.unitOr(X)),u=first(axis),v=axis.cross(u);
        double t=tick/LIFE,open=1-pow(1-t,3),fade=(1-t*t)*(1-.925*t),hot=1-gate(tick,.8,5.4);
        double phase=seed(key)*TAU;
        if(tick<3.9)wake(path,axis,u,v,phase+.71*flightAge,flightAge,1-ease(tick/3.9),true);
        if(hot>.015) {
            nucleus(centre,axis,u,v,scale*hot*(.12+.11*sin(PI*min(1,tick/4))),phase);
            halo(centre,.93*scale*hot,tint.rim,.72*hot);
            halo(centre.at(eye,.18),.45*scale*hot,tint.hot,.92*hot);
            glint(centre.at(eye,.24),(.33+.58*min(1,tick))*scale*hot,PI*.5,WHITE,hot);
        }
        double r=(.18+1.16*open)*(variant==1?1.12:1);
        for(int i=0;i<3;i++) {
            double base=i*TAU/3+phase+tick*.052;
            arc(centre,u,v,r,.042*fade,base,1.82,i==0?tint.edge:tint.hot,fade);
            if(!reduced)arc(centre,right,up,r*.78,.026*fade,base-.18,1.26,tint.rim,.79*fade);
        }
        // Distributed directions, deterministic radial drag and a short ballistic fall.
        int count=reduced?10:26;
        for(int i=0;i<count;i++) {
            double h=2*(i+.5)/count-1;
            P ray=radial(u,v,phase+i*2.39996323).mul(sqrt(1-h*h)).at(axis,h);
            double distance=(.59+.95*seed(key+73*i))*open*scale;
            P p=centre.at(ray,distance).at(Y,-.37*t*t);
            double w=(.024+.043*seed(key+31*i))*scale*fade;
            P q=p.at(ray,-(.04+.30*(1-t))*min(1,distance*2));
            int colour=i%6==0?tint.spark:i%3==0?tint.hot:tint.edge;
            if(!reduced) line(q,p,w*.7,w*1.7,alpha(tint.mist,0),alpha(tint.rim,.66*fade));
            line(q,p,0,w*.57,alpha(tint.rim,.24*fade),alpha(colour,.93*fade));
            if((i&1)==0)glint(p,w*1.42,i+.17*tick,colour,fade);
        }
    }
}
