package dev.eotp.core.integration.aoaspells;

import static dev.eotp.core.integration.aoaspells.ScrollArt.*;
import static dev.eotp.core.integration.aoaspells.ScrollStyle.*;
import static java.lang.Math.*;

/** The emitter follows world-space projectile samples, including curved and split paths. */
final class ScrollBolts {
    private ScrollBolts(){}
    interface Path { V at(double ticksBack); }
    static double trailTicks(ScrollStyle s,boolean ring,boolean split){
        return (switch(s){
            case ROSIDIAN, TANGLE -> 3.4;
            case NOXIOUS -> 1.8;
            case CELESTIAL, LUNAR, MOONLIGHT, METEOR, FIRESTORM -> 2.1;
            case POWER, ULTIMATUM, MECHA, WITHER, SHYRE -> 2.8;
            default -> 2.35;
        })*s.trail(ring)*(split?.71:1.);
    }
    private static void trail(ScrollArt g,ScrollStyle s,Path path,V dir,V side,V top,double a,double scale,double ticks,boolean ring,boolean child,int seed){
        double age=min(ticks,trailTicks(s,ring,child));
        if(age<.025)return;
        double t=ticks/20.;
        int c=s.color,b=s.accent;
        int n=ring?7:11;
        if(s==NOXIOUS)n=ring?4:6;
        int threads=switch(s){
            case FIRE,WITHER,PRIMORDIAL->3;
            case AQUATIC,FIREFLY,WIND,ROSIDIAN,TANGLE,POISON,ULTIMATUM,MOONLIGHT,SHYRE,BARON->2;
            default->1;
        };
        double width=scale*switch(s){
            case FIRE,METEOR,FIRESTORM->.205;
            case GHOUL,NIGHTMARE -> .244;
            case AQUATIC -> .198;
            case BARON -> .147;
            case WATER,WIND,CELESTIAL,HAUNTERS->.162;
            case SHYRE,WITHER->.062;
            case ULTIMATUM->.143;
            case NOXIOUS->.047;
            default->.078;
        };
        double cork=scale*switch(s){
            case WIND->.414;
            case PRIMORDIAL,TANGLE->.213;
            case BARON->.23;
            case ROSIDIAN,MOONLIGHT,AQUATIC,FIREFLY->.139;
            case FIRE,WITHER,POISON->.096;
            default->.064;
        };
        V start=path.at(0);
        for(int j=0;j<threads;j++){
            V prev=start;
            int hue=j==1?b:c;
            for(int i=1;i<=n;i++){
                double u=(double)i/n,f=1.-u;
                double rot=TAU*j/threads+u*(s==WIND?8.4:s==WITHER?1.1:5.26)-t*7.6+seed*.286;
                V q=path.at(u*age);
                if(threads>1)q=q.go(turn(side,top,rot),cork*sin(u*PI*.81)*(s==WIND?1.32:.95));
                if(s==WITHER)q=q.go(top,(j-1)*.182*scale);
                if(s==FIRE || s==AQUATIC || s==POWER || s==SHYRE || s==ROSIDIAN)
                    g.strip(prev,q,width*(1.9-1.6*u),width*(1.75-1.53*u),hue,a*.17*f,4,0,0,0);
                double fade=a*(.85-.66*u);
                double w=width*(1.-.1*j);
                if(s==UNDERWORLD){
                    V m=q.to(prev,.5);
                    V e=turn(side,top,i*PI*.5+t*4);
                    g.plate(m,prev.sub(q).mul(.70),turn(e,top,.36).mul(.176*scale),i%2==0?b:mix(c,b,.55),fade,3,0,.154,1);
                    g.strip(prev,q,.024*scale,.021*scale,c,a*.99,0,0,0,0);
                }else if(s==WATER){
                    g.strip(prev,q,w*(f+.21),w*(f+.13),c,fade,6,rot,.14,.2);
                    if(i%2==1)g.card(q.up(.05*sin(i)+.042*t),w*(.33+.45*f),w*(.42+.47*f),0,b,.86*f*a,30,t,1,.5);
                }else if(s==GHOUL||s==HAUNTERS||s==NIGHTMARE||s==NOXIOUS||s==METEOR){
                    if(i%2==0)g.fog(q.up(.04),w*(1.8+u*1.14),s==METEOR?0x5c2c36:c,.63*fade,i+seed%43);
                    g.strip(prev,q,w*(f+.21),w*(f+.17),hue,fade,6,rot,.62,.23);
                }else{
                    boolean dark=s==WITHER || (s==ROSIDIAN&&j==0);
                    double fract=s==FIRE||s==FIRESTORM?1.04:.24;
                    g.strip(prev,q,w*(f+.15),w*(f+.075),hue,dark?fade*1.25:fade,dark?21:6,rot,fract,dark?0.:.19);
                }
                if(j==0&&i%3==0){
                    V k=q.go(turn(side,top,rot*2),(.09+.21*u)*scale);
                    if(s==FIRE||s==FIRESTORM||s==METEOR)
                        g.card(k,w*.82,w*(1.+.8*f),sin(rot)*.5,hue,fade,12,t+rot,0,0);
                    else if(s==ROSIDIAN||s==TANGLE)
                        g.card(k,.104*scale,.045*scale,rot,s==ROSIDIAN?0x8bdf66:b,fade,16,0,0,0);
                    else if(s!=UNDERWORLD)g.star(k,.059*scale,.094*scale,t+i,b,fade);
                }
                prev=q;
            }
        }
    }
    static void flight(ScrollArt g,ScrollStyle s,Path path,V velocity,double ticks,boolean ring,boolean child,int seed,double alpha){
        if(s==null||!s.shot()||g.count>=MAX_QUADS||alpha<.02)return;
        V p=path.at(0),dir=velocity.unit(X),side=dir.side(),top=side.cross(dir);
        double t=ticks/20.,r=s.scale(ring)*(child?.58:1.);
        int c=s.color,b=s.accent;
        double a=alpha*ease((ticks+.22)/.76);
        g.clock(ticks);
        boolean quiet=s.sustained()&&velocity.sq()<.004;
        if(!quiet)trail(g,s,path,dir,side,top,a,r,ticks,ring,child,seed);
        double mod=seed*.513+t*6.;
        V face=p.go(g.toward,.067*r);
        if(s!=SUN&&s!=DESTRUCTION)g.glow(p,.61*r,c,.61*a);
        switch(s){
            case FIRE,FIRESTORM->{
                if(s==FIRESTORM)r*=1.47;
                g.orb(p,.173*r,c,b,a,t);
                g.crystal(p,dir,1.13*r,.177*r,c,b,a,mod,5);
                for(int i=0;i<3;i++){
                    V h=turn(top,side,mod+TAU*i/3);
                    V end=p.go(dir,-r*(.66+.12*sin(mod*4+i))).go(h,.19*r);
                    g.strip(p.go(dir,.19*r),end,.107*r,.032*r,i==0?b:c,a,15,mod+i,.88,.28);
                    g.card(p.go(h,.117*r),.129*r,.28*r,.3*sin(i+t),i==2?b:c,a,12,i+t,0,0);
                }
            }
            case FIREFLY->{
                double wing=.48+.71*abs(sin(t*30));
                for(int i:new int[]{-1,1}){
                    V pivot=p.go(dir,-.063*r);
                    V e=side.mul(i*.247*r*wing).go(top,.155*r*cos(t*30)).go(dir,-.081*r);
                    g.plate(pivot.plus(e),e,dir.mul(.127*r),b,a*.89,28,0,0,0);
                    g.plate(pivot.go(dir,-.12*r).go(e,.64),e.mul(.74),dir.mul(.084*r),c,a*.79,28,0,0,0);
                }
                for(int j:new int[]{-1,1}){
                    double f=j*(.62+.22*sin(t*39));
                    g.card(face.go(g.up,j*.153*r),.319*r,.129*r,f,b,a*.91,16,0,0,0);
                }
                g.orb(p,.16*r,c,b,a,t);
                g.star(p,.42*r,.39*r,mod,b,a*(.52+.37*sin(t*22)));
            }
            case AQUATIC->{
                g.crystal(p,dir,1.43*r,.241*r,c,b,a,mod,5);
                for(int j=0;j<2;j++){
                    V axis=turn(top,side,.44*sin(mod)).mul(j==0?1:-1);
                    V foot=p.go(dir,-.09*r);
                    V sail=foot.go(axis,.31*r).go(dir,-.32*r);
                    g.quad(foot.go(dir,.17*r),sail,foot.go(dir,-.19*r),foot,c,a*.77,0,0,0,0);
                    g.ray(sail,p.go(dir,.23*r),.046*r,b,a);
                    g.plate(p.go(dir,-.49*r).go(axis,.15*r),axis.mul(.17*r).go(dir,-.106*r),top.mul(.102*r),b,a,16,0,0,0);
                }
                g.plate(p.go(dir,-.19*r),side.mul(.38*r),top.mul(.38*r),b,a*.92,3,mod,.067,4);
            }
            case WATER->{
                g.card(p,.328*r,.421*r,.15*sin(mod),c,a,22,0,0,0);
                g.orb(face.up(.015*r),.309*r,c,b,.87*a,t);
                g.plate(p,side.mul(.491*r),top.mul(.491*r),b,a*.89,3,mod,.074,3);
                for(int i=0;i<4;i++){
                    V q=p.go(turn(side,top,i*1.57+mod),r*.38).go(dir,-.083*i*r);
                    g.sprite(q,(.043+.017*i)*r,b,a*.84,30);
                }
            }
            case WIND->{
                for(int j=0;j<4;j++){
                    double sz=(.232+j*.12)*r;
                    V q=p.go(dir,(.31-j*.29)*r);
                    g.plate(q,side.mul(sz),top.mul(sz),j==1?b:c,a*(1.-j*.12),3,mod*2-j*.53,.113,2);
                    g.arc(q,top.mul(sz*.92),side.mul(sz*.92),j*.87+mod,PI*1.22,.047*r,j%2==0?c:b,a,6);
                }
                g.ray(p.go(dir,-r*.53),p.go(dir,r*.42),.135*r,c,.58*a);
            }
            case BARON->crown(g,face,r,mod,c,b,a);
            case POWER->{
                g.crystal(p,dir,.75*r,.093*r,c,WHITE,a,mod,4);
                for(int i=0;i<3;i++){
                    V q=p.go(dir,r*(.28-.225*i));
                    for(int j:new int[]{-1,1}){
                        V k=q.go(top,j*(.23+i*.035)*r).go(dir,-r*.21);
                        g.strip(k,q,.088*r,.049*r,i==1?b:c,a,6,t,.18,.13);
                    }
                }
            }
            case MECHA->{
                for(int i=0;i<2;i++){
                    double size=r*(i==0?.495:.301);
                    V tangent=dir.go(g.toward,-dir.dot(g.toward)).unit(g.right);
                    V q=face.go(tangent,(i==0?.168:-.403)*r).go(g.up,(i==0?.093:-.253)*r);
                    // Gears keep a shared pitch circle, alternating rotation and tooth phase.
                    g.card(q,size,size,(i==0?mod:-1.5*mod+.39),i==0?c:b,a,24,i==0?12:8,0,0);
                }
                g.crystal(p,dir,.641*r,.143*r,c,b,a,mod,5);
                g.star(face,.47*r,.34*r,-mod*.31,b,.72*a);
            }
            case GHOUL,NIGHTMARE->{
                g.fog(p,.58*r,mix(DARK,c,.36),.94*a,t);
                g.card(p.go(g.toward,.224*r),.483*r,.287*r,-.28+.13*sin(mod),s==NIGHTMARE?b:mix(c,b,.39),a,18,0,0,0);
                for(int j=-1;j<=1;j++)g.card(p.go(g.right,.23*j*r).up(.19*r),.127*r,(.17+.071*cos(j*3+mod))*r,.22*j,c,.74*a,12,j+t,0,0);
            }
            case HAUNTERS->{
                for(int i=0;i<3;i++){
                    V q=p.go(turn(side,top,mod*1.6+TAU*i/3),r*(.237+.084*sin(mod*3+i))).go(dir,cos(i+mod)*.13*r);
                    g.fog(q,.203*r,c,.69*a,i+seed%17);
                    g.orb(q,r*(.15+.035*cos(44.*t+i)),c,b,a,t+i);
                }
                g.star(p,.25*r,.34*r,mod,c,a);
            }
            case POISON,NOXIOUS->{
                r*=s==NOXIOUS?.78:1.32;
                g.orb(p,.15*r,c,b,a,t);
                if(s==POISON)for(int j:new int[]{-1,1}){
                    V q=p.go(top,.126*j*r).go(dir,-.169*r),h=p.go(top,.201*j*r).go(dir,.034*r);
                    g.crystal(h,dir.go(top,-j*.29),.64*r,.086*r,0x55ae18,b,a,t*7.,4);
                    g.beam(q,h,.059*r,b,a);
                    g.ray(h,p.go(dir,.45*r).go(top,.081*j*r),.079*r,b,a);
                }
                else g.fog(p.go(dir,-.17*r),.31*r,c,.62*a,seed%31);
            }
            case WITHER->{
                for(int j=-1;j<=1;j++){
                    V q=p.go(top,j*.219*r).go(dir,(j==0?.02:-.182)*r);
                    g.fog(q.go(dir,-.51*r),.49*r,DARK,.67*a,j+t);
                    g.crystal(q,dir,r*(1.18-.28*abs(j)),.145*r,DARK,b,a,mod+j,5);
                    g.ray(q.go(dir,-.25*r).up(.026*r),q.go(dir,r*.37),.042*r,b,a*.75);
                }
            }
            case PRIMORDIAL->{
                g.orb(p,.209*r,c,b,a,mod);
                for(int j=0;j<3;j++){
                    V n=turn(top,side,j*TAU/3+mod*.3);
                    g.arc(p,dir.mul((.425+j*.052)*r),n.mul(.402*r),j*2+mod*1.3,4.66,.024*r,j==1?b:c,a,8);
                }
            }
            case UNDERWORLD->{
                g.fog(p,.334*r,c,a,1.3);
                g.crystal(p,dir,.72*r,.259*r,c,mix(c,b,.51),a,mod,6);
                g.card(face,.351*r,.341*r,-mod,b,.73*a,20,5,t,0);
                g.plate(p,side.mul(r*.307),top.mul(r*.307),b,a,20,5,mod,0);
                for(int i=0;i<3;i++){
                    V u=turn(top,side,mod+TAU*i/3);
                    g.ray(p.go(u,.2*r).go(dir,-.169*r),p.go(dir,.25*r),.061*r,b,a);
                }
            }
            case CELESTIAL,LUNAR,MOONLIGHT->{
                g.orb(p,.278*r,c,b,a,t);
                if(s==CELESTIAL){
                    for(int i=0;i<2;i++)g.star(p,r*(.75-i*.21),r*(.81-i*.17),mod*.22+i*PI/4,i==0?c:b,a);
                    g.card(p,.55*r,.55*r,mod,c,a,20,8,mod,0);
                } else {
                    g.card(p,.691*r,.691*r,mod*.41,b,a,27,0,0,0);
                    if(s==LUNAR)g.star(p,r*.38,r*.77,.16,WHITE,a);
                    else g.card(p,.17*r,.34*r,PI,c,a,22,0,0,0);
                }
            }
            case METEOR->{
                g.crystal(p,dir,r*.64,r*.27,0x562335,0xf47c1e,a,mod*1.2,6);
                for(int j=0;j<4;j++){
                    V j1=turn(side,top,mod+TAU*j/4).mul(r*.21);
                    V q=p.plus(j1);
                    g.ray(q,q.go(dir,-.97*r).plus(j1),.166*r,c,.9*a);
                    g.card(q,.21*r,.39*r,0,b,a,12,j+t,0,0);
                }
            }
            case TANGLE->{
                g.crystal(p,dir,.65*r,.195*r,c,b,a,mod,6);
                for(int j=0;j<3;j++)g.card(p.go(turn(side,top,mod+TAU*j/3),.215*r),.246*r,.091*r,mod+j*2.1,c,a,16,0,0,0);
            }
            case DESTRUCTION->{
                double charge=ease((ticks-63.6)/5.25);
                r*=(1.07+out(ticks/12.)*1.03)*(1.+.056*sin(t*14.))*(1.-.64*charge);
                g.orb(p,r*.23,c,b,a,t);
                g.crystal(p,Y,.632*r,.326*r,0x27112e,mix(c,DARK,.57),.97*a,mod,7);
                for(int j=0;j<(ring?2:3);j++){
                    V arcAxis=turn(g.up,g.toward,t*1.33+j*1.27);
                    g.arc(p,g.right.mul(r*(.359+.048*j)),arcAxis.mul(r*.36),-.95*t+j*1.6,4.14,.031*r,j%2==0?c:b,a,14);
                }
                for(int j=0;j<(ring?5:9);j++){
                    double beta=j*2.4+t*3;
                    V axis=radial(beta).up(sin(beta*2.2+j)*.61).unit(X);
                    V k=p.go(axis,(.493+.064*sin(t*9+j)-charge*.25)*r);
                    g.crystal(k,axis,.159*r,.063*r,j%2==0?b:c,DARK,a,mod+j,3);
                    g.ray(p,k,.037*r,c,a*.84);
                }
                g.card(p,.583*r,.583*r,t,b,.55*a,20,7,t,0);
                g.star(p,.4*r,.75*r,-mod*.31,c,a*(.35+.6*charge));
            }
            case SUN->{
                double pulse=.94+.063*cos(t*12.)+.17*ease((ticks-237)/23.);
                double k=r*pulse*(1.05+1.82*out(ticks/12.));
                g.orb(p,.355*k,b,c,.93*a,t);
                g.card(p.go(g.toward,.021*k),k*.306,k*.306,0,c,.93*a,30,mod,.77,.8);
                g.card(p,k*.518,k*.518,mod,b,a,3,mod,.11,4);
                for(int i=0;i<(ring?6:10);i++){
                    double u=i*2.4+t*1.72;
                    V n=turn(g.right,g.up,u);
                    V x=p.go(n,k*.355);
                    V y=turn(g.right,g.up,u+PI*.5);
                    g.arc(x,y.mul(.123*k),n.mul(k*(.094+.125*abs(sin(i+mod)))),0,PI,.023*k,i%2==0?b:c,.84*a,5);
                }
                g.glow(p,1.14*k,b,.32*a);
                for(int j=0;j<(ring?6:18);j++){
                    double v=frac(t*.45+j*.224);
                    V q=p.go(radial(j*2.4+.35*t),k*(.37+.15*rng(j))).up((v-.5)*.91*k);
                    g.star(q,.037*k,.047*k,j,c,a*sin(v*PI));
                }
            }
            case ROSIDIAN->{
                g.strip(p.go(dir,-r*.55),p.go(dir,.35*r),.068*r,.018*r,c,a,0,0,0,0);
                blossom(g,face,.303*r,mod,b,0xffce6e,a);
                for(int j:new int[]{-1,1})g.card(p.go(dir,-.154*r).up(j*.08*r),.17*r,.063*r,mod+j,0x60cd6a,a,16,0,0,0);
            }
            case SHYRE->{
                g.crystal(p,dir,.894*r,.21*r,c,b,a,mod,4);
                for(int j=0;j<2;j++){
                    V q=p.go(dir,-j*r*.22);
                    g.plate(q,turn(top,side,mod+j).mul(r*.26),turn(side,top,-mod-j).mul(r*.26),j==0?b:c,a,20,4,-mod,0);
                    g.card(q,.194*r,.259*r,mod+j,j==0?b:c,a,5,0,0,0);
                }
            }
            case ULTIMATUM->{
                for(int i=0;i<2;i++){
                    double u=mod+PI*i;
                    V e=turn(side,top,u);
                    V q=p.go(e,.112*r);
                    g.crystal(q,dir,.82*r,.146*r,i==0?c:b,WHITE,a,u,3);
                    g.arc(p,g.right.mul(.347*r),g.up.mul(.347*r),u,2.2,.038*r,i==0?b:c,a,6);
                }
            }
            default->throw new IllegalArgumentException(s.staff);
        }
    }
    private static final double[] TEETH={-.47,-.14,-.39,.32,-.139,.12,0,.50,.22,.12,.47,.39,.46,-.14,-.47,-.14};
    private static void crown(ScrollArt g,V p,double r,double angle,int c,int b,double a){
        double tilt=-.16-.12*sin(angle);
        V h=turn(g.right,g.up,tilt),v=turn(g.up,g.right,-tilt);
        V prev=null;
        for(int i=0;i<TEETH.length;i+=2){
            V q=p.go(h,TEETH[i]*r).go(v,TEETH[i+1]*r);
            if(prev!=null){
                g.beam(prev,q,.101*r,c,a*.83);
                g.beam(prev.go(g.toward,.009),q.go(g.toward,.009),.042*r,b,a);
            }
            if(i==2||i==6||i==10)g.star(q,.069*r,.106*r,tilt,b,a);
            prev=q;
        }
        g.crystal(p,v,.52*r,.175*r,c,b,a,angle,4);
        g.glow(p,.76*r,c,.39*a);
    }
    static void blossom(ScrollArt g,V p,double r,double angle,int c,int b,double a){
        for(int j=0;j<6;j++){
            double x=angle+j*TAU/6;
            V q=p.go(turn(g.right,g.up,x),r*.63);
            g.card(q,.68*r,.42*r,x,c,.89*a,28,0,0,0);
        }
        g.orb(p.go(g.toward,.033),r*.33,b,WHITE,a,angle);
    }
}
