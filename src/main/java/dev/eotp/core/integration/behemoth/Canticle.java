package dev.eotp.core.integration.behemoth;

import dev.eotp.core.client.fx.InkMesh;
import dev.eotp.core.client.fx.Sight;
import static dev.eotp.core.client.fx.InkMesh.*;
import static java.lang.Math.*;

/** All coordinates below are in blocks except the sampled joint transforms, which
 * come directly from the original Blockbench rig. "tick" is fractional game time. */
public final class Canticle {
    private Canticle(){}
    public record P(double x,double y,double z) {
        public P plus(P q){return new P(x+q.x,y+q.y,z+q.z);}
        public P minus(P q){return new P(x-q.x,y-q.y,z-q.z);}
        public P add(double dx,double dy,double dz){return new P(x+dx,y+dy,z+dz);}
        public P mul(double v){return new P(x*v,y*v,z*v);}
        public P along(P q,double amount){return add(q.x*amount,q.y*amount,q.z*amount);}
        public double length(){return sqrt(x*x+y*y+z*z);}
        public double dot(P q){return x*q.x+y*q.y+z*q.z;}
        public P cross(P q){return new P(y*q.z-z*q.y,z*q.x-x*q.z,x*q.y-y*q.x);}
        public P normalized(){return mul(1/max(1.e-7,length()));}
        public P rx(double a){return new P(x,y*cos(a)-z*sin(a),y*sin(a)+z*cos(a));}
        public P ry(double a){return new P(x*cos(a)+z*sin(a),y,z*cos(a)-x*sin(a));}
        public P rz(double a){return new P(x*cos(a)-y*sin(a),x*sin(a)+y*cos(a),z);}
        public P rotate(P r){return rx(toRadians(r.x)).ry(toRadians(r.y)).rz(toRadians(r.z));}
    }
    static final P UP=new P(0,1,0),X=new P(1,0,0),O=new P(0,0,0);
    public interface Score {
        P cue(int joint,double tick,int channel);
        default P pos(int i,double t){return cue(i,t,0).mul(.0625);}
        default P rot(int i,double t){return cue(i,t,1);}
        default double size(int i,double t){return cue(i,t,2).x;}
    }
    private static final double[] SLAM_ANGLE={-48,0,44};
    private static final int[] SWORD={0x172c65,0x23488d,0x356abd,0x5398e7,0x81c5ff,0xc2edff,0xefffff,
        0xfff1b0,0xe6bd6e,0xa3784c,0x62658a,0x354268,0xa4ebff,0xf7b0dc,0xadebc6};
    private static final int[] SOCKET={0x424c59,0x9ba7a6,0xc4b176,0x458162,0x9deca7,0xf0ffc6};
    public static void focus(InkMesh o,float[] data,boolean sword,double tick){
        int[] table=sword?SWORD:SOCKET;
        for(int i=0;i<data.length;i+=32){
            int index=min(table.length-1,max(0,(int)(data[i+3]*(sword?23:8))));
            o.select(sword?18:19,index,tick/20.);
            for(int j=i;j<i+32;j+=8)
                o.vertex(data[j],data[j+1],data[j+2],data[j]/80.,data[j+1]/160.,0xff000000|table[index]);
        }
    }
    private static void orb(InkMesh o,Sight s,int k,double t,P v,double r){
        if(r<.004)return;
        o.select(0,k,t);
        s.tile(o,v.x,v.y,v.z,2.12*r,2.12*r,0,-1);
    }
    private static void star(InkMesh o,Sight s,int k,double t,P v,double r,double a){
        if(r<.0001||a<=.001)return;
        o.select(5,k,t);s.tile(o,v.x,v.y,v.z,r,r,0,alpha(-1,a));
    }
    private static void burst(InkMesh o,Sight s,int k,double t,P v,double size,int n,int offset){
        if(t<=0||t>=1)return;
        double speed=1.-pow(1-t,2.),gravity=t*t*.54;
        o.select(7,k,t);
        for(int i=0;i<n;i++){
            int a=i*179+offset;
            double u=i*2.4+seed(a+4)*.41;
            P q=new P(cos(u),1.31*seed(a+7)-.17,sin(u)).mul(size*(.43+.57*seed(a+1)));
            P d=v.along(q,speed).add(0,-gravity*size,0),b=d.along(q,-.31*(1.-t)).add(0,.14*gravity*size,0);
            double w=(.009+.046*seed(a))*size;
            int c=alpha(-1,gate(t,1.,.18));
            s.thread(o,b.x,b.y,b.z,d.x,d.y,d.z,w*.41,w,alpha(-1,0),c);
        }
    }
    /** A tube rather than crossed rectangles. The camera ribbon adds only the soft shoulder. */
    public static void ray(InkMesh o,Sight s,P from,P end,int k,double t,double r,double strength){
        if(r<.00002||strength<.001)return;
        P w=end.minus(from);
        if(w.length()<.001)return;
        P d=w.normalized(),x=d.cross(abs(d.y)>.94?X:UP).normalized(),y=x.cross(d);
        int c=alpha(-1,strength);
        o.select(1,k,t);
        P a=from.along(x,r),b=end.along(x,r);
        for(int j=1;j<=14;j++){
            double u=j/14.;P offset=x.mul(r*cos(u*TAU)).along(y,r*sin(u*TAU));
            P q=from.plus(offset),e=end.plus(offset);
            o.vertex(a.x,a.y,a.z,(j-1.)/14.,0,c);o.vertex(q.x,q.y,q.z,u,0,c);
            o.vertex(e.x,e.y,e.z,u,1,c);o.vertex(b.x,b.y,b.z,(j-1.)/14.,1,c);
            a=q;b=e;
        }
        o.select(2,k,t);
        s.thread(o,from.x,from.y,from.z,end.x,end.y,end.z,r*3.5,r*3.5,c,c);
        orb(o,s,k,t,from,r*.99);orb(o,s,k,t,end,r*.98);
    }
    private static void mark(InkMesh o,int k,double t,P v,double r,double a,boolean warning){
        if(a<.002||r<.003)return;
        o.select(warning?4:3,k,t);
        o.disk(v.x,v.y+.025,v.z,r/.624,warning?t*.38:-.4*t,alpha(-1,a));
    }
    private static void loop(InkMesh o,Sight s,int k,double t,P center,P spin,double r,double thickness,double brightness){
        if(r<.002||brightness<.001)return;
        P u=X.rotate(spin),v=new P(0,0,1).rotate(spin);
        int c=alpha(-1,brightness);
        o.select(k==3?13:6,k,t);
        P a=center.along(u,r);
        P n=new P(s.nx,s.ny,s.nz);
        P wa=n.cross(v).normalized();
        int segments=r>6.?128:72;
        for(int i=1;i<=segments;i++){
            double h=TAU*i/segments,sine=sin(h),cosine=cos(h);
            P d=u.mul(cosine).along(v,sine);
            P b=center.along(d,r),wb=n.cross(v.mul(cosine).along(u,-sine)).normalized();
            double w=thickness;
            o.vertex(a.x-wa.x*w,a.y-wa.y*w,a.z-wa.z*w,(i-1.)/segments,0,c);
            o.vertex(b.x-wb.x*w,b.y-wb.y*w,b.z-wb.z*w,(double)i/segments,0,c);
            o.vertex(b.x+wb.x*w,b.y+wb.y*w,b.z+wb.z*w,(double)i/segments,1,c);
            o.vertex(a.x+wa.x*w,a.y+wa.y*w,a.z+wa.z*w,(i-1.)/segments,1,c);
            a=b;wa=wb;
        }
    }
    public static void slam(InkMesh o,Sight s,double tick){
        if(tick<20)return;
        for(int j=0;j<7;j++){
            double age=tick-20*(1.265+j*.23);
            if(age< -3.5||age>10.7)continue;
            double size=1.125*gate(age,-.14,.78)*gate(age,9.6,7.55);
            double spread=(13+72*j)/16.;
            for(int i=0;i<3;i++){
                double a=toRadians(SLAM_ANGLE[i]);
                P d=new P(sin(a),0,-cos(a)),base=new P(2.625*(i-1),.047,-.5);
                P foot=base.along(d,spread);
                double light=gate(age,-3.5,-.45)*gate(age,9.74,5.9);
                P start=base.along(d,max(0,spread-4.5)),front=start.along(foot.minus(start),gate(age,-3.5,.05));
                P u=new P(d.z,0,-d.x);
                o.select(10,i,tick/20.);
                o.strip(start.x,.053,start.z,front.x,.053,front.z,u.x,0,u.z,.23,.21,alpha(-1,.44*light),alpha(-1,light));
                mark(o,i,tick/20.,foot,1.55,light,false);
                if(size<.01) continue;
                P cap=foot.add(0,30*gate(age,-.07,1.29),0);
                ray(o,s,foot,cap,i,tick/20.,size,1.);
                star(o,s,i,tick/20.,foot,3.22,light);
                star(o,s,i,tick/20.,cap,2.42,light);
                burst(o,s,i,age/10.,foot,2.2,13,557*i+21*j);
            }
        }
    }
    public static void sword(InkMesh o,Sight s,double tick) {
        if(tick<23||tick>145.6)return;
        P h=new P(104./16.,.071,-89./16.);
        double energy=gate(tick,24,25.5)*gate(tick,145.6,138.);
        double crash=unit((tick-24.)/10);
        star(o,s,0,tick/20.,h,5,energy*(1.-crash));
        burst(o,s,0,crash,h,4.5,25,45);
        mark(o,0,tick/20.,h,2.27+1.54*crash,energy*(.34+.65*(1.-crash)),true);
        for(int j=0;j<5;j++){
            int born=(int)round((1.54f+.91f*j)*20);
            double age=tick-born;
            if(age<0||age>18)continue;
            double env=gate(age,0,1.38)*gate(age,18.,14.5);
            double length=3.89*sqrt(env);
            if(length<=.001)continue;
            mark(o,0,tick/20.,h,2+age*.146,env*(1.-age/18.),false);
            for(int lane=0;lane<4;lane++){
                double a=PI*.5*lane;
                P d=new P(sin(a),0,cos(a)),n=new P(cos(a),0,-sin(a));
                P p=h.add(0,1.18,0).along(d,min(16.,age)*18./16.);
                P v=n.mul(length),q=p.minus(v),b=p.plus(v);
                o.select(11,0,tick/20.);
                o.strip(q.x,q.y,q.z,b.x,b.y,b.z,d.x,.06,d.z,1.73,1.73,alpha(-1,env),alpha(-1,env));
                s.thread(o,q.x,q.y,q.z,b.x,b.y,b.z,.64,.64,alpha(-1,env),alpha(-1,env));
                o.select(7,0,tick/20.);
                for(int i=0;i<15;i++){
                    int z=19*i+j*647+lane*6;
                    double cycle=(seed(z)+age*.15)%1;
                    P at=p.along(v,seed(z+4)*2.-1.).along(d,-cycle*2.48).add(0,.78*(seed(z+2)-.5)*cycle,0);
                    P tip=at.along(d,.71);
                    s.thread(o,at.x,at.y,at.z,tip.x,tip.y,tip.z,.004,.069,0,alpha(-1,env*sin(cycle*PI)));
                }
            }
        }
    }
    public static void pellet(InkMesh o,Sight s,double t,P point,P forward) {
        P tail=point.along(forward,-.75);
        o.select(2,2,t);
        s.thread(o,tail.x,tail.y,tail.z,point.x,point.y,point.z,.036,.182,0,-1);
        orb(o,s,2,t,point,.161);
        int count=6;
        for(int i=0;i<count;i++){
            double phase=TAU*i/count+t*7.;
            P v=point.along(forward,-i*.094).add(.115*cos(phase),.093*sin(phase),.029);
            star(o,s,2,t,v,.064,.64);
        }
    }
    public static void rotary(InkMesh o,Sight s,P v,double tick) {
        double energy=gate(tick,18,21)*gate(tick,103,100);
        if(energy<.001)return;
        double f=(tick-21.)*.6;
        star(o,s,2,tick/20.,v,.67,energy*(.54+.46*cos(f*TAU)));
    }
    public static void collision(InkMesh o,Sight s,double age) {
        if(age<0||age>=15.)return;
        double t=age/15.,d=gate(t,0,.41);
        for(int j=0;j<3;j++){
            double a=j*TAU/3.;
            loop(o,s,j,t,O,new P(86.,16*cos(a),12*sin(a)),.12+2.54*d,.351*(1.-t),gate(t,.9,.19));
            burst(o,s,j,t,O,3.0,18,554+j*631);
        }
        star(o,s,3,t,O,4.02,gate(t,.62,0.));
        // A short second front at the point of contact remains legible in profile.
        for(int i=0;i<16;i++){
            double a=i*TAU/16.,w=1.9*(.86+.23*seed(5*i));
            P end=new P(cos(a)*d*w,sin(a)*d*w,-.42*d);
            P start=end.mul(.56+.41*t);
            o.select(7,i%3,t);
            s.thread(o,start.x,start.y,start.z,end.x,end.y,end.z,.11*(1.-t),.026,alpha(-1,gate(t,.72,.29)),0);
        }
    }
    public static void lasers(InkMesh o,Sight s,P start,P end,int lane,double tick,boolean hit,P normal){
        double k=unit((tick-14.7)/1.4)*unit((73.6-tick)/3.4);
        double r=.18*unit((tick-4.8)/7.2)*unit((75.6-tick)/4.6);
        P axis=end.minus(start),d=axis.normalized();
        orb(o,s,lane,tick/20.,start,r);
        if(k<=.001)return;
        ray(o,s,start,end,lane,tick/20.,.15*k,1.);
        for(int j=0;j<3;j++) {
            double u=((tick-15.2)/12.4+j/3.)%1.;
            if(u>=0)star(o,s,lane,tick/20.,start.along(axis,u),.39,.79*k);
        }
        if(hit){
            star(o,s,lane,tick/20.,end,.64,k);
            o.select(7,lane,tick/20.);
            for(int i=0;i<15;i++){
                double v=(seed(947*i+14*lane)+.223*tick)%1;
                P dir=new P(seed(i+10)-.5,seed(i+20)-.5,seed(i+36)-.5);
                if(dir.dot(normal)<0)dir=dir.mul(-1);
                dir=dir.along(normal,.21).along(d,-.3);
                P v0=end.along(dir,1.04*v),v1=end.along(dir,1.29*v);
                s.thread(o,v0.x,v0.y,v0.z,v1.x,v1.y,v1.z,.038,.012,alpha(-1,k*(1-v)),alpha(-1,k*(1-v)));
            }
        }
    }
    private static P fusionPos(Score rig,int n,int k,double tick){
        return rig.pos(n,tick).plus(rig.pos(n+k,tick).rotate(rig.rot(n,tick)).mul(rig.size(n,tick)));
    }
    public static void fusion(InkMesh o,Sight s,Score rig,double tick,boolean orbs){
        for(int i=0;i<3;i++){
            int n=65+i*5;
            double t=tick/20.-.4-i*1.28;
            if(!orbs&&t>=1.47 && t<1.72){
                double b=(t-1.47)/.25;
                star(o,s,4,t,new P(dev.eotp.core.integration.holy.ConvergenceWave.landingX(i),.58,
                      dev.eotp.core.integration.holy.ConvergenceWave.landingZ(i)),2.44,1.-ease(b));
            }
            if(t<-.05||t>=1.475)continue;
            for(int j=1;j<=4;j++){
                double r=rig.size(n+j,tick)*(j==4?.365:.218)*rig.size(n,tick)*.5;
                if(r<.003)continue;
                P q=fusionPos(rig,n,j,tick);
                // The authored endpoint is the contact patch, not the centre of a sphere.
                if(j==4)q=new P(q.x,max(q.y,r+.065),q.z);
                if(!orbs&&j==4&&t>1.01){
                    for(int k=0;k<3;k++){
                        P last=q;
                        o.select(7,k,t);
                        for(int l=1;l<=12;l++){
                            double u=l/12.,a=t*16.-u*4.12+TAU*k/3.;
                            P zz=fusionPos(rig,n,4,max(tick-4.8*u,tick-(t-1.01)*20.));
                            P cur=zz.add(r*sin(a)*.44,max(0.,r+.065-zz.y)+r*cos(a)*.44,0);
                            s.thread(o,last.x,last.y,last.z,cur.x,cur.y,cur.z,r*.18*(1.05-u),r*.16*(1-u),alpha(-1,1.-u+.08),alpha(-1,1.-u));
                            last=cur;
                        }
                    }
                }
                if(!orbs)continue;
                o.select(0,j-1,t+1.);
                s.tile(o,q.x,q.y,q.z,r*2.22,r*2.22,0,-1);
            }
        }
    }
    private static P shot(P center,double a,double t){
        return center.add(cos(a)*5.25*t,(8.+87.*t-56.*t*t)/16.,sin(a)*5.25*t);
    }
    /** One spell of the nine-shot cycle. Start and end are already in the arena's frame. */
    public static void salvo(InkMesh o,Sight s,int i,double angle,P from,P end,double tick,boolean hasLock) {
        int k=i%3;
        double age=tick-60.-16.*i;
        if(age<0||age>68.||age>=20&&!hasLock)return;
        double t=tick/20.;
        if(age<40.) {
            boolean locked=age>=20;
            double charge=gate(age,0,2.2);
            double thickness=locked?.117:.084;
            int a=alpha(-1,charge*(locked?.89:.73));
            o.select(locked?9:8,k,t);
            s.thread(o,from.x,from.y,from.z,end.x,end.y,end.z,thickness,thickness,a,a);
            double w=1.58+.073*sin(age*.58);
            mark(o,k,t,end,w,charge*(locked?1.:.66),true);
            if(locked){
                mark(o,k,t,end,w*max(.06,(40.-age)/20.),.73,false);
                star(o,s,k,t,from,.81+.66*gate(age,20.,39.),.9);
            }
            orb(o,s,k,t,from,.22+.25*gate(age,20,40));
            return;
        }
        double dt=age-40.;
        double intensity=gate(dt,7.36,4.54);
        if(intensity>.001){
            ray(o,s,from,end,k,t,.384*intensity,1.);
            star(o,s,k,t,end,3.04,intensity);
            star(o,s,k,t,from,2.,intensity);
        }
        burst(o,s,k,dt/10.,end,2.45,20,171*i+10);
        mark(o,k,t,end,1.48+.064*dt,gate(dt,10.,2.),false);
        if(k==0 && dt<20) {
            P center=end.add(0,.9,0);
            for(int j=0;j<7;j++){
                double life=(dt-2.02*j)/5.84;
                if(life<0||life>1)continue;
                int n=791*i+j*31;
                double theta=seed(n+4)*TAU,phi=(seed(n+5)-.5)*1.25;
                P d=new P(cos(theta)*cos(phi),sin(phi),sin(theta)*cos(phi));
                P offset=center.add(0,.32*sin(theta*3),0);
                P tip=offset.along(d,2.56*gate(life,-.04,.20)),tail=offset.along(d,-2.51*gate(life,1.,.87));
                int c=alpha(-1,gate(life,.99,.41));
                o.select(10,0,t);
                s.thread(o,tail.x,tail.y,tail.z,tip.x,tip.y,tip.z,.318,.318,c,c);
                star(o,s,0,t,offset,.51,1.-life);
            }
        }
        if(k==1&&dt>=2&&dt<10){
            for(int j=0;j<9;j++){
                double a=angle+j*TAU/9.;
                P tip=end.along(new P(cos(a),.1,sin(a)),(66.+j%3*14)/16.);
                ray(o,s,end.add(0,.25,0),tip,1,t,.109*gate(dt,10.,5.),1.);
                star(o,s,1,t,tip,.81,gate(dt,9.,5.));
            }
        }
        if(k==2&&dt<27.)for(int j=0;j<3;j++){
            double a=angle+TAU*j/3.;
            P body=shot(end,a,dt/20.);
            P tail=shot(end,a,max(0.,(dt-4.)/20.));
            double size=.65*gate(dt,27.,23.)*gate(dt,-1.,3.);
            o.select(2,2,t);
            s.thread(o,tail.x,tail.y,tail.z,body.x,body.y,body.z,.01,size*1.22,0,-1);
            orb(o,s,2,t,body,size);
            loop(o,s,2,t,body,new P(57.*cos(a),88.*sin(a),92.*t),size*1.15,.084,.97);
            loop(o,s,2,t,body,new P(-62.*cos(a*2.),-78.*sin(a),-93.*t),size*1.28,.047,.65);
        }
    }
    private static void domePoint(InkMesh o,Sight s,P center,double a,double h,double radius) {
        double x=cos(h)*sin(a),y=sin(h),z=cos(h)*cos(a);
        double u=x*s.ax+y*s.ay+z*s.az, v=x*s.bx+y*s.by+z*s.bz;
        o.vertex(center.x+radius*x,center.y+radius*y,center.z+radius*z,.5+.4095*u,.5+.4095*v,-1);
    }
    /** The field persists across boss attacks. The orbit clock intentionally does not reset with the volley. */
    public static void eclipse(InkMesh o,Sight s,Score rig,double tick,double orbit){
        double t=tick/20.;
        for(int i=0;i<3;i++){
            int j=i*2;
            P center=rig.pos(j+1,orbit);
            double r=rig.size(j+1,orbit)/16.;
            P angles=rig.rot(j+1,orbit);
            P body=rig.pos(j,orbit);
            loop(o,s,i,t,center,angles,r,.24,.94);
            if(r>1.1)loop(o,s,i,t,center,angles,r-.215,.057,.72);
            double b=rig.size(j,orbit)/16.;
            if(b<.002)continue;
            if(orbit>42.&&r>1.2){
                // Short ion wake follows the actual orbit. Never jumps across the loop boundary.
                double a=orbit>64?64.+(orbit-64.)%(TAU*20./.9):orbit;
                P prev=body;
                o.select(7,i,t);
                for(int l=1;l<=10;l++){
                    double dt=.52*l,st=a-dt;
                    if(tick>69&&st<64.)st+=TAU*20./.9;
                    P q=rig.pos(j,max(0,st));
                    if(q.minus(prev).length()<1.42) {
                        s.thread(o,prev.x,prev.y,prev.z,q.x,q.y,q.z,b*.51*(1.1-l*.10),b*.5*(1.-l*.1),
                            alpha(-1,.77*(1.1-l*.1)),alpha(-1,.70*(1.-l*.1)));
                    }
                    prev=q;
                }
            }
            orb(o,s,i,t,body,b);
            star(o,s,i,t,body,b*3.,.58);
        }
        if(tick<234.||tick>317.)return;
        P sun=rig.pos(7,tick),base=rig.pos(9,tick);
        double umbra=rig.size(7,tick)/16.;
        if(umbra>.002){
            double a=umbra/.751;
            o.select(14,3,t);
            s.tile(o,sun.x,sun.y,sun.z,a,a,0,-1);
        }
        double rim=rig.size(6,tick)/16.;
        if(rim>.01){
            loop(o,s,3,t,sun,rig.rot(6,tick),rim,.302,1.);
            double spread=rig.size(12,tick)/16.;
            for(int i=0;i<32;i++){
                double phi=i*2.399963+.4*t, len=spread*(1.23+seed(57*i+3)*.64);
                P d=new P(cos(phi)*s.ax+sin(phi)*s.bx,cos(phi)*s.ay+sin(phi)*s.by,cos(phi)*s.az+sin(phi)*s.bz);
                P g=sun.along(d,.965*rim),p=sun.along(d,len*(.97+.075*sin(t*11.+i)));
                o.select(16,i%3,t);
                s.thread(o,g.x,g.y,g.z,p.x,p.y,p.z,.104,.012,alpha(-1,.89),0);
            }
        }
        mark(o,3,t,rig.pos(8,tick),rig.size(8,tick)/16.,.95,true);
        double beam=rig.size(11,tick);
        if(beam>.008){
            ray(o,s,base,sun,3,t,.81*beam,1.);
            star(o,s,3,t,base,5.*beam,1.);
        }
        double hit=rig.size(9,tick)/16.;
        if(hit>.002){
            o.select(15,3,t);
            for(int i=0;i<32;i++)for(int k=0;k<10;k++){
                double a=i*TAU/32.,b=(i+1)*TAU/32.,h=k*PI*.05,g=(k+1.)*PI*.05;
                domePoint(o,s,base,a,h,hit);domePoint(o,s,base,b,h,hit);
                domePoint(o,s,base,b,g,hit);domePoint(o,s,base,a,g,hit);
            }
            loop(o,s,3,t,base,O,rig.size(10,tick)/16.,.19,1.);
        }
        for(int j=0;j<2;j++){
            double u=(tick-(283+8*j))/14.;
            if(u<0||u>=1)continue;
            loop(o,s,3,t,base,O,6.*(1.-pow(1-u,3)),.41*(1-u),1.-u);
            burst(o,s,3,u,base,7.,33,2311+j);
        }
    }
}
