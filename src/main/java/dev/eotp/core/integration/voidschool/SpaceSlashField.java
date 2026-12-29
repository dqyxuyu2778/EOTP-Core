package dev.eotp.core.integration.voidschool;

import static java.lang.Math.*;

/** Cast-local geometry for the 60 Hz sequence. The game and the review renderer share this file.
 * +X is the direction of travel. The clock is encoded in every surface, never a global per-cast uniform.
 */
final class SpaceSlashField {
    record P(double x, double y, double z) {
        P add(P a) { return new P(x+a.x, y+a.y, z+a.z); }
        P move(P dir, double k) { return new P(x+dir.x*k,y+dir.y*k,z+dir.z*k); }
        P mul(double k) {return new P(x*k,y*k,z*k);}
        P cross(P a) {return new P(y*a.z-z*a.y,z*a.x-x*a.z,x*a.y-y*a.x);}
        double dot(P a) {return x*a.x+y*a.y+z*a.z;}
        P unit() {return mul(1.0/sqrt(max(1e-14,dot(this))));}
        P mix(P a, double t) {return new P(x+(a.x-x)*t,y+(a.y-y)*t,z+(a.z-z)*t);}
    }
    static final int SOLID=0, CORE=1, HAZE=2;
    private static final int AURA=1, GUARD=2, SCAR=3, RING=4, FLAKE=5, WIND=6, STREAK=7,
            FONT=8, HAZE_PUFF=9, CUT=10, STAR=11, SLIVER=12, CROWN=13, BACKWASH=14, AFTERGLOW=15, SHEAR=19;
    private static final double[] STEAM = { -2.1,.17,.26,2.9,6.46,6.98,7.5,10.1,12.2 };
    static final P X=new P(1,0,0), Y=new P(0,1,0), Z=new P(0,0,1);
    static final P IMPACT=new P(3.7447,.7367,-.2188);
    private static final double TAU=2*PI;
    final SpaceSlashRig rig;
    private final SpaceSlashRig.Sink out;
    final float t;
    private final boolean ice;
    final P normal,right,up,feet,guard,throat,tip;
    private final int clock;
    int pass;
    private SpaceSlashField(SpaceSlashRig rig,SpaceSlashRig.Sink out,float frame,P eye,boolean ice) {
        this.rig=rig;this.out=out;t=frame;this.ice=ice;
        normal=eye.unit();
        right=(abs(normal.y)>.999?Z:Y).cross(normal).unit();
        up=normal.cross(right);
        feet=new P(rig.point(t,0,0,0,0).x,0,0);
        guard=rig.point(t,1,-1.7,0,0);
        throat=rig.point(t,2,0,0,0);
        tip=blade(31.5);
        clock=(ice?0x800000:0) | (round(t*100f)&65535);
    }
    P blade(double s) {
        return rig.point(t,1,-2-s,3.05*pow(max(0,(s-.3)/31.6),2),0);
    }
    static void draw(float frame,SpaceSlashRig rig,SpaceSlashRig.Sink out,P eye,boolean ice) {
        if (!(frame>=0 && frame<SpaceSlashRig.FRAMES)) return;
        var fx=new SpaceSlashField(rig,out,frame,eye,ice);
        for (int pass=CORE;pass<=HAZE;pass++) {
            fx.pass=pass;
            out.beginPass(pass);
            fx.paint();
        }
    }
    static double sat(double k){return max(0,min(1,k));}
    static double ramp(double a,double b,double t){double k=sat((t-a)/(b-a));return k*k*(3-2*k);}
    double gate(double a,double b,double c,double d){return ramp(a,b,t)*ramp(d,c,t);}
    static double noise(int i) {
        int v=i*0x27d4eb2d+17; v=(v^(v>>>16))*0x7feb352d;v=(v^(v>>>15))*0x846ca68b;
        return ((v^(v>>>16))&0x7fffffff)*(1.0/0x80000000L);
    }
    int tag(int id,double v){
        return clock|((id+(pass==CORE?64:0))<<16)|(max(1,(int)round(sat(v)*255))<<24);
    }
    void point(P p,double u,double v,int bits) {
        out.vertex((float)p.x,(float)p.y,(float)p.z,bits,(float)u,(float)v);
    }
    void quad(int id,P c,P a,P b,double v) {
        if(v<=.001) return;
        int bits=tag(id,v);
        P lo=c.move(b,-1), hi=c.add(b);
        point(lo.move(a,-1),0,0,bits);point(lo.add(a),1,0,bits);
        point(hi.add(a),1,1,bits);point(hi.move(a,-1),0,1,bits);
    }
    void billboard(int id,P c,double w,double h,double alpha) {
        quad(id,c,right.mul(w),up.mul(h),alpha);
    }
    void line(int id,P a,P b,double width,double alpha) {
        P half=b.move(a,-1).mul(.5);
        quad(id,a.mix(b,.5),half,normal.cross(half).unit().mul(width),alpha);
    }

    private void paint(){
        if(pass==HAZE) {
            // Backlight lags the rapid step changes around the sheathing pose.
            double side=t>=329 && t<367 ? .76*ramp(367,357,t) : 0;
            double dx=side+(t>=293 && t<329?.10:0)-.34*gate(179,182,186,187)-.20*gate(268,272,280,283);
            double h=t<29 ? 1 : t<181 ? .88 : t<293 ? .82 : .99;
            P fire=feet.move(normal,-.55).move(Y,h*1.36).move(right,dx);
            double opacity=1-.06*gate(190,193,261,267);
            billboard(AURA,fire,1.59+gate(22,29,181,190)*.15,1.78*h,opacity);
            for(int i=0;i<16;i++){
                double p=(noise(i+2)+t*(.004+noise(i+9)*.004))%1;
                P loc=fire.move(right,(noise(i*59)-.5)*1.96+.05*sin(p*10+i)).move(Y,2.86*p-1.16);
                billboard(AFTERGLOW,loc,.017+.018*noise(i+5),.019+.036*noise(i+5),sin(PI*p)*opacity);
            }

        }
        if (t>52 && t<192) {
            glint(guard.move(normal,.59),53);
            if(t>=91)swirl(0,sqrt(ramp(91,166,t))*ramp(191,184,t),false);
        }
        if(t>=180 && t<268) crossCut(false);
        if(t>=267 && t<326) {
            returnArc();
            swirl(1,gate(270,277,292,322),false);
        }
        if(t>=312 && t<484) {
            // From the free point to the habaki, then slide along the exposed part of the blade.
            double position=t<329 ? 31.4-3.35*ramp(313,328,t) : 0;
            P shine=t<329 ? blade(position) : guard.mix(throat,
                    t<352? .90-.62*ramp(329,352,t) : t<367?.61-.30*ramp(352,367,t):.27+.25*ramp(367,416,t));
            glint(shine.move(normal,.425),472);
        }
        if(t>=478){
            crossCut(true);
            if(t>=484) fracture();
        }
        snow();
        if(ice) FrostBloom.paint(this);
    }
    private void glint(P at,int start) {
        boolean last=start==472;
        double age=t-start;
        double opening=last?max(gate(312,316,360,367),gate(370,376,470,472)):gate(52,53,100,138);
        double shine=last?max(.87*gate(350,352,365,367),gate(374,430,472,474)):gate(53,60,125,178);
        if(opening>0) {
            double s=(!last || t>367)?.309:.245;
            billboard(STAR,at,s,s*.68,opening);
        }
        if(shine>0) {
            double r=last?2.62:2.25;
            billboard(STREAK,at,r*shine+.36,.105+.024*sin(.08*t),shine);
        }
        if(age<0 || age>15) return;
        double spread=ramp(0,6.9,age), exposure=1-ramp(last?.015:.86,last?1.45:2.39,age);
        if(exposure>.001)billboard(GUARD,at,.89,.89,exposure);
        double peak=last?1:2;
        if(age>=peak-.38){
            double s=(last?1.19:1.24)*(.68+.39*spread+.02*ramp(7,14,age));
            billboard(RING,at,s,s,1-ramp(last?.77:3.73,14,age));
        }
        if(pass==HAZE){
            for(int i=0;i<9;i++){
                double x=.48+noise(74*i)*.85+age*.14;
                P p=at.move(right,-x).move(up,(noise(i+55)-.52)*.47);
                line(SLIVER,p,p.move(right,-.20-.50*noise(i+11)).move(up,.028*sin(i)),.009,ramp(7,1,age));
            }
        }
    }

    /** Three-dimensional ribbons wrap the caster. The centerline lives in world space,
     * while the weight of the filament is measured across the camera-facing section. */
    private void swirl(int stage,double strength,boolean wake) {
        if (pass==CORE || strength<.01) return;
        double phase=stage==0?t-91:stage==1?t-269:t-187;
        P anchor=stage==0?new P(0,.049,0):feet.move(Y,stage==1?.143:.22);
        double velocity=stage==0?(.053+.047*ramp(115,175,t)):.123;
        int rings=wake?4:stage==0?7:4;
        int segs=46;
        for(int k=0;k<rings;k++){
            double radius=(stage==2?3.53:wake?2.39:stage==1?1.41:1.77)*(.87+.24*noise(k+4))*(.62+.408*sqrt(strength));
            double ang=k*1.96+phase*velocity*(.95+.2*noise(k));
            double length=(k%2==0?1.45:1.05)*PI;
            double pitch=(stage==1?.03:.062+.15*noise(k+417))*(k%3==0?1:-1);
            double lift=(stage==0?.293:stage==1?.243:.28)+(k%3)*(stage==1?.052:.079);
            double thick=(stage==0?.214:stage==1?.123:.154)*(1.0+.48*noise(k+10));
            double lum=(stage==1?.99:.78)*strength*(k%3==0?1:.83);
            int bits=tag(WIND,lum);
            P l=null,h=null;
            for(int j=0;j<=segs;j++){
                double u=(double)j/segs, a=ang+length*(u-.5);
                double r=radius*(.92+.08*sin(PI*u)+.10*u);
                double rise=lift+pitch*cos(a)+(.215+.027*(k%3))*sin(a)+(.09+.17*noise(94*k))*(u-.48)+.043*sin(a*2+k);
                if(stage==0)rise+=.087*k*ramp(131,181,t)-.075+(k>3?.23:0)*ramp(139,181,t)*-cos(a);
                if(stage==0 && k==6)rise+=.178*strength*(.2-cos(a));
                if(stage==1)rise+=(.02*k+.50*ramp(281,299,t))-.049*sin(a)+(.117*u-.08)*cos(a);
                if(wake)rise+=.126*k+.18*sin(2*u);
                if(stage==2)rise+=.26+.16*k+.26*cos(a*1.12);
                P p=anchor.move(X,cos(a)*r).move(Z,sin(a)*r*.72).move(Y,max(.051,rise));
                P v=Y.move(X,cos(a)*.48).move(Z,sin(a)*.48).mul(thick*(.24+.84*sin(PI*u)));
                P lo=p.move(v,-1),hi=p.add(v);
                if(j!=0){
                    point(l,(j-1.)/segs,0,bits);point(lo,u,0,bits);point(hi,u,1,bits);point(h,(j-1.)/segs,1,bits);
                }
                l=lo;h=hi;
            }
        }
    }
    /** The pale pressure arc and the dark trailing lip separate at the first wide cut. */
    private void rush(){
        double k=gate(182,185,192,205);
        if(k<.01)return;
        double turn=ramp(183,187,t);
        double size=1.52+turn*.42;
        for(int strip=0;strip<2;strip++){
            P prev=null,prevOut=null;
            int count=43;
            double offset=strip==0?0:.16;
            int tag=tag(strip==0?CUT:WIND,k*(strip==0?.93:.49));
            for(int j=0;j<=count;j++){
                double u=j/(double)count,a=PI*(-.245+1.47*u-.13*ramp(183,196,t));
                P middle=feet.move(Y,.61+offset);
                double p=sin(a);
                P ray=X.mul(size*cos(a)).move(Y,-.41*p+.14*cos(a)).move(Z,-1.22*p);
                double power=sin(PI*u);
                P v=Y.mul(.081*power);
                P edge=middle.move(ray,1+.215*offset);
                P x=edge.move(ray,-.41*power).move(v,-.64);
                P y=edge.add(v);
                if(j>0){
                    point(prev,(j-1.)/count,0,tag);point(x,u,0,tag);
                    point(y,u,1,tag);point(prevOut,(j-1.)/count,1,tag);
                }
                prev=x;prevOut=y;
            }
        }
    }

    /** Lines that begin at the sheathed blade before the distant fissure ignites. */
    private void flareTeeth(P f,double width,double thick,boolean end){
        if(pass!=HAZE)return;
        double fade=end?gate(479,482,486,490):gate(190,191,198,204);
        if(fade<.001)return;
        for(int i=0;i<23;i++){
            double off=(noise(i*211)-.5)*.69;
            double alpha=.69*fade*(.64+.36*noise(i+92));
            double spin=i%2==0?1:-1;
            double len=.62+.42*noise(i+147);
            double start=.25*noise(i+88);
            P c=f.move(Y,off*thick*.91).move(normal,.021+i*.002);
            P to=c.move(X,spin*width*len).move(Y,.032*sin(i*13));
            line(SLIVER,c.move(X,-start),to,.018+.086*noise(44*i+9),alpha);
        }
    }
    private void snap(){
        double burst=gate(477,478,480,485);
        if(burst<.01)return;
        P c=feet.move(normal,.56);
        for(int i=0;i<13;i++){
            double h=(i<5?.735:.45)+noise(5*i+1)*.174;
            double start=(i<5?.04:.86)+noise(i+12)*.31;
            double end=(i<5?-1.77:-.56)-noise(i+163)*1.46;
            line(SHEAR,c.move(Y,h).move(X,start),c.move(Y,h+.043*sin(i*2)).move(X,end),
                    i==0?.084:i==1?.041:.006+.014*noise(i+5),burst*(i<3?1:.73));
        }
        if(pass==HAZE){
            billboard(HAZE_PUFF,c.move(X,.22).move(Y,.44),.61,.71,burst*.48);
            for(int i=0;i<5;i++){
                flake(c.move(X,.12-.068*i).move(Y,.38+.041*i),i,burst);
            }
        }
    }

    /** Atmosphere rises in uneven sheets underneath the displaced flash. */
    private void smoke(boolean end){
        if(pass!=HAZE)return;
        int total=end?17:9;
        for (int i=0;i<total;i++) {
            double p=end?gate(477+i%5,486,507,539):gate(185+i*.61,190+i*.55,216,262);
            double sx=(end?1.45:1.07)+.65*noise(8+i), sy=(end?.85:.57)+.58*noise(i+177);
            double k=noise(i+22);
            double offset=end? ((i%7)*2.16-3.41+k*.78) : STEAM[i];
            P c=new P(offset,sy*(.26+.17*k)+.112*sin(i*31+.046*t),sin(i)*.52-.04*t*.029);
            billboard(HAZE_PUFF,c,sx,sy,p*(end?.56:.82)*(.72+.38*noise(87+i)));
        }
    }
    private void crossCut(boolean end) {
        if(!end && t<192) {
            double p=t-181;
            if(p>=0&&p<8){
                P c=feet.move(Y,.76);
                double pressure=1-ramp(3.4,6,p);
                P windFront=c.move(X,-.634).move(normal,.215);
                billboard(CROWN,windFront,1.19+.28*sat(p/5),1.12,pressure);
                if(pass==HAZE) {
                    for(int i=0;i<10;i++){
                        double h=.54+.49*noise(i+11);
                        P pt=c.move(Y,h-.76).move(Z,(noise(i+72)-.45)*1.27);
                        line(WIND,pt.move(X,-.16),pt.move(X,-1.5-noise(i+151)*2.2).move(Y,.14*sin(i)),.027+.098*noise(i+539),pressure*.43);
                    }
                }
                P b=tip.move(X,-1.15);
                line(STREAK,tip,b,.049,pressure);
            }
        }
        if(!end && t>=185 && t<208)swirl(2,gate(185,187,192,208),true);
        if(end && t>=482)swirl(3,gate(482,485,492,531),true);
        double age=t-(end?478:191);
        P focus=IMPACT;
        smoke(end);
        if(pass==HAZE&& !end&& t>=182&&t<189){
            double amt=gate(182,184,186,189);
            P here=feet.move(Y,.94).move(normal,.504);
            for(int i=0;i<4;i++){
                P c=here.move(Y,.031*i);
                line(WIND,c.move(X,1.34).move(Y,.065), c.move(X,-1.48-.29*i).move(Y,-.131),.048,amt*(.62+.077*i));
            }
        }
        if(end)snap();
        else if(t<205)rush();
        if (age<-.40) return;
        double power=end ? ramp(477,479,t)*ramp(527,520,t) : gate(190,191,253,262);
        if (power<.001) return;
        double width=end?1.19+11.0*ramp(0,10,age):
                1.71+3.88*ramp(1,2,age)+2.44*ramp(4.,5.,age)+5.32*ramp(5.,8.32,age);
        double thick=end?.80+.59*ramp(483,484,t):1.02+.55*gate(192,193,202,215)+.28*gate(197,198,201,208);
        // The rip follows the strike in world space; a second, tilted sheet supplies thickness end-on.
        P wide=normal.cross(X).unit();
        if(wide.y<0)wide=wide.mul(-1);
        if(abs(normal.x)>.995)wide=Y;
        P dir=Y.mix(wide,.74).unit();
        if(!end) {
            // Two outward prongs become horizontal rails when the shell comes apart.
            double k=gate(190,191,203,215);
            double r=2.43+6.61*ramp(192,193,t)+7.4*ramp(195,197,t);
            for(int side=-1;side<=1;side+=2){
                P mid=focus.move(dir,side*(.315+.038*sin(age*.20)));
                quad(21,mid.move(normal,-.07),X.mul(r*(side>0?1:.927)),dir.mul(.17),k);
            }
        }
        quad(SCAR,focus,X.mul(width),dir.mul(thick),power);
        if(ice) FrostBloom.lance(this,focus,width,thick,end,power);
        else flareTeeth(focus,width,thick,end);
        if(abs(normal.x)>.55){
            P tilted=X.cross(dir).unit().mix(dir,.37).unit();
            quad(SCAR,focus,X.mul(width),tilted.mul(thick*.61),power*sat((abs(normal.x)-.55)/.39));
        }
        if(pass==HAZE){
            int n=end?52:12;
            for(int i=0;i<n;i++){
                double theta=TAU*noise(199*i+20);
                double travel=(end?2.95:1.60)+noise(i+50)*(end?5.49:3.44);
                double len=(.32+.8*noise(5*i+14))*(end?1.32:1.21);
                double q=age-(end?noise(i)*5.5:noise(i)*1.6-.68);
                if(q<0) continue;
                P v=right.mul(cos(theta)).move(up,.66*sin(theta)).move(normal,(noise(i+144)-.45)*.67);
                double r=travel*(end?.69+.32*ramp(0,11,q)+.0015*q:.76+.44*ramp(0,5,q)+.0015*q);
                P from=focus.move(v,r);
                line(SLIVER,from,from.move(v,len),.027+.041*noise(i+49),power*(.68+.30*noise(i+15)));
            }
        }
    }

    // Sweeping C at F269–282, then the pointed backstroke collapses over the shoulder.
    private void returnArc(){
        double open=gate(268,270,284,296);
        if(open>.001) {
            P pivot=feet.move(X,.10+.57*ramp(283,281,t)).move(Y,.874+.278*ramp(283,281,t)).move(normal,-.15);
            double turn=ramp(282,283,t);
            P horizontal=X.mul(-1).move(Z,.25-.56*turn).unit();
            P vertical=Y.move(Z,-.30+.69*turn).unit();
            P side=horizontal.cross(vertical).unit();
            double head=.28+.41*ramp(269,281,t), sweep=3.087+1.35*ramp(268,273,t);
            double rx=1.69+.185*ramp(269,273,t),ry=1.186;
            P oldIn=null,oldOut=null;
            int bits=tag(CUT,open);
            int steps=68;
            for(int j=0;j<=steps;j++){
                double u=(double)j/steps;
                double a=head+u*sweep;
                double k=1-u;
                double dx=rx*cos(a),dy=ry*sin(a);
                double tx=1.35*k*k*k+3*1.84*k*k*u-3*1.08*k*u*u-2.06*u*u*u;
                double ty=.36*k*k*k+3*2.52*k*k*u+3*1.44*k*u*u-.60*u*u*u;
                dx+=turn*(tx-dx);
                dy+=turn*(ty-dy);
                double s=.70+.30*ramp(268,272,t);
                P ray=horizontal.mul(dx*s).move(vertical,dy*s);
                P c=pivot.move(vertical,-.10+turn*.14).move(side,.42*sin(a-.4));
                double thick=(1-.37*turn)*(.018+.53*pow(max(0,sin(PI*pow(u,.47))),1.08));
                P in=c.move(ray,1-thick),out=c.move(ray,1.024);
                if(j>0){
                    point(oldIn,(j-1.)/steps,0,bits);point(in,u,0,bits);
                    point(out,u,1,bits);point(oldOut,(j-1.)/steps,1,bits);
                }
                if(ice && j>0) FrostBloom.curlEdge(this,j,steps,oldOut,out,oldIn,in,ray,side,open,turn);
                oldIn=in;oldOut=out;
            }
        }
    }

    // Broken panes face the viewer, but their vertices and intersections have different depths.
    // Pixel positions are fitted in the reference camera's 768-wide gate then lifted into cast space.
    private static final double[][] SEAMS = {
        {485,1.00,16, 290,42,-1, 388,147,.4, 447,191,0, 488,208,-.2, 573,318,1, 633,338,1.5},
        {485, .84,17, 392,144,.1, 488,202,.0, 511,218,.2, 628,391,1.4},
        {486, .64,16, 541,55,-.6, 557,120,.2, 578,202,.4, 605,200,-.1},
        {487, .62,16, 405,207,-.5, 449,201,.1, 429,226,0, 438,247,.45, 560,321,1.8},
        {488,1.00, 8, 345,-28,-1, 392,218,.04, 426,440,1.1},
        {489,1.14, 8,  52,377,.80, 374,246,.13, 405,237,0, 515,219,-.3, 576,207,-.85},
        {489, .91, 8, 302,62,-1.8, 372,141,-.4, 367,101,.1, 443,159,.5},
        {490, .86, 8, 360,47,.33, 383,201,-.19, 354,243,-.65, 380,232,-.51, 411,321,-.55},
        {490, .84,16, 442,185,-1, 482,205,-.6, 446,227,.5, 482,267,1.3, 653,335,2.2},
        {490, .69, 8, 280,33,-.4, 372,145,0, 391,204,.4, 405,232,.6},
        {492, .70,17, 405,220,.78, 415,239,.5, 466,218,.24, 503,195,.15},
        {493, .41, 8, 311,77,.4, 374,159,-.12, 377,210,-.25, 383,248,.45, 415,349,.49},
        {496, .54,16,  68,372,1.23, 372,251,.35, 451,225,-.40, 528,181,-1.1},
        {502, .85, 8, 315,66,-.33, 390,194,.03, 418,276,.08, 501,270,.3},
        {508,1.03, 8, 355,312,1.0, 452,252,.52, 523,224,-.04, 619,206,-1.0}
    };
    private P projectSeam(double x,double y,double z,double k){
        return IMPACT.move(right,(x-399)*k).move(up,(222-y)*k).move(normal,z);
    }
    private void fracture(){
        double fade=ramp(529,523,t);
        double k=(.999+.083*ramp(487,490,t)+.001*(t-493))/39.15;
        if(pass==HAZE){
            double shatter=gate(484,489,510,530);
            for(int i=0;i<22;i++){
                double a=TAU*(i+noise(9*i)*.63)/22;
                P ray=right.mul(cos(a)).move(up,sin(a)*.73);
                double r=(4.9+4.0*noise(i+553))*(.24+.76*ramp(483,493+noise(i)*4,t)+.0009*(t-490));
                P p=IMPACT.move(ray,r).move(normal,4.5*noise(3*i)-1.5);
                quad(18,p,ray.mul(1.40+1.27*noise(i+2)),normal.cross(ray).mul(.5+.68*noise(23+i)),(.29+.45*noise(i+6))*shatter);
            }
        }
        for (double[] seam:SEAMS){
            double time=t-seam[0];
            if(time<-.2)continue;
            int bits=tag((int)seam[2],fade);
            P prevL=null, prevH=null;
            double progress=seam[0]<=486 ? 1.0 : .48+.52*ramp(-.2,1.17,time);
            int count=(seam.length-3)/3;
            for(int i=0;i<count;i++){
                double u=i/(count-1.0);
                int j=3+i*3;
                P pt=projectSeam(seam[j],seam[j+1],seam[j+2],k);
                pt=IMPACT.mix(pt,progress);
                int a=max(3,j-3),b=min(seam.length-3,j+3);
                P n=right.mul(seam[b+1]-seam[a+1]).move(up,seam[b]-seam[a]).unit();
                double w=(i==0||i==count-1?.012:.217*seam[1])*(1.0+.15*cos(time*.25+i));
                P left=pt.move(n,-w),high=pt.move(n,w);
                if(i>0){
                    double s=(i-1.)/(count-1.);
                    point(prevL,s,0,bits);point(left,u,0,bits);point(high,u,1,bits);point(prevH,s,1,bits);
                }
                prevL=left;prevH=high;
            }
        }
    }
    private void snow() {
        if (pass==CORE) return;
        if (t>=53 && t<184) {
            for(int i=0;i<10;i++){
                double l=(t-53)-i*2;
                if(l<=0)continue;
                double a=i*2.39996, r=.26+1.27*sat(l/88)+.21*noise(i+2);
                P p=guard.move(right,cos(a)*r+.1*sin(i+l*.05)).move(Y,sin(a)*r*.65+l*.0035).move(normal,noise(i)-.24);
                flake(p,i,.68*ramp(0,4,l)*ramp(184,151,t));
            }
        }
        if(t>=181 && t<351) {
            double a=t-181;
            for (int i=0;i<21;i++){
                double yaw=TAU*noise(i+20),r=.63+2.24*noise(i+58)+.0031*a;
                P p=(i%3==0?feet.move(Y,.83):IMPACT).move(right,r*cos(yaw)).move(Y,.38+r*.61*sin(yaw)+.23*sin(a*.016+i)).move(normal,noise(i)-.24);
                flake(p,i,gate(180,187,277,351));
            }
        }
        if(t>=469) {
            for(int i=0;i<10;i++){
                double a=TAU*noise(21*i+15),r=(1.1+2.8*noise(i+3))*(.21+.8*ramp(471,491,t));
                P c=t<483?feet.move(Y,.05):IMPACT;
                flake(c.move(right,cos(a)*r).move(up,sin(a)*r*.76).move(normal,noise(i+15)),i,gate(469,476,491,520));
            }
        }
    }
    private void flake(P p,int i,double str) {
        double a=.38+i*1.322+t*.012;
        double s=(t>=483?.021:t<184||t>269?.038:.059)+(.052+(t>=483?-.021:t<184||t>269?.004:.065))*noise(i+6);
        P ax=right.mul(s*cos(a)).move(up,s*sin(a));
        quad(FLAKE,p,ax,normal.cross(ax),str*(.6+.4*noise(i*14)));
    }
}
