package dev.eotp.core.integration.voidschool;

import static java.lang.Math.*;

/** Realtime void slash geometry. The palette, contour, motion and breakup are authored per dimension.
 * X/Y/Z in Blockbench units, local view. At the arsenal call site XY maps to X/-Z.
 * No camera state or random frame draws are shared between hits.
 */
final class VoidPrismField {
    static final int HARD=0, VEIL=1, LIGHT=2;
    // Ink, fast brush, opal, spray, smoke, flare, aura, star, bubble and fine shimmer.
    static final int INK=0, SILK=1, GEM=2, RIP=3, FOG=4, LAMP=5, AURA=6, STAR=7, WET=8, FILM=9, DUST=10;
    static final int W=0xfffbf2, NIGHT=0x080a1b;
    static final double TAU=2*PI;
    interface Sink {
        void put(int pass,double x,double y,double z,int argb,double u,double v);
    }
    record P(double x,double y,double z) {
        P add(P a){return new P(x+a.x,y+a.y,z+a.z);}
        P add(P a,double s){return new P(x+a.x*s,y+a.y*s,z+a.z*s);}
        P sub(P a){return new P(x-a.x,y-a.y,z-a.z);}
        P at(P b,double f){return add(b.sub(this),f);}
        P times(double k){return new P(x*k,y*k,z*k);}
        double len(){return sqrt(x*x+y*y+z*z);}
        P norm(){return times(1/max(len(),1e-10));}
        double dot(P b){return x*b.x+y*b.y+z*b.z;}
        P cross(P b){return new P(y*b.z-z*b.y,z*b.x-x*b.z,x*b.y-y*b.x);}
    }
    static final P Z=new P(0,0,1);
    record Basis(P p,P t,P n,P b,double a) {
        P v(double x,double y,double z) {
            return new P(p.x+x*t.x+y*n.x+z*b.x,p.y+x*t.y+y*n.y+z*b.y,p.z+x*t.z+y*n.z+z*b.z);
        }
        Basis move(double x,double y,double z){return new Basis(v(x,y,z),t,n,b,a);}
        Basis spin(double ang){
            double c=cos(ang),s=sin(ang);
            return new Basis(p,t.times(c).add(n,s),n.times(c).add(t,-s),b,a);
        }
        Basis fade(double f){return new Basis(p,t,n,b,a*f);}
    }
    record Strip(P l,P r,int c,double a){}
    interface Stroke {Strip sample(double x);}
    interface Curve {P point(double x);}
    interface Fn {double f(double u);}
    static final int[][] PALETTE={
        {0x42c4ec,0xffbd38,0xfff9cf,0xf4a62c,0x183677},
        {0x169fff,0xffc43f,0xbcfbff,0xefab39,0x19317a},
        {0x11dbea,0xff6964,0xcafff7,0x028396,0x113858},
        {0xff72b8,0xcbdafe,0xfff5fb,0xb7629b,0x421640},
        {0x9567cc,0xf2e7f9,0xe6ddff,0x615474,0x493452},
        {0x9837fa,0xf69742,0xf4cfff,0xcb7133,0x391f31},
        {0xff4533,0xffb652,0xfff1ce,0xbd6c38,0x59272b},
        {0x72eb9b,0xbddac4,0xe3ffd6,0x698b77,0x45554c},
        {0xf02e40,0x921334,0xfff0d9,0x851733,0x380f21},
        {0xff9342,0xe54523,0xfff9a7,0xb52e21,0x61242b},
        {0xff3555,0x39e8ac,0xfff0db,0xce5d52,0x6f332a},
        {0x3083ff,0xfe3940,0xffe385,0xf3a43b,0x0c467d},
        {0x58fc50,0xc8fccc,0xf5ffd0,0x388944,0x154236},
        {0x22def3,0xde46ff,0xdffeff,0x5486ef,0x20336b},
        {0xff641a,0x7e8ca1,0xfff089,0x6c7283,0x372436},
        {0x12c9e9,0xff347d,0xfff2fb,0x469c4e,0x235433},
        {0x51f9da,0xff77c8,0xe2fff6,0xdaac5d,0x18445c},
        {0xffb32b,0x70879c,0xfff4bb,0xd9891b,0x333546},
        {0xffa11c,0xd93d17,0xffe49e,0xac3920,0x692d29},
        {0x507cff,0xcd43fc,0xd5fbff,0xb28d84,0x5b426a},
        {0xd89051,0xffeeaf,0xfff8df,0xa8795e,0x37243a},
        {0xa9e85e,0xffe6c4,0xf7ffd2,0xd5b694,0x5e5143},
        {0xb7f644,0xff4049,0xf6ffa6,0x81865b,0x3d4b3e}
    };
    static final int[] CRYSTALS={0xff3559,0xffd836,0x49fa75,0x1bdcfe,0xc542ff};
    final int id,A,B,C,D,Q;
    final double t,head,tail,age,scatter,k;
    final float[] path,normals,opacity;
    final Sink sink;
    final Basis[] cache=new Basis[97];
    static int accent(int realm){return PALETTE[realm][0];}
    final RuneTwinProfile guide;
    final boolean hot;
    final int hit;
    final double length;
    static void arsenal(int id,double phase,Sink out) {
        if (id<0 || id>=PALETTE.length || !(phase>0 && phase<1))return;
        new VoidPrismField(id,phase,out,null,null,null,1,null,-1,true).run();
    }
    static void twin(int id,double exposure,Sink out,float[] xyz,float[] normals,float[] alpha,double halfWidth,
                     int frame,int hit,boolean left) {
        if (id<0||id>=PALETTE.length||halfWidth<=0||alpha.length<2)return;
        var guide=RuneTwinProfile.get(frame,hit,left);
        new VoidPrismField(id,.125+.859*sat(exposure),out,xyz,normals,alpha,
            max(.47,min(1.37,halfWidth/13.6)),guide,hit,left==((hit&1)==1)).run();
    }
    private VoidPrismField(int id,double phase,Sink out,float[] path,float[] normals,float[] opacity,double scale,
                           RuneTwinProfile guide,int hit,boolean primary){
        this.id=id;this.t=phase;this.path=path;this.normals=normals;this.opacity=opacity;this.sink=out;k=scale;
        this.guide=guide;this.hit=hit;hot=guide==null?primary:guide.white;
        A=PALETTE[id][0];B=PALETTE[id][1];C=PALETTE[id][2];D=PALETTE[id][3];Q=PALETTE[id][4];
        age=smooth(.08,.93,t);scatter=smooth(.28,.96,t);
        head=path==null?bladeFront(t):1.07;
        tail=path==null?-0.065+1.065*smooth(.427,.984,t):-.07;
        double span=0;
        if(path!=null)for(int i=0;i<opacity.length-1;i++)span+=read(path,i).sub(read(path,i+1)).len();
        length=path==null?105.:max(20,span);
    }
    private static double bladeFront(double t){
        // Normalised progress of the unmodified arsenal weapon, including the anticipatory pause.
        double[] times={5,5.7,6.4,7,7.3,7.7,8.4,9.1,10};
        double[] angle={-126,-115,-80,-28,0,42,94,124,132};
        double frame=4+9*t;
        for(int i=1;i<times.length;i++)if(frame<=times[i]){
            double a=(frame-times[i-1])/(times[i]-times[i-1]);
            return (126+angle[i-1]+(angle[i]-angle[i-1])*a)/258.;
        }
        return 1.025;
    }
    static double sat(double x){return max(0,min(x,1));}
    static double smooth(double l,double h,double x){double f=sat((x-l)/(h-l));return f*f*(3-2*f);}
    static double bell(double u){return max(0,sin(PI*sat(u)));}
    static double fract(double x){return x-floor(x);}
    static double seed(int i){int n=i*0x5bd1e995+0x9e3779b9;n=(n^(n>>>16))*0x7feb352d;n=(n^(n>>>15))*0x846ca68b;return ((n^(n>>>16))&0xffffff)/16777216.;}
    double r(int i){return seed(id*3401+i);}
    static int mix(int a,int b,double u){
        int n=(int)(256*sat(u)),m=256-n;
        return ((((a&0xff00ff)*m+(b&0xff00ff)*n)>>>8)&0xff00ff)|((((a&0xff00)*m+(b&0xff00)*n)>>>8)&0xff00);
    }
    static P read(float[] a,int i){return new P(a[i*3],a[i*3+1],a[i*3+2]);}
    double shell(double u){return smooth(tail,tail+.055,u)*smooth(head,head-.055,u);}
    double taper(double u){return pow(bell(u),.57);}
    static double sample(float[] values,double u) {
        double p=sat(u)*(values.length-1);int i=min(values.length-2,(int)p);
        return values[i]+(values[i+1]-values[i])*(p-i);
    }
    double pathAlpha(double u){
        if(path==null)return smooth(tail-.015,tail+.125,u)*smooth(head+.013,head-.05,u)
            *smooth(.104,.222,t)*smooth(.99,.646,t);
        double a=sample(opacity,u);
        double alpha=guide==null?a:min(a*1.36,.4*a+.87*sample(guide.light,u));
        return guide==null?sat(alpha)*smooth(.98,.785,t):sat(a*(.931+.155*sample(guide.light,u)));
    }
    P center(double u){
        double a=toRadians(-126+u*258),r=23.55+.33*sin(5*u);
        return new P(r*sin(a),-r*cos(a),.39*sin(a*2));
    }
    Basis at(double u){
        u=sat(u);
        int idx=(int)round(u*96);
        boolean fixed=abs(idx-u*96)<1e-7;
        if(fixed && cache[idx]!=null)return cache[idx];
        P p,axis,n,b;
        if(path==null) {
            p=center(u);axis=center(u+.0004).sub(center(u-.0004)).norm();
            n=axis.cross(Z).norm();b=n.cross(axis).norm();
        } else {
            double d=u*(opacity.length-1);
            int i=min(opacity.length-2,(int)d);
            p=read(path,i).at(read(path,i+1),d-i);
            axis=read(path,min(opacity.length-1,i+2)).sub(read(path,max(0,i-1))).norm();
            n=read(normals,i).at(read(normals,i+1),d-i).norm();
            if(guide!=null)p=p.add(n,sample(guide.offset,u)*.81);
            b=n.cross(axis).norm();
            if(b.len()<.2)b=Z;
            else if(b.z<0)b=b.times(-1);
        }
        var f=new Basis(p,axis.times(k),n.times(k),b.times(k),pathAlpha(u));
        if(fixed)cache[idx]=f;
        return f;
    }
    void send(int pass,int tag,P v,int rgb,double alpha,double u,double y) {
        int a=(int)(sat(alpha)*255+.5);
        sink.put(pass,v.x,v.y,v.z,(a<<24)|rgb,u,2*tag+y);
    }
    void quad(int pass,int tag,P a,P b,P c,P d,int ca,int cb,int cc,int cd,double f,double g,double u,double v) {
        if(max(f,g)<.007)return;
        if(pass==HARD&&max(f,g)<.39)pass=VEIL;
        send(pass,tag,a,ca,f,u,0);send(pass,tag,b,cb,f,u,1);send(pass,tag,c,cc,g,v,1);send(pass,tag,d,cd,g,v,0);
    }
    void solid(P a,P b,P c,P d,int color,double alpha){
        quad(HARD,INK,a,b,c,d,color,color,color,color,alpha,alpha,0,1);
    }
    void stream(int pass,int material,int n,double l,double h,Stroke fn) {
        Strip a=fn.sample(l);
        for(int i=1;i<=n;i++){
            double u=(double)i/n;
            Strip b=fn.sample(l+(h-l)*u);
            double rate=material==SILK || material==RIP || material==FILM ? -t*.84:0;
            quad(pass,material,a.l,a.r,b.r,b.l,a.c,a.c,b.c,b.c,a.a,b.a,u-1./n+rate,u+rate);
            a=b;
        }
    }
    void bar(P a,P b,P side,double ra,double rb,int col,int end,double alpha){
        quad(HARD,INK,a.add(side,-ra),a.add(side,ra),b.add(side,rb),b.add(side,-rb),col,col,end,end,alpha,alpha,0,1);
    }
    void box(Basis f,double rx,double ry,int c){
        solid(f.v(-rx,-ry,0),f.v(-rx,ry,0),f.v(rx,ry,0),f.v(rx,-ry,0),c,f.a);
    }
    void disk(Basis f,double rx,double ry,int c,int n) {
        P a=f.v(rx,0,0);
        for(int i=1;i<=n;i++){
            double q=TAU*i/n;P b=f.v(rx*cos(q),ry*sin(q),0);
            solid(f.p,a,b,f.p,c,f.a);a=b;
        }
    }
    void sprite(Basis f,double rx,double ry,int pass,int tag,int col,double opacity) {
        quad(pass,tag,f.v(-rx,-ry,0),f.v(-rx,ry,0),f.v(rx,ry,0),f.v(rx,-ry,0),
            col,col,col,col,opacity*f.a,opacity*f.a,0,1);
    }
    void lamp(Basis f,double s,int color,double power){sprite(f.move(0,0,.06),s,s,LIGHT,LAMP,color,power);}
    void spark(Basis f,double s,int color,double pw){
        if(s<=.02||f.a*pw<.006)return;
        lamp(f,s*1.57,color,pw*.67);
        sprite(f.move(0,0,.105),s*.88,s*1.24,LIGHT,STAR,mix(color,W,.62),pw);
    }
    void ring(Basis f,double x,double y,double w,double s,double span,int c,int end,int count) {
        stream(HARD,SILK,count,0,1,u->{
            double q=s+span*u,xx=cos(q),yy=sin(q),b=w*(abs(span)<6.27?pow(bell(u),.42):1);
            return new Strip(f.v((x-b)*xx,(y-b)*yy,0),f.v((x+b)*xx,(y+b)*yy,0),mix(c,end,u),f.a);
        });
    }
    void curl(Basis f,Curve fn,double w,int start,int end,int tag,int n) {
        stream(tag==AURA?LIGHT:HARD,tag,n,0,1,u->{
            P p=fn.point(u);
            P b=fn.point(min(1,u+.006)).sub(fn.point(max(0,u-.006))).cross(f.b).norm().times(w*k*pow(bell(u),.57));
            return new Strip(p.add(b),p.sub(b),mix(start,end,u),f.a);
        });
    }
    void dart(Basis f,double x,double y,int color,int bright){
        var a=f.v(-x*.42,0,0);var l=f.v(0,-y,0);var end=f.v(x,0,.12);var h=f.v(0,y,0);
        var ridge=f.v(.02,0,min(.7,y));
        solid(a,l,end,ridge,color,f.a);
        solid(a,ridge,end,h,bright,f.a);
    }

    private double taperFront(double u){
        double h=path==null?max(.004,head):1.;
        double l=path==null?max(0.,tail):0.;
        double f=sat((u-l)/max(.004,h-l));
        if(path==null)return pow(max(.0,1.-f),.23)*pow(max(0.,f),1.14)*2.27;
        return guide==null?pow(smooth(.0,.127,f)*smooth(1.,.899,f),.52):pow(smooth(0,.035,f)*smooth(1.,.963,f),.44);
    }
    double width(double u) {
        double a=guide==null?(path==null?3.65:2.71):sample(guide.half,u)/k;
        double cross=guide==null?1.:.96+.065*cos(8*u+2*t);
        return a*taperFront(u)*cross;
    }
    double y(double u){return width(u)*(.06+.067*cos(7*u-1.83*t));}
    private int ember(double u) {
        double s=.5-.5*cos(PI*(u-.6*t)*2);
        if(id==13)return CRYSTALS[min(4,(int)(u*5.))];
        if(id==10||id==11)return mix(A,B,smooth(.28,.72,.5+.5*sin(17*u-4*t)));
        return mix(A,B,(id==8?.118:.15)*s);
    }
    private int flash(double u){
        return mix(ember(u),C,hot?.94:.195);
    }
    private void veil(int mat,int color,double start,double end,double offset,double thick,double depth,double alpha,Fn wave){
        stream(mat==AURA?LIGHT:VEIL,mat,max(8,(int)(64*(end-start))),start,end,u->{
            Basis f=at(u);double s=(u-start)/(end-start),w=width(u),b=bell(s);
            double x=y(u)+w*offset+wave.f(u)*b,d=(thick*(w+.73)*pow(b,.41));
            return new Strip(f.v(0,x-d,depth),f.v(0,x+d,depth),color,f.a*alpha);
        });
    }
    private void edgeFill(double lo,double hi,double depth,int band) {
        stream(HARD,band==0?11+id:band==1?SILK:INK,96,0,1,u->{
            var f=at(u);
            double w=width(u),light=guide==null?1:sample(guide.light,u),c=y(u);
            double s=(.5+.5*sin(PI*2*(u*.95-age*.25)));
            double l=(lo+(band==1?.07*cos(12*u):0))*w;
            double h=(hi+(band==1?.15*sin(6*u-3*t):0))*w;
            double span=band==0?1:band==1?.5+.5*s:1;
            h=l+(h-l)*span;
            int color=switch(band){
                case 0->mix(ember(u),hot?C:W,hot?.465+.133*s:.016);
                case 1->mix(flash(u),W,hot?.68:.035);
                default->mix(A,W,hot?.84:.45);
            };
            double strength=band==0?1.:band==1?(hot?1:.41):.74;
            double a=f.a*(.89+.29*light)*strength;
            if(guide!=null&&!hot)a*=.84+.16*light;
            return new Strip(f.v(0,c+l,depth),f.v(0,c+h,depth),color,a);
        });
    }
    void run(){
        if(path==null&&head<=.01)return;
        // Outer rim and white belly form one continuous edge. The other hand stays more chromatic.
        veil(AURA,A,0,1,.1,2.63,-.22,hot?.47:.26,q->0);
        veil(RIP,mix(A,NIGHT,.32),0,1,-.37,1.39,-.43,.55,q->0);
        edgeFill(-1.07,1.03,.01,0);
        edgeFill(-.75,.72,.115,1);
        edgeFill(.82,.991,.18,2);
        // The pen fringe leans along the local tangent. No billboards are attached to the camera.
        comb();
        recoil();
        lifts();
        accent();
        dust();
    }
    void comb(){
        int teeth=min(30,max(10,(int)(length/(4.23*k))));
        int dark=mix(A,NIGHT,id==8?.86:hot?.54:.73);
        for(int j=0;j<teeth;j++){
            double v=(j+.46)/teeth,u=.038+.93*v;
            var f=at(u);
            if(f.a<.055)continue;
            double w=width(u), density=smooth(.01,.20,u)*smooth(.99,.81,u);
            double dx=min(2.67,length/k/teeth*.59)*(.80+.31*r(167+j));
            if(w<.18)continue;
            var a=f.move(0,y(u),.244).fade(density*(.77+.27*r(j+51)));
            double cut=w*(.49+.29*r(j+81));
            // A row of fine feather notches cut into the inside edge, not detached ornaments.
            P p=a.v(-dx,-1.13*w,0),tip=a.v(dx*.14,-w+cut,0);
            bar(p,tip,a.t,.29,.009,dark,dark,a.a*.84);
            if(id==1||id==17||id==7||id==6||(path!=null&&hot)){
                // Fold-back chevrons continue along the concave edge.
                P elbow=a.v(.48*dx,-w+.55*cut,.08);
                bar(elbow,tip,a.t,.184,.023,dark,dark,a.a*.83);
            }
            var v1=a.move(.31,.07,.09);
            bar(v1.v(-dx*1.13,-w*1.52,.18),v1.v(.22*dx,-w*.68,0),v1.t,.031,.25,C,hot?W:B,v1.a);
            if(j%3==1){
                var g=a.move(.31,w*1.06,.21);
                bar(g.p,g.v(-dx*1.65,1.1,0),g.n,.24,0,hot?C:A,A,a.a);
            }
        }
    }

    // Edge vapour.  Blades and the clouds left by the blades do not occupy the same space.
    void lifts(){
        double fade=hot?.30:.62;
        int power=hot?9:16;
        int ink=id==8?0x03020b:mix(A,NIGHT,.58);
        for(int j=0;j<power;j++){
            double u=.04+.9*fract(j*.61803399+r(j+829)*.078+hit*.061);
            double ph=travel(u,j);
            if(ph<=.004||ph>=.996)continue;
            double s=j%4==2?1:-1;
            double h=(1.01+2.86*r(730+j))*bell(ph)*(.75+.83*ph);
            double stretch=1.32+.94*r(251+j);
            var g=at(u);
            if(g.a<.036)continue;
            var f=g.move(-2.31*ph,s*(width(u)*(.84+r(145+j)*.36)+ph*(1.91+3.62*r(28+j))),-.42)
                   .spin((r(661+j)-.5)*1.14-.4*ph*s).fade(fade*bell(ph));
            int pigment=ember(u);
            int color=mix(pigment,C,j%6==0?.53:.11);
            sprite(f.move(-.39,0,-.57),h*stretch,h*1.48,VEIL,FOG,ink,.86);
            sprite(f,h*stretch,h,VEIL,34,color,.96);
            var q=f.move(-.61*h,s*h*.69,.51).spin(.74*ph*s);
            sprite(q,h*.81,h*.44,VEIL,34,pigment,.88);
            if((j&1)==1){
                var c=f.move(0,h*.55,.21);
                double d=.62+.41*ph;
                curl(c,x->c.v(h*(x-.64)*2.98,d*h*s*(sin(4.1*x+ph*.8)-.23*x),.12),h*.109,ink,color,RIP,10);
            }
        }
        if(guide!=null&&hit==14 && t>.29){
            var z=at(.73).move(2.8,.15,1);
            double fade2=smooth(.3,.69,t);
            for(int j=0;j<12;j++){
                var f=z.move(23*(r(j+74)-.5),5.3*(r(j+54)-.5),.14).spin(r(j+267)*2.36-.82);
                double h=fade2*(.66+3.1*r(j+631));
                sprite(f,h*2.15,h*1.6,VEIL,FOG,ink,fade2);
                sprite(f.move(0,0,.11),h*2,h,VEIL,34,ember(j/12.),.91*fade2);
            }
        }
    }
    void recoil() {
        double base=switch(id){case 2,3,16->1.34;case 8,22,14->.72;default->1.0;};
        double spread=base*(.82+.84*scatter);
        int branches=switch(id){case 2,5,16->4;case 7,13,14,21->2;default->3;};
        for(int j=0;j<branches;j++){
            double l=.027+.19*r(812+j),h=.805+.187*r(155+j),s=j%2==0?-1:1;
            int col=j==0?mix(A,C,.23):j==2?A:B;
            double b=.57+j*.46;
            Fn wave=u->spread*s*(b+.85*sin(4.83*u+3*b-4*t));
            veil(j==1?RIP:SILK,col,l,h,s*(.99+.22*j),j==0?.163:.119,-.03-.25*j,j==1?.41:.34,wave);
        }
        // Smoke only at the lifting edge of the arc. Roll it out in clumps rather than a hard outline.
        int ink=id==8?0x010003:mix(A,NIGHT,.29);
        for(int j=0;j<13;j++){
            double u=.041+.913*r(j+421),s=j%3==0?1:-1,age=travel(u,j);
            if(age<=0||age>=1)continue;
            double size=1.55+2.84*r(j+449)+1.32*age;
            var f=at(u).move(-3.4*age,s*(.92*width(u)+age*2.44),-.85).spin(j*2.45+age*1.3);
            sprite(f,size*1.2,size*.83,VEIL,FOG,ink,bell(age)*(id==8?.92:.56));
            if(id==8||id==5||id==9||id==14||id==22)
                sprite(f.move(-.8,-1.2,-.41),size*1.4,size,VEIL,FOG,ink,.62*bell(age));
        }
    }
    private double travel(double u,int j){
        return sat((t-.008-.116*u+.069*r(339+j))/(.64+.29*r(122+j)));
    }
    void glint(Basis f,double radius,int hue){
        var g=f.spin(-.165);
        lamp(g,radius*1.87,hue,.52);
        for(int i=0;i<4;i++){
            var b=g.spin(i*PI/2);
            double x=radius*(i%2==1?.89:1.15);
            // filled four point flares, like the small glints at the beginning of the swipe
            solid(b.v(0,-.37*radius,.13),b.v(.21*radius,-.21*radius,.13),
                b.v(x,0,.13),b.p,mix(hue,W,.86),f.a);
            solid(b.p,b.v(x,0,.13),b.v(.21*radius,.21*radius,.13),b.v(0,.37*radius,.13),mix(hue,W,.86),f.a);
        }
    }
    void dust(){
        int n=path==null?32:19;
        for(int j=0;j<n;j++){
            double u=.035+.925*r(137+j),phase=travel(u,j);
            if(phase<=0||phase>=1)continue;
            double s=j%2==0?1:-1;
            double flight=1.-(1.-phase)*(1.-phase);
            double x=flight*(r(113+j)*5-2.5),y=s*(width(u)*.78+flight*(2.+9.81*r(171+j)));
            var f=at(u).move(x,y,.51+2*r(106+j)).spin(.85*(r(91+j)-.49)).fade(pow(bell(phase),.8));
            double w=(.439+.61*r(j+202))*pow(bell(phase),.43);
            int col=j%4==2?B:C;
            if(j%8==0)glint(f,2.03*w,hot?C:A);
            else dart(f,w*(1.43+1.87*r(j+95)),w*.188,col,j%2==0?W:A);
        }
    }

    // A pressure footprint and a tongue of spectral light behind the body. All geometry is
    // local to the level, so the character, floor and target participate in the depth test.
    static final P RIGHT_S=new P(1,0,.16).norm(), EYE_S=new P(-.16,.15712,1).norm(),
                   DOWN_S=RIGHT_S.cross(EYE_S).norm();
    private static Basis local(P p,double a){return new Basis(p,RIGHT_S,DOWN_S,EYE_S,a);}
    private static Basis horizontal(double x,double y,double z,double a){
        return new Basis(new P(x,y,z),new P(1,0,0),new P(0,0,1),new P(0,1,0),a);
    }
    static void pressure(int id,int tick,float x,float y,float z,Sink sink){
        if(id<0||id>=PALETTE.length||tick<120||tick>528)return;
        if(tick>=442&&tick<468)return;
        var p=new VoidPrismField(id,(tick-120)/410.,sink,null,null,null,1,null,-1,true);
        p.pressure(tick,x,y,z);
    }
    private void pressure(int n,double x,double y,double z){
        double time=n*.053;
        double initial=smooth(135,141,n),exhaust=smooth(171,148,n);
        double energy=smooth(131,145,n)*(.82+.18*smooth(150,173,n))*(1.-.21*smooth(187,199,n));
        double wave=initial*exhaust;
        double weak=(n>=260&&n<280||n>=284&&n<296||n>=310&&n<343)?.7:1.;
        int deep=mix(A,NIGHT,.4),shade=mix(B,NIGHT,.12);
        int shine=mix(C,0xffefa3,.42),pale=mix(A,shine,.46);
        var ground=horizontal(x,.115,0,.93*weak);
        double size=16.8+3.7*initial+1.8*sin(time*1.08);
        // Broken redrawn concentric pools. No transparent floor card.
        sprite(ground,size*1.82,size*.67,LIGHT,LAMP,A,.71);
        sprite(ground.move(1,0,.044),size*1.23,size*.53,VEIL,4,shade,.72);
        for(int j=0;j<6;j++){
            int ringIx=j;
            double p0=j*2.4-time*(.51+.21*r(j+21)),radius=size*(.54+.07*j);
            var c=ground.move(-1.9-j*.56,-.45, .009*j+.05).fade(.48+.38*r(72+j));
            stream(VEIL,RIP,44,0,1,v->{
                double a=p0+(1.7+r(32+ringIx)*2.8)*v;
                double d=radius+.96*sin(4.5*a+.94*time)+.54*sin(11*a);
                double w=(.61+2.41*r(ringIx+47))*bell(v)*(.74+.47*cos(3*a));
                double a1=cos(a),a2=sin(a)*.59;
                return new Strip(c.v(a1*(d-w),a2*(d-w),0),c.v(a1*(d+w),a2*(d+w),0),
                                 mix(deep,A,.48+.43*sin(a)),c.a);
            });
        }
        // The aura is at the character's back. Its height tracks the crouching shoulders.
        var blaze=local(new P(x,y-4.2,-.12).add(EYE_S,-7.55),energy*weak);
        double flare=1.+.23*cos(1.27*time);
        if(energy>.001){
            sprite(blaze,21,30,LIGHT,LAMP,A,.95);
            sprite(blaze.move(-1.7,-1.83,-.61),11.37,29.8,LIGHT,LAMP,shine,1.);
            for(int j=0;j<6;j++){
                int b=j;
                double sh=(j-2.5)*2.45,turn=time*(1.2+r(j+8)*.5)+j*5.21;
                var h=blaze.move(sh,0,.09*j);
                double top=13.+8.6*r(32+b)+flare*1.98;
                double start=min(14.,y-4.);
                double breadth=1.17+1.82*r(234+b);
                Curve air=u->h.v(-sh*(.86*(1-u)+.13*u)+.66*sin(turn+u*12.)+1.64*sin(7.7*u+3*sh-time*.88)*(u+.24),start-(start+top)*u,.38*sin(TAU*u+turn));
                curl(h.fade(.38),air,breadth*1.67,deep,pale,AURA,41);
                curl(h.fade(.52),air,breadth*.13,shine,pale,RIP,41);
            }
            for(int j=0;j<13;j++){
                double phase=fract(n*.0125+j*.343);
                var dot=blaze.move((j%2==0?1:-1)*(4+8*r(j+5))*sin(3.4*phase+.23),8-28*phase,1.4);
                if(j%4==1)glint(dot,.82*bell(phase),shine);
                else dart(dot.spin(-1.38),.67*bell(phase),.17,pale,shine);
            }
        }
        if(wave>.001){
            // Low compressed half-orbits, five brief impact puffs then dissipating pigment.
            double det=smooth(138,148,n);
            for(int j=0;j<3;j++){
                int b=j;
                var orbit=local(new P(x-3.3,6+j*1.8,6.+.16*j),wave*smooth(160,143,n));
                double rise=n*.136+2.57*j;
                double dist=19.8+9.33*det;
                Curve sweep=u->orbit.v(cos(rise+4.61*u)*dist,4.4*sin(rise+4.61*u)-u*u*5,-4.3*sin(rise+4.61*u));
                curl(orbit,sweep,.26+.06*b,pale,shine,SILK,56);
                curl(orbit.fade(.66),sweep,1.3,A,B,AURA,47);
            }
            for(int j=0;j<19;j++){
                double age=smooth(136+j%4,165+j%6,n);
                double p=(j+.22)/19,dir=j%2==0?-1:1;
                double px=(p-.5)*(58+24*age)+4.3*(r(83+j)-.5);
                double py=1.5+2.3*sin(1.36*j)+age*(4.46+14*r(71+j));
                var g=local(new P(x+px,py,(j%5-1)*2.61),wave*(1.-age*.42))
                    .spin(dir*(.32*age+r(95+j)*2.68));
                double s=1.5+3.25*r(145+j)+4.3*age;
                int hue=mix(shine,A,smooth(140,153,n));
                sprite(g,s*1.26,.95*s,VEIL,35,hue,.96);
                sprite(g.move(0,-.33,.07),1.98*s,s*1.84,VEIL,FOG,deep,.67);
                sprite(g,1.21*s,1.02*s,LIGHT,LAMP,hue,.74*smooth(152,140,n));
            }
            for(int j=0;j<7;j++){
                var f=local(new P(x-26+j*7.55,1.8+15.4*r(j+499),8),wave*smooth(162,140,n));
                glint(f,.85+2.9*r(j+384),shine);
            }
        }
        // Glint over the hood, followed by the first level cut under the feet.
        if(n>=146&&n<187){
            var g=local(new P(x-3,y+2.3,6.99),smooth(146,152,n)*smooth(187,173,n));
            strokeLine(g,-39.,28.,.18,A,C,-.08);
            glint(g.move(-.92,0,.12),1.77,C);
            strokeLine(g.move(-.1,17.3,1),-16.2,56.,.46,A,C,-.31);
        }
        if(n>=374&&n<=441)hang(n,x,y,z);
        if(n>=194&&n<=216||n>=247&&n<=257){
            double blink=n>=240?bell((n-247.)/10.):bell((n-194.)/22.);
            var w=local(new P(x-6.4,14.,4.),blink*.59);
            for(int j=0;j<7;j++){
                int l=j;
                var q=w.move(-1.96*j,0,.23*j).spin(-.36);
                sprite(q,5.27,9.52,LIGHT,LAMP,pale,.65);
                curl(q,v->q.v(-2.39*sin(v*PI),-7.9+14.*v,0),.68-.066*j,C,A,SILK,18);
            }
        }
    }

    void hang(int n,double x,double y,double z){
        double h=smooth(374,385,n),decay=smooth(412,391,n);
        double drift=smooth(379,409,n);
        var p=local(new P(x-11.4,y,1.68),h);
        // Horizontally suspended filament, dark core and two splinters. Ripples stop at the held exposure.
        var spike=p.move(0,.18,-2.65);
        double shimmer=.06*sin(n*.62);
        strokeLine(spike,-98,86,.295+shimmer,A,B,-.36);
        strokeLine(spike.move(1,.1,.07),-99,79,.169,mix(NIGHT,A,.38),A,-.23);
        for(int j=0;j<4;j++){
            double fl=sin(n*.23+j*2.71);
            var gl=spike.move(9.4+18.4*j,.34-3.5*r(j+39),.1).fade(.55+.42*fl).spin(.73);
            glint(gl,.97+.36*fl,j%2==1?B:C);
        }
        if(n>=412&&n<442){
            var shade=p.move(-5,1,-4.6);
            for(int j=0;j<3;j++){
                int b=j;
                curl(shade.fade(.68-.11*j),v->shade.v(-11.+v*99.+5.*b,(-5.5-2.*b)*bell(v)+.36*sin(8*v)+b*.25,0),.22-.036*b,
                  mix(A,NIGHT,.5),A,RIP,44);
            }
            return;
        }
        // Two independent arcs cut past the body, smearing first, then thinning.
        double till=(.23+.77*decay);
        for(int j=0;j<6;j++){
            int b=j;
            var frame=p.move(-14.-3*j,j*.51,1.62+j*.23).fade(till*(.85-.065*j));
            double d=(1.6+drift*.93+.36*j);
            Curve a=v->frame.v((31+2*b)*cos(d+3.09*v)+13.*v-3.1+25.*sin(3.14*v)-15.*drift,-(23.1-1.45*b)*sin(d+3.09*v)*(.88+.058*b)+4.*v-4.31,2.*sin(v*6));
            curl(frame.fade(.60),a,.47+1.6*r(98+j),mix(A,NIGHT,.63),B,RIP,49);
            curl(frame.fade(.52),a,.1,C,A,FILM,49);
            var q=p.move(-34.+b*1.9,b*.44,-4.2-.04*b).fade(.47*till);
            curl(q,v->q.v(-13+104*v,-24.4*sin(TAU*v+.135*b+1.4*drift)*(.98-.07*b)+5.*v,0),.44+1.12*r(332+b),NIGHT,A,RIP,52);
        }
        for(int j=0;j<10;j++){
            double a=r(j+80)*.4+j*.082;
            var q=p.move(-57+34*a,-1.8*sin(8*a)-.92-1.15*drift,4.0).spin(1.3*a+.27+4.11*r(j+244)).fade(.75-.41*drift);
            sprite(q,2.42+3.98*r(17+j),2.54+.57*r(267+j),VEIL,35,A,.59);
            sprite(q,5.61+2.83*r(72+j),3.81,VEIL,36,A,.78);
        }
    }

    // Contact shards and the horizontal final cut use the same mesh writer as the arcs.
    private static Basis flat(double x,double y,double z,double a){
        return new Basis(new P(x,y,z),new P(1,0,0),new P(0,-1,0),Z,a);
    }
    private void split(Basis f,double w,double h,double angle,int main,int core){
        var g=f.spin(angle);
        // A bright four-point cut with fine pointed ends and an ink incision down its middle.
        for(int b=0;b<4;b++){
            var axis=g.spin(b*PI*.5);
            double radius=b%2==0?w:h,thickness=b%2==0?h*.112:w*.146;
            var tip=axis.v(radius,0,.04);
            var one=axis.v(0,-thickness,.01);var other=axis.v(0,thickness,.01);
            solid(one,axis.p,tip,tip,main,axis.a);
            solid(other,axis.p,tip,tip,mix(main,core,.47),axis.a);
            bar(axis.v(0,0,.24),axis.v(.945*radius,0,.19),axis.n,.30*thickness,0,mix(NIGHT,main,.13),main,axis.a);
            bar(axis.v(0,-thickness,.18),axis.v(.76*radius,-.27*thickness,.2),axis.n,.15,.02,core,main,axis.a);
        }
        lamp(g.move(0,0,-.13),w*1.37,main,.45);
    }
    static void contact(int id,int hit,float x,float y,float z,int elapsed,Sink sink){
        if(elapsed<0||elapsed>16||hit==15||id<0||id>=PALETTE.length)return;
        var p=new VoidPrismField(id,elapsed/17.,sink,null,null,null,1,null,hit,true);
        p.contact(flat(x,y+2.72,z+12.43,1.-smooth(.32,1.,p.t)),hit);
    }
    private void contact(Basis f,int hit){
        double s=(1.-t*.65)*(1.01+.19*sin(min(1.,t*5.)*PI));
        split(f,12.7*s,15.03*s,.06+.185*sin(1.84*hit),A,C);
        double blast=smooth(.392,0,t);
        lamp(f.move(0,0,.72),12,A,.53*blast);
        for(int j=0;j<9;j++){
            double a=j*2.399963+hit*.71;
            double v=(7.22+8.69*r(771+j))*(.57+.67*smooth(0,.72,t));
            var g=f.spin(a).move(v,0,.27+r(j*7+11)).spin(-a*.97+.68);
            if(j%3==1)glint(g,1.24+1.96*r(j+62),C);
            else dart(g.spin(a),.78+2.32*s,.24*s,C,W);
        }
    }
    static void finish(int id,int frame,float x,float y,float z,Sink sink){
        if(frame<442||frame>528||id<0||id>=PALETTE.length)return;
        var p=new VoidPrismField(id,(frame-442)/86.,sink,null,null,null,1,null,15,true);
        p.finisher(frame,x,y,z);
    }
    void strokeLine(Basis f,double start,double end,double h,int col,int tip,double lift){
        stream(HARD,FILM,48,0,1,u->{
            double k=start*(1-u)+end*u;
            double h0=h*pow(max(0,sin(PI*pow(u,.73))),.53);
            return new Strip(f.v(k,lift*u-h0,0),f.v(k,lift*u+h0,0),mix(tip,col,smooth(.08,.59,u)),f.a);
        });
        bar(f.v(start,0,.16),f.v(end,lift,.16),f.n,.03,h*.16,col,C,f.a*.97);
    }
    private void finisher(int tick,double x,double y,double z){
        double tail=1.;
        if(tick<468){
            // The lead points along the projected sword. Its normal gives the direction of the impact fan.
            // Muzzle-like geometry is avoided: the continuing stroke unfolds from the tip.
            double phase=smooth(442,466,tick),d=smooth(442,448,tick);
            var tip=local(new P(x,y,z),1.);
            var f=tip.move(-30-3.7*phase,0,4.77);
            int gleam=mix(C,W,.8);
            sprite(f.move(12,0,0),62,49,LIGHT,LAMP,A,.59);
            sprite(f.move(3,-1,.09),36,27,LIGHT,LAMP,C,.53);
            if(tick<=460){
                var e=f.move(1.,-.34,1.3);
                for(int j=0;j<23;j++){
                    double length=11.1+r(124+j)*42;
                    double angle=(r(83+j)-.47)*(1.63+d*.39);
                    var r0=e.move(1.5+.64*j,2.1*sin(j*2.39),.14*j).spin(angle);
                    double w=1.14+.66*(j%3);
                    var end=r0.v(length,0,.1);
                    bar(r0.v(0,0,0),end,r0.n,w,0,j%4==0?C:W,gleam,.98);
                    bar(r0.v(1.,0,.08),r0.v(.73*length,0,.2),r0.n,2.05*w,0,gleam,C,.67);
                }
                for(int b=0;b<2;b++){
                    double sign=b==0?-1:1;
                    var q=e.move(-12.,sign*(9.2+3.7*d),2.36).spin(sign*.24);
                    strokeLine(q,0.,56.,.97,A,gleam,.12*sign);
                    strokeLine(q.move(0,.27,.1),-.3,46.,.43,W,C,0);
                }
                strokeLine(e,-8,47,1.33,gleam,C,.2);
                if(tick>=448){
                    var h=f.move(-5,0,4.6).spin(-.38-.09*sin(phase*5));
                    dart(h,30,1.28,gleam,W);
                    dart(h.spin(PI),34,1.73,C,gleam);
                    if(tick<=454){
                        for(int j=0;j<4;j++){
                            var m=h.move(-12.-j*8.4,j%2==1?6:-6,.4);
                            glint(m.spin(.53),4.13,C);
                            sprite(m,6.84,6.84,LIGHT,STAR,W,.91);
                        }
                    }
                }
            }
            for(int j=0;j<17;j++){
                double k=fract(t*2.48+j*.226),s=j%2==0?1:-1;
                var g=f.move(-45+64*k,s*(2.23+16*r(j+643)),1.9).spin(.13+s*.26);
                if(j%3==0)glint(g,3.2*bell(k),C);
                else dart(g,9.3*bell(k),.69*bell(k),A,W);
            }
            if(tick>=462){
                var k=tip.move(0,.32,3.);
                if(tick<466){
                    for(int j=0;j<12;j++){
                        var fan=k.move(-26.+1.*j,.92*sin(j*2.),.33*j).spin((r(28+j)-.5)*1.3);
                        bar(fan.p,fan.v(51,0,0),fan.n,.86,4.12,gleam,C,.89);
                    }
                }
                strokeLine(k,-131,15,3.48,tick<466?C:B,A,0);
                strokeLine(k.move(0,-.67,.22),-117,23,1.31,tick<466?W:C,A,0);
                for(int i=0;i<29;i++){
                    double sh=-i*1.92;
                    bar(k.v(sh,1.13,.38),k.v(sh-3.4,3.39,.4),k.t,.06,.37,mix(A,NIGHT,.72),D,k.a*.86);
                }
                var gl=k.move(-56.+8.61*phase,-1.23,.34).spin(.19);
                glint(gl,9.6,gleam);
                sprite(gl,11.23,11.23,LIGHT,STAR,gleam,.91);
                if(tick>=466){
                    var key=k.move(-47.2,.46,1.);
                    split(key,21.,34.,-.11,A,W);
                    sprite(key,14.1,28.49,LIGHT,LAMP,A,.75);
                }
            }
            return;
        }
        double p=smooth(468,485,tick),a=smooth(478,498,tick);
        var f=flat(-1,31.35-p*4.98,9.19,tail);
        // Horizontal residuals: their inclination must not be computed from the moving wrist.
        strokeLine(f,-34-p*10,145.,1.93-.45*p,A,mix(A,NIGHT,.28),.39);
        strokeLine(f.move(0,-.5,.29),-34,136,.52,mix(A,NIGHT,.48),A,.34);
        if(tick<482){
            var g=flat(.1,16.38,10.01,smooth(482,472,tick));
            strokeLine(g,-11,82,1.46,B,C,.36);
            strokeLine(g.move(0,0,.21),-12,74,.61,A,B,.14);
            for(int l=0;l<9;l++){
                var q=g.move(11.+r(28+l)*26,(r(45+l)-.5)*23.4,.2).spin(-.19+r(87+l)*.32);
                dart(q,9*r(l+17)+6,.22+r(71+l)*.58,l%2==0?B:A,l%2==0?C:A);
            }
        }
        for(int j=0;j<30;j++){
            double u=(j+.13+.63*r(j+143))/30.,q=smooth(469+j%6,483+(j%3),tick),s0=(r(j+375)-.5);
            double size=q*(1.53+3.07*r(j+98))*(.85+.27*cos(j*.88));
            var g=f.move(-33.+53*u-3.*q,9.19*s0*q+1.83*sin(u*5.81+t*3)-6.39*u,.6+u).spin((r(j+98)-.5)*.96-.48+.81*sin(t*3.+u*11.)).fade(.93*q);
            sprite(g,size*2.79,size*1.38,VEIL,FOG,mix(A,NIGHT,.27),.65);
            sprite(g.move(.31,.76,.12),size*1.47,size*1.14,VEIL,35,mix(NIGHT,A,.79),.83);
            sprite(g.move(-.48,-.5,.09),size*2.13,size*.87,VEIL,36,mix(A,C,.13),.64);
            if(j%3==0)curl(g,v->g.v((v-.23)*size*3.6,.57*size*sin(v*4.2),.23),.51*q,mix(A,NIGHT,.32),A,RIP,15);
            if(j%2==1)dart(g.move(-1.5*size,.12*size,.1).spin(.86),1.6*size,.46*size,mix(NIGHT,A,.65),mix(A,C,.19));
        }
        if(tick<529){
            for(int i=0;i<3;i++){
                int b=i,s=i%2*2-1;
                var g=flat(-4.,18,4.44,tail);
                stream(VEIL,RIP,60,0,1,v->{
                    double q=smooth(468,483,tick);
                    double mx=b==0 ? -26.+52*v+6*sin(v*PI)-12*q : b==1? 48.-62.*v : -60.+121*v;
                    double yy=b==0 ? 59*v-35.+13.*sin(PI*v) : b==1? 67*v-43.+11.*sin(PI*v) : -24.*sin(v*3.76);
                    double k=(b==2?2.3:4.66)*bell(v)*(.88-.20*q);
                    return new Strip(g.v(mx-k,yy-k*(b==2?.86:-.53),-.43),g.v(mx+k,yy+k*(b==2?.86:-.53),-.43),mix(b==2?B:A,NIGHT,b==2?.22:.51),g.a*(b==0?.71:b==1?.53:.41));
                });
                if(b==0){
                    var u=g.fade(tail*.78);
                    curl(u,v->u.v(-48.+89.*v,10.8*sin(v*4.31)-v*16,-.1),.46,mix(NIGHT,A,.86),C,RIP,48);
                }
            }
        }
        // Four intentionally different remnants: two outer arcs and the receding shoulders of the cut.
        var dust=flat(-3.,18.6,6.9,tail);
        double stride=smooth(474,503,tick), swing=smooth(496,528,tick);
        Curve mirage=v->dust.v(-69.+133.*v,4.-32.*pow(bell(v),1.14)+14.*(1.-v)+12.*stride,2.-2.*v);
        Curve tear=v->dust.v(19.+65.*v-6.*stride, -41.+96.*v-29.*sin(PI*v)+6.*swing,-2.);
        Curve slit=v->dust.v(-62.+91.*v+16.*swing, -10.+9.*v-14.4*sin(PI*v+.2*stride),.5);
        Curve vapor=v->dust.v(-67.+146.*v,7.+7.*v+19.*sin(PI*v*1.42-.88)*(.43+.57*stride),-.45);
        curl(dust.fade(.31),mirage,2.43,mix(NIGHT,A,.42),A,RIP,59);
        curl(dust.fade(.46),tear,3.48,mix(NIGHT,B,.43),mix(NIGHT,A,.52),RIP,57);
        curl(dust.fade(.18),slit,1.41,A,mix(NIGHT,B,.38),RIP,49);
        curl(dust.fade(.29),vapor,1.07,mix(NIGHT,A,.42),B,RIP,48);
        curl(dust.fade(.63),v->tear.point(v).add(RIGHT_S,.69+3.*v+.3*stride),.12,mix(A,NIGHT,.43),B,INK,55);
        curl(dust.fade(.71),v->mirage.point(v).add(DOWN_S,2.1-5.7*v),.11,mix(A,NIGHT,.38),A,FILM,44);
        for(int j=0;j<7;j++){
            double p0=fract(.271*j+t*.57),dir=j%2==0?1:-1;
            var ash=dust.move(-23.+46.*p0,-6.1-4.7*sin(3.14*p0)+dir*7.3*p0,6.1).spin(.53*dir+2*p0);
            sprite(ash,3.8,3.4,VEIL,35,mix(A,C,.14),.58*bell(p0));
        }
        var mark=flat(-1.5,18.37,13.,tail);
        split(mark,14.2-1.6*p,18.8-1.8*p,-.03-.19*p,A,C);
        lamp(mark,12.9,mix(C,A,.65),.35);
        for(int j=0;j<13;j++){
            double r0=(9.35+10.68*r(416+j))*(.7+.56*p);
            var g=mark.spin(j*2.39+.61*a).move(r0,0,-1.62).spin(-j*2.39+.35);
            if(j%3==2)dart(g.spin(j*2.39),2.15,.31,B,C);
            else glint(g,1.42+1.67*r(81+j),j%2==1?C:B);
        }
    }
    void crescent(Basis f,double s,double w,int col,int edge){
        stream(HARD,GEM,19,0,1,u->{
            double a=(u-.5)*4.72,r=s*(1-w*bell(u));
            return new Strip(f.v(s*cos(a),s*sin(a),0),f.v(r*cos(a)-s*.1*bell(u),r*sin(a),0),mix(col,edge,u),f.a);
        });
        ring(f.move(0,0,.05),s,s,.105*s,-2.36,4.72,edge,W,14);
        lamp(f.move(.86*s,0,.1),1.9*s,col,.46);
    }
    void peppermint(Basis f,double R){
        disk(f,R,R,C,30);
        for(int j=0;j<6;j++){
            double ang=j*TAU/6;
            stream(HARD,INK,8,0,1,q->{
                double a=ang+.96*q,r=R*q*.96;
                return new Strip(f.v(r*cos(a),r*sin(a),.2),f.v(r*cos(a+.48),r*sin(a+.48),.2),jcol(ang),f.a);
            });
        }
        ring(f.move(0,0,.28),R,R,.115,-.15,TAU,C,W,24);
        spark(f.move(.48*R,-.64*R,.22),R*.69,C,.9);
    }
    int jcol(double ang){return ang>5.13?B:A;}
    void cane(Basis f,double size){
        // A curved hook and stem share one stripe clock so the candy keeps its bands when it spins.
        for(int k0=0;k0<14;k0++){
            int stripe=k0;int tint=(k0&1)==0?A:C;
            stream(HARD,INK,k0<8?1:4,0,1,s->{
                double p=stripe+s,ang=(p-8)*PI/6;
                double x=p<8?-.33:-.33*cos(ang),y=p<8?.99-.21*p:-.69-.33*sin(ang);
                double dx=p<8?.166:.166*cos(ang),dy=p<8?0:.166*sin(ang);
                return new Strip(f.v(size*(x-dx),size*(y-dy),.1),f.v(size*(x+dx),size*(y+dy),.1),tint,f.a);
            });
        }
        lamp(f.move(0,-size,.28),size,B,.46);
    }

    void gem(Basis f,double length,double width,int col,int hi,double twist) {
        // Five materials, six physical side faces, an angled root and a bevelled cap.
        P tip=f.v(length*1.12,-.12*width,0),base=f.v(-.14*length,0,0);
        for(int i=0;i<6;i++){
            double a=TAU*i/6+twist,b=a+TAU/6;
            double ya=cos(a)*width,za=sin(a)*width,yb=cos(b)*width,zb=sin(b)*width;
            var x=f.v(.16*length,ya*.65,za*.65);
            var y=f.v(.16*length,yb*.65,zb*.65);
            var u=f.v(length*(.66+cos(a+.61)*.1),ya,za);
            var v=f.v(length*(.66+cos(b+.61)*.1),yb,zb);
            int tint=mix(mix(0x0b1153,col,.51),col,.5+.5*sin(a*2));
            int frost=mix(col,hi,.38+.5*abs(cos(a)));
            solid(x,u,v,y,tint,f.a);solid(base,x,y,base,col,f.a);
            solid(u,tip,tip,v,frost,f.a);
            if(i%3==0)bar(u,tip,f.n,.13,.02,hi,W,f.a);
        }
    }
    void petal(Basis f,double h,int c,int end){
        stream(HARD,GEM,9,0,1,u->{
            double w=.42*h*pow(bell(u),.61)*(.54+u);
            return new Strip(f.v(h*u,-w+u*u*h*.2,.32*bell(u)),f.v(h*u,w+u*u*h*.2,.32*bell(u)),mix(c,end,u),f.a);
        });
        bar(f.v(0,0,.01),f.v(.81*h,.11*h,.39),f.n,.15,.02,C,end,f.a);
    }

    // Each gesture is subordinate to the silhouette. All dimension ornaments now emerge from
    // the blade's moving fringe and break away once, instead of forming a second rigid weapon.
    void accent(){
        int count=switch(id) {
            case 13 -> 17;case 3 -> 12;case 16,9,14,17 -> 10;case 8 -> 3;case 10,7,15,20 -> 6;
            default -> 8;
        };
        for(int j=0;j<count;j++){
            double u=.088+.825*(j+.74*r(j+88))/count;
            double a=travel(u,j);if(a<=0||a>=1)continue;
            double speed=1.-(1.-a)*(1.-a),edge=width(u),sg=j%3==0?1:-1;
            double h=(.77+.6*r(51+j))*bell(a);
            var f=at(u);
            if(path!=null){double gain=(id==13?.79:.86)*(.76+.24*smooth(0,2,edge));f=new Basis(f.p,f.t.times(gain),f.n.times(gain),f.b.times(gain),f.a*.96);if(hit==14&&t>.69)f=f.fade(.3);}
            if(f.a<.073)continue;
            double near=.72+speed*(.53+3.32*r(j+125));
            double lift=sg*(edge*.8+near);
            var n=f.move(-a*2.9,lift,1.2).fade(pow(bell(a),.55)*.96);
            var b=f.move(0,sg*edge*.66,.47).fade(.92*bell(a));
            switch(id){
                case 0 -> {
                    // Splintered auric columns and a single blue eclipse.
                    if(j==4){
                        ring(n,2*h,1.93*h,.19,4*t,5.64,B,W,20);
                        lamp(n,2.9,A,.64);glint(n,1.43*h,B);
                    }else{
                        var p=b.spin(-1.03*sg);dart(p,3.4*h,.56*h,B,C);
                        bar(p.v(-h,0,.21),p.v(4.8*h,0,.21),p.n,.093,0,B,C,p.a);
                    }
                }
                case 1 -> {
                    var p=n.spin(.52*sg+a);
                    for(int q=0;q<3;q++){
                        var r=p.spin(q*PI/2);box(r.move(0,-.94*h,0),1.09*h,.16*h,q==0?C:B);
                    }
                    box(p.move(-.17*h,.06*h,.12),.46*h,.42*h,A);
                    dart(b,2.8*h,.39*h,B,C);
                }
                case 2 -> {
                    // Coral crest and foam drawn in the direction of motion.
                    Curve curl=v->{double r0=h*(1.98-v*1.7),angle=-7.17*v+1.66*a;
                        return n.v(-1.42*v+r0*cos(angle),sg*r0*sin(angle),.2*v);};
                    curl(n,curl,.36*h,j%2==1?B:A,C,SILK,14);
                    sprite(n.move(.97,1.24,.19),.47*h,.47*h,LIGHT,WET,C,1);
                }
                case 3 -> {
                    var moon=n.move(-a*3.8,sg*speed*(1.15+3.94*r(815+j)),.3).spin(4.12+sg*.7+j*2.4+a*2.5);
                    crescent(moon,(j%4==0?2.44:1.35)*h,.54,j%3==0?0x819bea:A,j%3==0?B:C);
                }
                case 4 -> {
                    var v=b.v(-2*h,sg*1.44*h,.14);var e=b.v(-2.73*h,sg*3.8*h,.28);
                    bar(b.p,v,b.n,.44,.23,0x170f24,A,b.a);
                    bar(v,e,b.t,.31,0,D,B,b.a);bar(v,b.v(-3.96*h,sg*1.94*h,.1),b.t,.23,0,A,B,b.a);
                    glint(b.move(-2.73*h,sg*3.8*h,.34),h,B);
                }
                case 5 -> {
                    Curve flame=s->n.v(-4.4*s,1.2*s*sin(6*s+7*a),0);
                    curl(n,flame,.53*h,B,A,RIP,8);lamp(n,2.64*h,B,1);dart(n,1.2*h,.57*h,B,C);
                }
                case 6 -> {
                    var g=n.spin(-1.04*sg+a*1.41);
                    box(g,1.22*h,.46*h,D);box(g.move(0,-.26*h,.1),.85*h,.16*h,C);
                    box(g.move(.86*h,.47*h,.13),.24*h,.96*h,B);
                    box(g.move(-.86*h,.47*h,.13),.24*h,.96*h,B);
                }
                case 7 -> {
                    var seal=n.spin(.78+.72*scatter);
                    for(int l=0;l<4;l++)box(seal.spin(l*PI*.5).move(0,h,.02),.94*h,.13*h,B);
                    box(seal.move(0,0,.12),.48*h,.48*h,C);
                    dart(b.spin(.84),2.42*h,.38*h,D,A);
                }
                case 8 -> {
                    // The eye opens inside the wake only, never in front of the white edge.
                    var v=n.move(0,sg*.91,0);
                    double w=h*(j==2?3.62:2.06),y=.51*w*bell(a);
                    sprite(v,4.8*h,3.62*h,VEIL,FOG,0x000003,1);
                    stream(HARD,INK,12,0,1,q->{
                        double x=(q*2-1)*w;return new Strip(v.v(x,-y*bell(q),.1),v.v(x,y*bell(q),.1),0xf92132,v.a);
                    });
                    disk(v.move(0,0,.19),.37*y,y,0x04000a,10);
                    spark(v.move(.6*y,-.4*y,.22),.89*h,C,.83);
                }
                case 9 -> {
                    var v=b.spin(-.69*sg);dart(v,4.7*h,.47*h,B,C);
                    sprite(n,3.54*h,1.88*h,VEIL,FOG,0xed7a23,.65);
                }
                case 10 -> {
                    var f1=n.move(0,sg*1.56*a,.01).spin(j+3.13*a);
                    if(j%3==1)cane(f1,2.28*h);else peppermint(f1,1.3*h);
                    lamp(f1,2.36*h,B,.59);
                }
                case 11 -> {
                    for(int p=0;p<5;p++)dart(n.spin(p*TAU/5+3*a),1.32*h,.37*h,j%2==0?B:A,C);
                    box(n.move(-h*2,h*1.4,.15).spin(4.71*a),.61*h,.24*h,C);
                }
                case 12 -> {
                    if(j%3==1){
                        for(int p=0;p<7;p++)dart(n.spin(p*TAU/7+a*.86),1.97*h,.27*h,A,C);
                        glint(n,2.34*h,B);
                    } else {
                        box(n.spin(a*3.12),.74*h,.67*h,D);
                        box(n.move(-1.14*h,-1.19*h,.1),h*.45,h*.45,A);
                    }
                }
                case 13 -> {
                    int c=CRYSTALS[(3*j+1)%5];
                    var v=b.move(-2.6*scatter,sg*scatter*(4.+r(72+j)*4),.34).spin(sg*(.63+.76*r(52+j)+scatter));
                    gem(v,h*(3.25+1.61*r(51+j)),.71*h,c,C,3.1*r(48+j)+a);
                    lamp(v.move(2*h,0,.4),2.96*h,c,.71);
                }
                case 14 -> {
                    var v=n.spin(a*3.3+j);
                    solid(v.v(-1.65*h,0,0),v.v(-.5*h,-.67*h,0),v.v(h,-.41*h,0),v.v(.48*h,.87*h,0),D,v.a);
                    bar(v.v(-h,.39*h,.11),v.v(.43*h,.87*h,.11),v.n,.23,.06,A,C,v.a);
                }
                case 15 -> {
                    for(int p=0;p<(j==2||j==4?5:2);p++){
                        var v=n.spin(p*TAU/5+.96*j+a*2.1).move(3.48*scatter*r(p+22),0,.12);
                        petal(v,1.65*h,p%4==1?A:B,C);
                    }
                    glint(n,.92*h,C);
                }
                case 16 -> {
                    var p=n.spin(-.67*sg-.5*a);
                    curl(p,v->p.v(-4.7*h*v,h*v*v,.2*v),.61*h,j%4==0?B:A,C,SILK,6);
                    bar(p.p,p.v(-4.24*h,.92*h,.2),p.n,.11,.03,W,C,p.a);
                }
                case 17 -> {
                    if(j%4==1){
                        var v=n.spin((j%3==0?4:-4)*a);
                        ring(v,1.39*h,1.39*h,.27,0,TAU,B,C,12);
                        for(int p=0;p<8;p++)box(v.spin(p*.7854).move(1.54*h,0,0),.27*h,.23*h,A);
                    }else dart(b.spin(.67*sg),2.4*h,.47*h,A,C);
                }
                case 18 -> {
                    for(int s:new int[]{1,-1}){
                        var l=f.move(0,edge*s*.78,.43).fade(.93*bell(a)).spin(1.86*s);
                        dart(l,2.75*h,.33*h,B,C);dart(l.move(1.07*h,.1,0).spin(.78*s),1.25*h,.33*h,A,B);
                    }
                    box(n.spin(PI*.25),.54*h,.54*h,C);
                }
                case 19 -> {
                    var p=n.move(.21,sg*a*2.25,.23);ring(p,1.44*h,.82*h,.18,3.33,3.41,B,C,15);
                    dart(p.spin(PI*.5),1.5*h,.29*h,B,C);lamp(p,2.5*h,B,.6);
                    sprite(p.move(-2,1,.3),.73*h,.73*h,LIGHT,WET,A,.91);
                }
                case 20 -> {
                    var v=n.spin(.72+.81*a);
                    box(v,h*1.34,h*1.34,B);
                    box(v.move(0,0,.21),1.18*h,1.18*h,0x04020c);
                    box(v.move(0,0,.24).spin(.71*a),.51*h,.51*h,C);
                    dart(b.spin(.29),3.24*h,.19*h,C,B);
                }
                case 21 -> {
                    Curve hook=q->b.v(-1.77*q*q*h,sg*3.61*h*(q+.16*sin(PI*q)),.44*q);
                    curl(b,hook,.56*h,0x956533,B,GEM,8);box(b.spin(.65),.57*h,.56*h,C);
                }
                case 22 -> {
                    var v=n.move(0,-a*1.51,0);sprite(v,1.43*h,1.43*h,HARD,WET,A,.99);
                    lamp(v,h*2.51,A,.57);dart(b.spin(.98),1.6*h,.43*h,B,C);
                }
            }
        }
    }
}
