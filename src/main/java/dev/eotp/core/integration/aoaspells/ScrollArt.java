package dev.eotp.core.integration.aoaspells;

import static java.lang.Math.*;

/** Poses in blocks, age in ticks. The offline viewport and Minecraft submit these same quads. */
final class ScrollArt {
    record V(double x,double y,double z){
        V plus(V v){return new V(x+v.x,y+v.y,z+v.z);}
        V plus(double a,double b,double c){return new V(x+a,y+b,z+c);}
        V sub(V v){return new V(x-v.x,y-v.y,z-v.z);}
        V mul(double f){return new V(x*f,y*f,z*f);}
        V go(V v,double f){return new V(x+v.x*f,y+v.y*f,z+v.z*f);}
        V up(double f){return new V(x,y+f,z);}
        V to(V v,double t){return new V(x+(v.x-x)*t,y+(v.y-y)*t,z+(v.z-z)*t);}
        V cross(V v){return new V(y*v.z-z*v.y,z*v.x-x*v.z,x*v.y-y*v.x);}
        double dot(V v){return x*v.x+y*v.y+z*v.z;}
        double sq(){return x*x+y*y+z*z;}
        double length(){return sqrt(sq());}
        V unit(V fallback){double l=length();return l>1e-7?mul(1/l):fallback;}
        V side(){return cross(abs(y)<.96?Y:Z).unit(X);}
    }
    @FunctionalInterface interface Sink{
        void put(V a,V b,V c,V d,int rgb,int alpha,int mode,int p1,int p2,int p3);
    }
    static final V X=new V(1,0,0),Y=new V(0,1,0),Z=new V(0,0,1),ZERO=new V(0,0,0);
    static final int WHITE=0xfffcf6, DARK=0x150f24;
    // Source, target, ground, detonation, and the native four-tick Haunter pulse.
    static final int CAST=0, ENTITY=1, FLOOR=2, BURST=3, PULSE=4;
    static final int MAX_QUADS=12288;
    final Sink sink;
    final V eye,right,up,toward;
    private int time;
    int count;
    ScrollArt(Sink sink,V eye,V right,V up) {
        this.sink=sink;this.eye=eye;this.right=right;this.up=up;
        this.toward=right.cross(up).unit(Z);
    }
    void clock(double ticks){time=((int)round(max(0,ticks)*3.6)&1023)<<6;}
    static int fp(double v){return Float.floatToFloat16((float)v)&65535;}
    void quad(V a,V b,V c,V d,int rgb,double alpha,int mode,double x,double y,double z){
        if(count>=MAX_QUADS || alpha<=.006)return;
        count++;
        sink.put(a,b,c,d,rgb,(int)round(clamp(alpha)*255),mode|time,fp(x),fp(y),fp(z));
    }
    static double clamp(double f){return max(0.,min(1.,f));}
    static double ease(double f){f=clamp(f);return f*f*(3.-2.*f);}
    static double out(double f){return 1.-pow(1.-clamp(f),3);}
    static double frac(double f){return f-floor(f);}
    static double rng(int i){
        int a=i*0x756db79f+0x94d049bb;
        a=(a^(a>>>16))*0x7feb352d;
        a=(a^(a>>>15))*0x846ca68b;
        return ((a^(a>>>16))&0x7fffffff)/2147483648.;
    }
    static int mix(int a,int b,double f){
        int q=(int)round(clamp(f)*256),p=256-q;
        return (((a&0xff00ff)*p+(b&0xff00ff)*q)&0xff00ff00 |
                ((a&0xff00)*p+(b&0xff00)*q)&0xff0000)>>>8;
    }
    static V turn(V a,V b,double t){return a.mul(cos(t)).go(b,sin(t));}
    static V radial(double t){return new V(cos(t),0,sin(t));}
    void plate(V o,V r,V u,int col,double a,int mat,double x,double y,double z){
        V lo=o.sub(u),hi=o.plus(u);
        quad(lo.sub(r),lo.plus(r),hi.plus(r),hi.sub(r),col,a,mat,x,y,z);
    }
    void card(V o,double w,double h,double angle,int col,double a,int mat,double x,double y,double z){
        if(a<=.006 || w<=.0005 || h<=.0005)return;
        plate(o,turn(right,up,angle).mul(w),turn(up,right,-angle).mul(h),col,a,mat,x,y,z);
    }
    void sprite(V o,double r,int col,double a,int mat){
        card(o,r,r,0,col,a,mat,0,0,0);
    }
    void glow(V o,double r,int col,double a){
        card(o,r,r,0,col,a,1,4.8,0,0);
    }
    void star(V o,double w,double h,double angle,int col,double a){
        card(o.go(toward,.0075),w,h,angle,col,a,2,1.9,.94,0);
    }
    void orb(V o,double r,int col,int hot,double a,double t){
        glow(o,2.85*r,col,a*.47);
        card(o,r,r,0,col,a,30,t,.62,1);
        glow(o.go(toward,r*.024),r*.81,hot,a*.71);
        star(o.go(toward,r*.035),r*1.26,r*.84,t*.28,hot,a*.85);
    }
    void fog(V o,double r,int col,double a,double seed){
        card(o,r*1.2,r,.17*seed,col,a,7,seed,seed*.47,.14);
    }
    void flat(V o,double r,int col,double a,double rot,int mat,double x,double y,double z){
        plate(o,radial(rot).mul(r),radial(rot+PI*.5).mul(r),col,a,mat,x,y,z);
    }
    void tide(V o,double r,int col,double a,double rot,double width,double teeth){
        flat(o,r,col,a,rot,3,rot,width,teeth);
    }
    void wave(V o,double r,double h,int col,double a,double t,int n){
        for(int i=0;i<n;i++){
            V p=o.go(radial(i*TAU/n),r),q=o.go(radial((i+1)*TAU/n),r);
            quad(p,q,q.up(h*(.94+.12*sin(t*3+(i+1)*TAU*3/n))),p.up(h*(.94+.12*sin(t*3+i*TAU*3/n))),col,a,14,t,0,0);
        }
    }
    void strip(V a,V b,double w1,double w2,int col,double alpha,int style,double phase,double noise,double heat){
        if(alpha<=.006)return;
        V d=b.sub(a);
        if(d.sq()<1.e-12)return;
        V edge=d.cross(eye.sub(a)).unit(right);
        V u=edge.mul(w1),v=edge.mul(w2);
        quad(a.sub(u),b.sub(v),b.plus(v),a.plus(u),col,alpha,style,phase,noise,heat);
    }
    void beam(V a,V b,double w,int col,double alpha){
        strip(a,b,w,w,col,alpha,6,0,.07,.02);
    }
    void ray(V a,V b,double w,int col,double alpha){
        strip(a,b,w*.94,w*.095,col,alpha,15,0,.3,.43);
    }
    void arc(V center,V e,V v,double t,double sweep,double w,int col,double alpha,int steps){
        if(alpha<.006)return;
        V from=center.plus(turn(e,v,t));
        for(int i=1;i<=steps;i++){
            double j=(double)i/steps;
            V to=center.plus(turn(e,v,t+j*sweep));
            strip(from,to,w*(.1+.95*j),w*(.22+.92*j),col,alpha*(.38+.62*j),6,j,.09,.13);
            from=to;
        }
    }
    void crystal(V p,V dir,double length,double radius,int ca,int cb,double alpha,double rot,int sides){
        V d=dir.unit(Y),e=d.side(),h=e.cross(d);
        V tip=p.go(d,length*.68),base=p.go(d,-length*.32);
        V prev=p.go(turn(e,h,rot),radius);
        for(int i=1;i<=sides;i++){
            double a=rot+i*TAU/sides;
            V point=p.go(turn(e,h,a),radius);
            int c=mix(ca,cb,.53+.44*cos(a+1.2));
            quad(prev,point,tip,tip,c,alpha,11,0,0,0);
            quad(point,prev,base,base,mix(c,DARK,.34),alpha,11,0,0,0);
            prev=point;
        }
    }
    void burst(V p,double size,double u,double fade,int c,int b,int seed,int n){
        if(fade<=.006)return;
        for(int i=0;i<n;i++){
            int id=seed+i*17;
            double t=clamp(u*(.91+rng(id)*.57));
            double f=fade*(1.-ease((t-.45)/.55));
            if(f<.01)continue;
            double a=2.39996*i+seed*.43;
            double end=(.33+rng(id+1)*.78)*size;
            V v=radial(a).up((rng(id+2)-.27)*1.65).unit(Y);
            V q=p.go(v,end*out(t)).up(-.43*size*t*t);
            int col=(i%3==0?b:c);
            strip(q.go(v,-end*(.245-.17*t)),q,size*.013,size*.029,col,f,15,a,.27,.32);
            if((i&1)==0)star(q,.071*size,.101*size,t*4,col,f);
        }
    }
    void gate(ScrollStyle style,V p,V axis,V vertical,double ticks){
        clock(ticks);
        double u=clamp(ticks/4.4),fade=1.-ease(u);
        if(fade<.01)return;
        double r=.107+.096*out(u);
        glow(p.go(toward,-.007),.34,style.color,.71*fade);
        plate(p,axis.mul(r),vertical.mul(r),style.color,fade,20,6,u*1.11,0);
        plate(p,axis.mul(r*.77),vertical.mul(r*.77),style.accent,fade,3,-u*3,.071,4);
        star(p,.252*(1.-u*.33),.195,.22+u*.84,mix(style.accent,WHITE,.35),fade);
    }
}
