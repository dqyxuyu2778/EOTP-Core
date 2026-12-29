package dev.eotp.core.integration.voidschool;

import static java.lang.Math.*;
import static dev.eotp.core.integration.voidschool.SpaceSlashField.*;
import dev.eotp.core.integration.voidschool.SpaceSlashField.P;

/**
 * Extra ice geometry for the frost colorway. Everything is deterministic in cast space and
 * continuous at fractional frames. Lengths are in blocks; no per-particle world entities.
 */
final class FrostBloom {
    private static final int HORN=22, FLECK=23, TWINKLE=24, RIME=25, FOG=26,
            GLOBE=27, HALO=28, STRAKE=29, PIN=30, LACE=31, PIECE=32, SPLIT=33;
    private static final P LIGHT=new P(.46,.84,-.30).unit();
    private static final P RIMLIGHT=new P(-.75,.46,.62).unit();
    private static final double GOLD=2.39996323;
    private final SpaceSlashField s;
    private final double t;
    private final boolean solid;
    private FrostBloom(SpaceSlashField a){s=a;t=a.t;solid=a.pass==CORE;}
    private static double rnd(int id,int channel){return noise(id*883+channel*3767+27);}
    private static double rand(int i,int j){return rnd(i,j)*2-1;}
    private static double wave(double x){return .5+.5*cos(x);}
    private double pulse(double a,double b,double c,double d){return s.gate(a,b,c,d);}
    private static double ease(double x){return 1-pow(1-sat(x),3);}
    private static P ground(P p){return new P(p.x(),max(.012,p.y()),p.z());}
    private static P radial(double angle){return new P(cos(angle),0,sin(angle));}
    private static P perpendicular(P axis) {
        return (abs(axis.y())>.89 ? Z : Y).cross(axis).unit();
    }
    private static P twist(P u,P v,double theta){return u.mul(cos(theta)).move(v,sin(theta));}
    // Shade is derived from the face orientation. The integer part of U stores material
    // variation, independent of time. All face vertices see the same band and texture seed.
    private void plane(int mat,P b,P c,P tip,P n,int seed,double value,double shine) {
        // Clamp each shared corner once to the local ground, including the chipped basal faces.
        if(b.y()<.012)b=ground(b);
        if(c.y()<.012)c=ground(c);
        if(tip.y()<.012)tip=ground(tip);
        if(b.y()<=.012 && c.y()<=.012 && tip.y()<=.012)return;
        double key=max(0,n.dot(LIGHT)), field=max(0,n.dot(RIMLIGHT));
        double view=abs(n.dot(s.normal));
        double spec=pow(abs(n.dot(s.normal.add(LIGHT).unit())),11);
        double tone=.061+.475*key+.216*field+.113*(1-view)+.23*spec+
                .17*rnd(seed,17)+.179*shine+value;
        int steps=(int)round(sat(tone)*127);
        float x=((seed&31)*128+steps)*2;
        int tag=s.tag(mat,1);
        s.point(b,x,0,tag);s.point(c,x+1,0,tag);
        s.point(tip,x+.5,1,tag);s.point(tip,x+.5,1,tag);
    }
    /** A slanted, chipped crystal with a broken ridge, unequal facets and an off-centre apex. */
    private void spire(P foot,P travel,double width,int seed,double heat,boolean root) {
        if(!solid || width<.0022 || travel.dot(travel)<.00005)return;
        P axis=travel.unit();
        P r=perpendicular(axis), v=axis.cross(r);
        P tip=foot.add(travel);
        double phase=TAU*rnd(seed,41);
        int faces=width>.14?6:4;
        P last=null, lastDir=null, lowLast=null;
        double len=sqrt(travel.dot(travel));
        for(int k=0;k<=faces;k++){
            int id=k%faces;
            double a=phase+(id+.134*rand(seed,id+81))*TAU/faces;
            P side=r.mul(cos(a)).move(v,sin(a)*.78);
            double h=.27+.117*rand(seed,id+68)+.055*sin(a+phase);
            P next=foot.move(travel,h).move(side,width*(.90+.18*rand(seed,id+1)));
            if(root)next=ground(next);
            boolean base=root&&foot.y()<.043;
            double basal=width*(.51+.21*rand(seed,id+2));
            P low=base?new P(foot.x()+side.x()*basal,.012,foot.z()+side.z()*basal):foot;
            if(root)low=ground(low);
            if(k>0) {
                P n=side.add(lastDir).unit();
                int ix=seed*7+k;
                double off=width/len;
                P upper=n.move(axis,1.54*off).unit();
                P lower=n.move(axis,-2.7*off).unit();
                plane(HORN,last,next,tip,upper,ix,0,heat);
                if(base){
                    P across=last.mix(low,.51).move(n,.09*width);
                    plane(HORN,next,last,across,lower,ix+47,.064,heat*.61);
                    plane(HORN,low,next,across,lower,ix+41,-.064,heat*.73);
                    plane(HORN,last,lowLast,across,lower,ix+3,.024,heat*.86);
                    plane(HORN,lowLast,low,across,lower,ix+9,.072,heat*.88);
                }else plane(HORN,next,last,foot,lower,ix+47,-.10,heat*.68);
            }
            last=next;lastDir=side;lowLast=low;
        }
    }
    /** Loose tetrahedral chips have an actual depth silhouette even when viewed from the rear. */
    private void chip(P center,P dir,double w,double len,double tilt,int seed,double light) {
        if(!solid||w<.003||len<.006)return;
        P axis=dir.unit(), u=perpendicular(axis), v=axis.cross(u);
        P a=twist(u,v,tilt),b=axis.cross(a);
        P head=center.move(axis,.68*len).move(a,.13*w);
        P base=center.move(axis,-.32*len).move(b,-w*.41);
        P l=base.move(a,-.76*w);
        P r=base.move(a,.93*w).move(axis,len*.15);
        P m=base.move(b,w*1.32).move(axis,-len*.16);
        if(min(min(l.y(),r.y()),min(head.y(),m.y()))<.013){
            head=ground(head);l=ground(l);r=ground(r);m=ground(m);
        }
        plane(PIECE,l,r,head,b.mul(-1),seed,.09,light);
        plane(PIECE,r,m,head,a.move(b,.5).unit(),seed+1,-.06,light);
        plane(PIECE,m,l,head,b.move(a,-1.35).unit(),seed+2,.14,light);
        plane(PIECE,r,l,m,axis.mul(-1),seed+3,-.09,light);
    }
    private void glimmer(P p,double size,double alpha,double angle){
        if(solid||alpha<.008||size<.005)return;
        P x=twist(s.right,s.up,angle).mul(size);
        s.quad(TWINKLE,p,x,s.normal.cross(x).mul(1.18),alpha);
    }
    private void mote(P p,double size,double alpha,double a) {
        if(solid||alpha<.01||size<.002)return;
        P x=twist(s.right,s.up,a).mul(size);
        s.quad(PIN,p,x,s.normal.cross(x).mul(1.54),alpha);
    }
    private void cloud(P p,double w,double h,int seed,double alpha,double a){
        if(solid||alpha<.014||w<.001||h<.001)return;
        P x=twist(s.right,s.up,a);
        P y=s.normal.cross(x);
        // Offset as an integer, decoded in the shader, so each wisp has a stable interior.
        int tint=s.tag(FOG,alpha);
        double u=(seed&31)*2;
        P lo=p.move(y,-h),hi=p.move(y,h);
        s.point(lo.move(x,-w),u,0,tint);s.point(lo.move(x,w),u+1,0,tint);
        s.point(hi.move(x,w),u+1,1,tint);s.point(hi.move(x,-w),u,1,tint);
    }
    // A plume of granular snow and angular ice, accelerated on release and sliding down under gravity.
    private void spray(P origin,P direction,double elapsed,double length,double spread,double life,
                       int seed,int count,double size){
        if(elapsed<0||elapsed>life*1.39)return;
        P d=direction.unit(),u=perpendicular(d),v=d.cross(u);
        for(int k=0;k<count;k++){
            int j=seed+k*43;
            double age=(elapsed-rnd(j,2)*life*.17)/(life*(.64+.48*rnd(j,19)));
            if(age<0||age>=1)continue;
            double a=k*GOLD+rnd(j,1);
            P lateral=twist(u,v,a);
            P ray=d.move(lateral,spread*(.20+1.13*rnd(j,4))).unit();
            double dist=length*(.26+.79*rnd(j,5))*(.04+1.56*age-.60*age*age);
            double fall=length*(.18+.65*rnd(j,8))*age*age;
            P p=origin.move(ray,dist).move(Y,-fall);
            if(p.y()<.012)continue;
            double strength=ramp(0,.08,age)*ramp(1.,.58,age);
            double scale=size*strength*(.35+.80*rnd(j,6));
            double spin=a+age*(2+5*rnd(j,21));
            if(solid){
                if(k%3==0)chip(p,ray.move(Y,-age*.67).move(lateral,.37*sin(spin)),
                    scale*(.13+.23*rnd(j,15)),scale*(1.3-.51*age),spin,j,1-age);
            }else{
                if(k%5==0)glimmer(p,.54*scale,strength*pow(wave(1.47*spin),5),.22*spin);
                if(k%3!=0)mote(p,.096*scale+.005,strength*(.58+.42*rnd(j,7)),spin);
                if(k%4==2){
                    P tail=ground(p.move(ray,-min(dist,scale*2.83)));
                    s.line(FLECK,tail,p,scale*.106,strength*(1-age));
                }
            }
        }
    }
    /** Cold air rolls low and separates into puffs with different rise and drift times. */
    private void breath(P foot,double radius,double age,double strength,int seed,int count){
        if(solid||strength<=.004||age<0)return;
        for(int i=0;i<count;i++){
            int j=seed+i*7;
            double u=(age/(44+35*rnd(j,8))+rnd(j,5))%1;
            double step=(i%2==0?1:-1)*(.02+.66*u+.30*rnd(j,4));
            double scale=radius*(.27+.46*u+.12*rnd(j,3));
            double lift=radius*(.108+(.12+.37*rnd(j,1))*u*u);
            P q=foot.move(X,step*radius).move(Y,lift).move(Z,(rnd(j,2)-.85)*radius*.75);
            cloud(q,scale,scale*.66,j,.64*strength*sin(u*PI),rand(j,2)*.43);
        }
    }

    // The near and far walls of a crest are generated in their own ground planes, never a card.
    private void frostFloor(P p,double radius,double strength,int seed) {
        if(solid||strength<.005)return;
        double a=rnd(seed,5)*TAU;
        P head=radial(a),side=head.cross(Y);
        s.quad(RIME,p.move(Y,.012),head.mul(radius),side.mul(radius),.88*strength);
    }
    /** Frozen bloom on first contact, with small splinters thrown off the guard. */
    private void waking(){
        if(t<27||t>214)return;
        double pressure=pulse(28,33,171,189);
        P root=new P(.15,.016,.021);
        double a=t-53;
        double cold=ramp(53,65,t)*ramp(199,181,t);
        double rise=ramp(38,73,t);
        frostFloor(root,.29+.93*rise+.71*ramp(108,179,t),pressure,88);
        breath(root,.87+.48*rise,t-29,pressure*.86,114,9);
        if(a<0)return;
        if(a<41){
            P pommel=s.guard.move(s.normal,.52);
            spray(pommel,Y.move(X,.32),a,1.19,2.61,30,497,55,.108);
            if(!solid)s.billboard(HALO,pommel,.5,.45,.58*ramp(65,54,t));
        }
        // Broken frozen rosette across the floor. Leave the silhouette of the hands clear.
        for(int i=0;i<12;i++){
            double angle=.3+TAU*(i+.16*rand(i,33))/12;
            P dir=radial(angle);
            double grow=ease((a-i*.47)/11.)*ramp(200,181,t);
            double radius=.63+.35*rnd(i,5)+.20*rise;
            P p=root.move(dir,radius);
            double h=(.09+.36*rnd(i,503))*grow*(dir.z()<-.04?.41:1.08);
            if(solid) {
                spire(p,dir.mul(h*.81).move(Y,h),.18*h,i+504,ramp(180,116,t),true);
                spire(p.move(X,.07),dir.mul(h*.49).move(Y,h*.53),h*.17,724+i,.54,true);
            } else {
                mote(p.move(Y,h*(1.1+.41*wave(i+t*.086))),.018,cold*wave(i+t*.086),angle);
            }
        }
        if(t>=180.98)return;
        // A pea of trapped light gathers above the tsuba; a thin shell fills in around it.
        P ball=s.guard.move(s.normal,.638).move(Y,.032);
        double condensation=pulse(68,105,170,181);
        double r=(.046+.117*condensation)*ramp(53,68,t)*ramp(181,175,t);
        if(!solid&&r>.002){
            s.billboard(HALO,ball,r*2.05,r*2.05,.38+.35*condensation);
            s.billboard(GLOBE,ball,r*1.12,r*1.12,condensation*.87);
        }
        if(t<62)return;
        // Short crescent of ice flowing in the same axial plane as the wind.
        double curl=pulse(61,108,173,181);
        for(int i=0;i<37;i++){
            int j=i*11+7;
            double speed=.023+.003*rnd(j,40)+.027*ramp(110,180,t);
            double u=(rnd(j,73)+t/(112.+rnd(j,6)*65))%1;
            double az=i*GOLD+speed*(t-61);
            double gap=(.80+1.07*rnd(j,11))*(.98-.48*u);
            double y=.13+.42*u+.29*sin(az+.33)+.52*u*rnd(j,26);
            P pt=root.move(radial(az),gap).move(Y,max(.055,y));
            double sz=sin(PI*u)*curl*(.019+.103*rnd(j,4));
            P tangent=radial(az+PI/2).move(Y,.31+.12*cos(az));
            if(solid&&i%3==0)chip(pt,tangent,.22*sz,sz*1.34,az,j,.83);
            if(!solid){
                if(i%3!=0)mote(pt,sz*.114,curl*.92,az);
                else s.line(FLECK,pt.move(tangent,-sz*2.7),pt,.016,curl*.68);
                if(i%7==0)glimmer(pt,sz*.93,curl*pow(wave(.17*t+i),6),-az*.23);
            }
        }
    }
    /** A compressed shock of frozen splinters opens from the trail as the blade leaves its socket. */
    private void dash(){
        if(t<180||t>209)return;
        double q=pulse(180,181,185.7,190);
        if(q>.001){
            P at=s.feet.move(Y,.583).move(X,-.64).move(Z,.38);
            P rear=X.mul(-1);
            if(!solid){
                cloud(at.move(X,-.78),1.51,1.10,883,.94*q,.44);
                s.billboard(HALO,at,.80,.72,.78*q);
            }
            for(int i=0;i<25;i++){
                double a=i*GOLD;
                P dir=rear.move(Y,.76*sin(a)).move(Z,.77*cos(a)).unit();
                double len=(.42+(i%6==0?1.81:1.03)*rnd(i,25))*q;
                P base=at.move(Y,sin(a)*.24).move(Z,cos(a)*.21);
                P goal=ground(base.move(dir,len));
                if(solid){
                    spire(base,goal.move(base,-1),q*(.048+.13*rnd(i,40)),i+1501,.96,true);
                } else s.line(STRAKE,goal.move(dir,.64),base,.077*q,.72*q);
            }
        }
        spray(new P(-.07,.58,.11),new P(-.7,.7,.1),t-180,3.51,1.25,23.,931,72,.203);
    }

    // x, z, height, horizontal lean, z lean, relative width, bloom, break.
    private static final double[][] RIDGE = {
        {-.81, .17, 1.92, -.81, .17,.15,181,491},
        { .17, .65, 2.46, -.48, .13,.185,182,490},
        { .86,-.45,  .91, -.84,-.38,.19,184,493},
        {1.70, .75, 1.50, -.18, .09,.185,186,488},
        {2.56, .51, 3.65, -.55, .19,.192,188,486},
        {3.33,-.71, 1.89, -.16,-.18,.165,190,486},
        {4.07, .97, 2.68,  .22, .16,.184,191,485},
        {4.71,-.45,  .84,  .67,-.1,.198,193,487},
        {5.40, .31, 1.84,  .41, .27,.182,195,489},
        {6.13,-.42, 1.05,  .95,-.1,.178,196,491},
        {6.91, .63,  .63,  .42, .1,.200,198,492}
    };
    private void ridge(){
        if(t<181)return;
        for(int i=0;i<RIDGE.length;i++){
            double[] spec=RIDGE[i];
            P root=new P(spec[0],.015,spec[1]);
            double height=spec[2],width=height*spec[5],start=spec[6],end=spec[7];
            double time=t-start;
            if(time<0)continue;
            int seed=i*979+129;
            double lift=ease(time/(6.25+4.11*height))*(1+.058*exp(-pow((time-9.7)/4,2)));
            double charge=ramp(449,end,t);
            double stay=pulse(start,start+3,end,end+10.);
            double brightness=.165+.4*charge+.82*ramp(26,2,time);
            double shine=ramp(end-12,end+1,t);
            double age=t-end;
            P axis=new P(spec[3],1,spec[4]);
            double life=ramp(34,4,age);
            if(life<=.001)continue;
            // Crown and two tapered satellites are stratified by height, not uniformly repeated.
            for(int k=0;k<5;k++){
                int key=seed+k*29;
                double move=(k%2==0?1:-1);
                double scale=switch(k){case 0->1;case 1->.62;case 2->.52;case 3->.34;default->.27;};
                double h=(k==0?lift:ease((time-k*1.18)/(6+height*2.03)))*height*scale;
                if(h<.006)continue;
                P d=k==0?axis:axis.move(X,move*(.45+.51*rnd(key,53))).move(Z,.88*rand(key,17));
                P center=root.move(X,k==0?0:width*move*(.40+.82*rnd(key,6)))
                        .move(Z,k==0?0:width*rand(key,7));
                double w=width*scale*(k==0?1.:1.09)*ramp(0,2,time);
                // Fracture starts from the base. The upper shard retains position and angular momentum.
                double split=ramp(0,4,age-k*.43);
                P mid=center.move(d,h*.37);
                if(split<=.001) {
                    spire(center,d.mul(h),w,key,brightness+shine,true);
                }else{
                    double speed=max(0.,age-k*.43)*.059;
                    double side=signum(spec[0]-3.71);
                    double splay=side*(1.61+2.71*rnd(key,11));
                    P delta=new P(splay*speed,(2.11+2.01*rnd(key,13))*speed-2.68*speed*speed,rand(key,41)*2.7*speed);
                    double spin=speed*rand(key,59)*2.0;
                    P tilted=d.mul(cos(spin)).move(X,sin(spin)).move(Z,sin(spin*1.2)*.41);
                    P c=center.mix(mid,split).add(delta);
                    P b=tilted.mul(h*(1.-.37*split)*life);
                    if(c.y()>.012 && c.add(b).y()>.04)
                        spire(c,b,w*(1.-.41*split)*life,key,.55+life,true);
                    if(split<.99)spire(center,d.mul(h*.42*(1.-split)),w*(1.-split),key+53,1.32,true);
                }
                if(!solid&&k<=2&&stay>.002){
                    P tip=center.move(d,h);
                    double shine0=pow(wave(t*.151+3.4*i+k*.98),8);
                    glimmer(tip.move(s.normal,.043),(.104+.046*h)*(.68+.73*charge),
                           (.83*shine0+.21*charge)*stay,rand(key,50)*.63);
                    if(k==0){
                        s.billboard(HALO,mid.move(s.normal,.14),w*2.4,w*3.5,stay*(.16+.13*charge));
                        if(time<26.)s.line(STRAKE,tip.move(d,.25*h),center,w*.93,ramp(26.,5.,time)*.71);
                    }
                }
            }
            if(time<48) spray(root,new P(spec[3]*.6,1,spec[4]),time,height*.88+.68,1.17,29.,seed,36,.093+.038*height);
            if(age>=0) spray(root.move(Y,height*.37),new P(signum(spec[0]-3.5)*.74,1,spec[4]),age,
                    2.8+height*1.21,1.57,37.,seed+77,41,.241+.053*height);
            if(!solid) {
                double a=ramp(0,7,time)*ramp(36,18,age);
                frostFloor(root,width*2.5+.45,a,seed);
                breath(root,.60+.32*height,time,.70*a,seed,5);
                s.billboard(HALO,root.move(Y,.30),.63+width,.52+width,a*(.22+.18*shine));
                double e=4.+t*.25+i;
                for(int n=0;n<9;n++){
                    double run=(n/9.+t*.012)%1;
                    P pt=root.move(X,(.5+.83*run)*cos(GOLD*n+i)).move(Y,.27+(height+.25)*run).move(Z,.82*sin(n+i));
                    mote(pt, .012+.02*rnd(n+i,16),.85*a*sin(PI*run)*(.6+.4*wave(e+n)),e+n*GOLD);
                }
            }
        }
    }

    /** The ribbon and the crystal comb share the exact same edge vertices and hand timing. */
    static void curlEdge(SpaceSlashField s,int j,int steps,P prev,P next,P prevIn,P in,P ray,P side,double open,double turn){
        double u=j/(double)steps;
        double fade=pow(max(0,sin(u*PI)),.46)*open;
        if(fade<=.003)return;
        P n=ray.unit(), dir=next.move(prev,-1).unit();
        if(s.pass==HAZE){
            // Only feather the OUTSIDE. Sharing the same rim stops the lacy, luminous
            // outline punching train-track gaps in the solid part of the crescent.
            int k=s.tag(LACE,open*.51);
            double u0=(j-1.)/steps;
            double k0=.11+.19*sin(PI*u0);
            double k1=.11+.19*sin(PI*u);
            s.point(prev,u0,0,k);
            s.point(next,u,0,k);
            s.point(next.mix(in,-k1),u,1,k);
            s.point(prev.mix(prevIn,-k0),u0,1,k);
        }
        FrostBloom ice=new FrostBloom(s);
        double plume=(.36+.68*wave(12.*u+.21*(s.t-271)))*fade;
        double scale=.16+.37*rnd(j,77)+.27*plume;
        double angle=sin(u*TAU*1.63+s.t*.16);
        double tail=scale*(.24+.87*plume)*(.94-.10*turn);
        double push=.12+.39*rnd(j,9);
        P base=next.move(n,-.061-.145*rnd(j,33)).move(side,.059*rand(j,24));
        P vector=dir.move(n,push).move(side,.13*angle).unit();
        P point=base.move(vector,tail);
        // Secondary slivers point along the inner curl, offset from the core in depth.
        if(u>.055 && u<.83 && j%3==1){
            P ref=in.mix(next,.22+.256*rnd(j,61));
            double length=(.24+.56*rnd(j,132))*plume;
            P top=ref.move(dir,-length).move(n,-.042*fade).move(side,.117*fade);
            if(top.y()>.074 && ref.y()>.06)ice.spire(ref.move(side,.07),top.move(ref,-1).move(side,-.07),
                .14*length,j+312,.72,false);
        }
        if(base.y()>.042&&point.y()>.052){
            if(ice.solid){
                if(j%2!=0||plume>.59)
                    ice.spire(base,vector.mul(tail),(.040+.085*rnd(j,55))*fade,j*9+511,.86,false);
                if(j%3==0&&plume>.23)
                    ice.spire(next.move(side,.018),vector.move(n,.126).mul(tail*.82),.041*fade,j+308,.65,false);
            }else{
                if(j%4==0){
                    ice.cloud(next.move(side,-.11),.36,.18,j+16,.53*plume,atan2(dir.dot(s.up),dir.dot(s.right)));
                    s.line(STRAKE,base.move(dir,-.29),point,.082,.83*plume);
                }
                if(j%5==1)ice.glimmer(point,.094*fade,.74*plume,.2*j);
            }
        }
        // The outer pieces peel away tangentially through depth.
        double age=(s.t-268-rnd(j,6)*4.)/24.;
        if(age<=0||age>=1)return;
        double h=fade*ramp(0,.14,age)*ramp(1,.45,age);
        P pt=next.move(n,.02+(.23+1.06*rnd(j,2))*age)
                .move(side,age*rand(j,74)*1.23).move(dir,age*(.42+.43*rnd(j,8))).move(Y,-.53*age*age);
        if(pt.y()>.03){
            if(ice.solid&&j%2==0){
                double run=(.073+.19*rnd(j,19))*h;
                ice.chip(pt,dir.move(n,.61*rnd(j,10)),run*.21,run,age*8.+j,j+410,.88);
            }else if(!ice.solid){
                ice.mote(pt,.014+.007*rnd(j,7),h,.13*j);
                if(j%4==1)s.line(FLECK,pt.move(dir,-.236),pt,.012,h);
            }
        }
    }

    private void turn(){
        if(t<264||t>326)return;
        P p=new P(10.01,.022,.04);
        double k=pulse(268,275,285,324);
        frostFloor(p,1.67,k,21);
        if(t<300&&t>269){
            spray(p,new P(.58,1,.32),t-269,1.20,1.60,22.,622,55,.126);
            breath(p,1.23,t-268,.83*k,33,6);
        }
        // A translated fan at the low end of the cut right before the blade clears the head.
        P root=new P(9.60,.025,.055);
        double swell=pulse(279,284,290,317);
        if(swell>.01){
            for(int i=0;i<13;i++){
                double a=i*GOLD+1.07;
                double h=(.19+.48*rnd(801+i,11))*swell;
                P d=new P(.91+.60*cos(a),.27+.81*sin(a*.71)*sin(a*.71),.88*sin(a));
                P base=root.move(X,.35*rnd(i,1)).move(Z,.54*rand(i,5));
                spire(base,d.mul(h),.147*h,787+i,.73,true);
                if(!solid&&i%3==0)cloud(base.move(Y,.082),.42,.27,i,swell*.51,-.12*i);
            }
        }
        spray(root,new P(.94,.93,.12),t-280,1.72,1.30,25.,470,42,.127);
    }

    /** A small cathedral of icicles is suspended on both sides of the return gesture. */
    private static final double[][] SUSPENDED={
        { 1.89,1.97,.64,1.34,.174,318,481},
        { 1.40,2.42,.83,.72,.106,344,478},
        { 2.35,2.33,.76, .87,.140,366,483},
        {-2.02,2.30,1.18,1.00,.161,332,480},
        {-1.44,1.58,.75, .75,.090,358,484},
        {-2.23,2.16,.53,1.46,.184,380,479}
    };
    private void icicles(){
        if(t<310||t>511)return;
        for(int i=0;i<SUSPENDED.length;i++){
            double[] spec=SUSPENDED[i];
            double delay=t-spec[5],drop=t-spec[6];
            if(delay<0)continue;
            int seed=821+i*59;
            double form=ease(delay/31.)*ramp(14,7,drop);
            double gloss=ramp(405,475,t);
            double h=spec[3]*form*(1+.057*sin(.081*t+i*4.));
            double w=spec[4]*form;
            double plunge=ramp(0,9,drop);
            P p=new P(8.6875+spec[0]+.034*sin(.076*t+i),
                 spec[1]+.063*sin(.070*t+2.4*i)+.15*gloss,spec[2]+.10*sin(.052*t+i));
            p=p.move(Y,-plunge*spec[1]*1.11+.096*gloss).move(X,-.87*plunge*spec[0]);
            if(h>0 && p.y()>.036){
                for(int k=0;k<9;k++){
                    int a=seed+k*71;
                    double phi=k*GOLD+t*.007;
                    P dir=radial(phi);
                    double length=k==0?h:h*(.24+.44*rnd(a,8));
                    P foot=k==0?p:p.move(dir,w*(.53+.48*rnd(a,3))).move(Y,w*.54*rand(a,2));
                    P end=foot.move(Y,-length).move(dir,(k==0?.23:.48)*w*rand(a,4));
                    end=ground(end);
                    spire(ground(foot),end.move(ground(foot),-1),w*(k==0?.93:.25+.26*rnd(a,11)),a,.27+gloss*.55,false);
                    if(k%2!=0)
                        spire(foot.move(Y,-w*.15),dir.mul(w*.84).move(Y,w*(.26+.53*rnd(a,14))),
                                w*.26,seed+k,.82,false);
                    if(!solid){
                        if(k==0){
                            glimmer(end,.072*form,(.94*pow(wave(.13*t+i*2),7)+gloss*.31)*form,.39*phi);
                            s.billboard(HALO,foot,w*2.5,w*2.26,.83*form);
                        }
                        if(k<=4){
                            P b=foot.move(dir,.51*w);
                            double z=(.31+.52*rnd(a,31))*(1.+gloss*.66);
                            s.line(STRAKE,b.move(Y,z),b.move(Y,-.14),(.16+.30*rnd(a,5))*w,
                                    form*(.32+.63*gloss));
                        }
                    }
                }
                if(!solid) {
                    for(int k=0;k<4;k++){
                        double phi=k*GOLD+t*.013;
                        P head=p.move(radial(phi),w*.92);
                        cloud(head,w*1.53,w*1.71,seed+k,.53*form,.58*cos(phi));
                    }
                    for(int k=0;k<12;k++){
                        double id=(t/(33+24*rnd(seed,k))+rnd(seed,k+27))%1.;
                        P f=p.move(X,rand(seed,k+40)*w*1.62).move(Y,-h*(id-.12+id*id*.42)).move(Z,.85*w*rand(seed,k+61));
                        if(f.y()>.014)mote(f,.008+.012*rnd(k,15),sin(PI*id)*form,.19*t+k);
                    }
                }
            }
            if(drop>=6){
                P at=new P(8.69+spec[0]*.39,.019,spec[2]);
                spray(at,Y.move(X,.74*signum(spec[0])),drop-6,1.38,1.18,20,seed,28,.165);
            }
        }
    }
    private void sheath(){
        if(t<292||t>512)return;
        icicles();
        if(t>483)return;
        double chill=pulse(293,313,471,483);
        P seal=new P(8.69,.013,.07);
        frostFloor(seal,.82+.34*ramp(296,388,t),chill*.92,884);
        breath(seal,.73+.39*ramp(329,465,t),t-294,chill*.83,700,7);
        P socket=t<329?s.blade(31.4-3.35*ramp(313,328,t)):s.guard.mix(s.throat,
                    t<352? .90-.62*ramp(329,352,t) : t<367?.61-.30*ramp(352,367,t):.27+.25*ramp(367,416,t));
        if(t>=315&&t<=372){
            for(int k=0;k<4;k++){
                int start=switch(k){case 0->315;case 1->329;case 2->352;default->367;};
                double u=t-start;
                if(u<0||u>=11)continue;
                spray(socket.move(s.normal,.344),Y.move(X,k%2==0?.83:-.83),u,.66,2.7,9.,k*38+69,23,.082);
            }
        }
        if(t>367){
            P source=socket.move(s.normal,.421);
            double pull=pulse(367,406,471,475);
            if(!solid)s.billboard(HALO,source,.53,.43,pull*.49);
            for(int i=0;i<52;i++){
                double u=(t/(49+32*rnd(i,9))+rnd(i,11))%1.;
                double a=GOLD*i+u*1.32;
                double spread=1.84*(1.-pow(u,1.5));
                P dir=new P(cos(a),-.51+.38*sin(a*2.73),sin(a)*.86);
                P p=source.move(dir,spread);
                double scale=sin(PI*u)*pull*(.031+.082*rnd(i,49));
                if(i%5==0&&solid)chip(p,dir.mul(-1),scale*.22,scale*1.25,.053*t+i,i*77,.81);
                if(!solid){
                    mote(p,.010+rnd(i,83)*.007,sin(PI*u)*pull,a);
                    if(i%3==0)s.line(FLECK,p.move(dir,scale*1.58),p,.013,pull*sin(PI*u));
                }
            }
            spray(source,new P(0,1,.1),t-471,.95,4.2,14.,864,53,.11);
        }
    }

    /** A single break travels across the rooted seam. The sharp planes separate before the
     * large blue pressure wave fades. The deep fans never follow the review camera. */
    private static final double[][] BLAST={
        // Direction in world coordinates, peak extent, base radius, delay, lateral offset.
        {-1.08, .92, .42,6.19,.43, .00, .00},
        {-.36, 1.0, .53,4.48,.31, .65, .62},
        {-.83, .30, .08,5.47,.27,1.30,-.21},
        { .46,1.01, .83,3.52,.30,1.09, .22},
        {1.04, .83,-.38,3.77,.21,1.84,-.24},
        {-.72, .75,-.97,3.56,.32,2.95,-.11},
        { .85, .27,1.11,4.10,.30,3.55, .41}
    };
    private void shatter(){
        if(t<478)return;
        double age=t-484.;
        P hit=new P(3.72,.076,-.18);
        double flash=pulse(478,484,487,496);
        if(!solid) {
            s.billboard(HALO,hit.move(Y,.51).move(s.normal,.81),2.52,1.85,flash);
            frostFloor(hit,1.32+5.31*ease(age/15),pulse(478,485,499,525),160);
        }
        if(age<0)return;
        for(int i=0;i<BLAST.length;i++){
            double[] data=BLAST[i];
            double time=age-data[5];
            if(time<0)continue;
            P aim=new P(data[0],data[1],data[2]).unit();
            P start=hit.move(X,data[6]).move(Z,.46+.18*i);
            P ax=perpendicular(aim),ay=aim.cross(ax);
            double spraySize=data[3];
            int n=i==0?11:7;
            // Thin splints race ahead of a broader central facet.
            for(int k=0;k<n;k++){
                int id=119+173*i+k*67;
                double u=time-(k==0?0:.4+2.9*rnd(id,51));
                if(u<=0)continue;
                double opening=ease(u/(6.1+4.0*rnd(id,13)));
                double fly=ramp(.0,19,u-6.+1.48*rnd(id,18));
                double loss=ramp(25+10*rnd(id,10),11.,u);
                if(loss<.001)continue;
                P fan=twist(ax,ay,GOLD*k+i);
                P d=aim.move(fan,k==0?0:.12+.47*rnd(id,2)).unit();
                double len=spraySize*(k==0?1.:.32+.57*rnd(id,3))*opening;
                double w=data[4]*(k==0?1.:.22+.53*rnd(id,6))*opening;
                P low=start.move(fan,k==0?0:.30*rnd(id,15));
                low=ground(low);
                double angle=fly*(rnd(id,211)-.42)*2.32;
                P traveled=low.move(d,len*1.33*fly).move(Y,-.97*fly*fly);
                P tip=traveled.move(d,len*loss*cos(angle)).move(fan,len*loss*sin(angle));
                if(tip.y()<.03||traveled.y()<0)continue;
                if(solid){
                    spire(traveled,tip.move(traveled,-1),w*loss,id,1.-.38*fly,true);
                }else{
                    if(k==0||k%3==1){
                        s.line(STRAKE,tip.move(d,.65),traveled,w*2.5,.69*loss);
                        glimmer(tip,.16+.33*rnd(id,12),.80*loss*wave(.43*u+i),.35*i);
                    }
                    if(k==0)s.billboard(HALO,low.move(d,len*.26),.41*len,.34*len,.31*loss);
                }
            }
            spray(start,aim, time,spraySize*1.73,.73,36.,i*214,37,i==0?.49:.339);
        }
        // Large accelerating plates supported by a separate layer of frozen dust.
        for(int i=0;i<131;i++){
            int j=227*i;
            double elapsed=age-rnd(j,11)*5;
            if(elapsed<0)continue;
            double u=elapsed/(26.+20*rnd(j,2));
            if(u>=1)continue;
            double a=i*GOLD;
            P d=new P(cos(a),.088+1.45*rnd(j,1),sin(a)).unit();
            double launch=(.97+.88*rnd(j,33))*(.32+7.64*(1-pow(1.-u,1.73)));
            double spin=u*5+GOLD*i;
            P p=hit.move(d,launch).move(Y,-3.2*u*u);
            double show=ramp(0,.11,u)*ramp(1.,.63,u);
            if(p.y()<.025||show<.006)continue;
            double size=(.044+.43*pow(rnd(i,62),2))*show;
            if(solid&&i%2==0)
                chip(p,d.move(Y,.45*sin(spin)),.356*size,size*1.38,spin,j,1.-u);
            else if(!solid){
                mote(p,.024+size*.089,show,a);
                if(i%5==0)s.line(FLECK,ground(p.move(d,-size*2.0)),p,.076*size,show*.90);
                if(i%6==1)glimmer(p,.13+.84*size,show*pow(wave(spin),4),-.18*spin);
            }
        }
        if(solid)return;
        for(int i=0;i<23;i++) {
            double p=age-rnd(i,21)*5.2;
            if(p<0)continue;
            double slide=1.-pow(1.-sat(p/32.),2.);
            double grow=ease(p/12.)*ramp(42,15,p);
            double r=(2.61+6.07*rnd(i,51))*slide;
            double a=GOLD*i;
            P center=hit.move(radial(a),r).move(Y,.29+slide*(.27+.86*rnd(i,28)));
            double scale=(.65+1.11*rnd(i,17))*grow;
            cloud(center,scale,scale*(.50+.31*rnd(i,6)),981+i,.86*grow,.36*cos(a));
        }
    }

    // Thrust and final discharge use the original timing but add shaped slabs, not generic trail strips.
    static void lance(SpaceSlashField scene,P p,double w,double h,boolean last,double level){
        double a=scene.t-(last?478:191);
        double active=ramp(-.38,.54,a)*ramp(last?11:13,last?5:6,a);
        if(active<.006)return;
        FrostBloom fb=new FrostBloom(scene);
        P z=scene.normal;
        double size=min(1.,w/5.);
        double sw=h*(last?.92:1.)*active;
        // Broad shards split from the central edge and extend in the direction of travel.
        for(int i=0;i<28;i++){
            int n=i*67+427;
            double side=i%2==0?1:-1;
            double leading=i%7==1?1:-1;
            double x=(rnd(n,2)-.5)*.95*w;
            double y=(.086+.26*rnd(n,3))*sw;
            P b=p.move(X,x).move(Y,side*y).move(z,.048+.37*rand(n,8));
            double v=(.16+.235*rnd(n,42))+(i%6==0?.136:0);
            double distance=min(w*.87,w*v*(.91+.12*rnd(n,75)));
            P fin=b.move(X,leading*distance).move(Y,side*(.074+.40*rnd(n,23))*sw).move(z,rand(n,89)*.36*active);
            if(fin.y()<.023)fin=ground(fin);
            double rad=(.052+.142*rnd(n,11))*sw*size;
            if(fb.solid) {
                fb.spire(b,fin.move(b,-1),rad,n,.69+.31*rnd(n,71),true);
                if(i%5==0){
                    P u=fin.move(b,-1).unit();
                    fb.chip(fin.move(u,.12+.16*rnd(n,56)),u,rad*.37,rad*1.86,a*.15+i,n+17,.94);
                }
            }else{
                if(i%4==0)fb.glimmer(fin,rad*1.65,level*active*.87,.16*i);
                if(i%5==0)fb.cloud(b,.94*size,.64*size,n,active*.43,rand(n,41)*.44);
                if(i%3==1)scene.line(STRAKE,fin,b,.21*active*size,active*.595);
            }
        }
        if(!fb.solid){
            for(int i=0;i<3;i++){
                P c=p.move(X,w*(i-1)*.52).move(Y,.21*sin(i));
                scene.billboard(HALO,c,1.7*size,1.02*size,active*(.56-.082*i));
            }
        }
    }

    static void paint(SpaceSlashField s){
        FrostBloom fx=new FrostBloom(s);
        fx.waking();
        fx.dash();
        fx.ridge();
        fx.turn();
        fx.sheath();
        fx.shatter();
    }
}
