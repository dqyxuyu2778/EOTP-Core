package dev.eotp.core.compat.essentiaarray.fx;

import static java.lang.Math.*;
abstract class Skies extends Relics{
 Skies()throws Exception{}
 void mantle(){
    V steel=c(0x96a7be),shine=c(0xd1f1ff);
    for(int j=0;j<2;j++){
       double k=time*(j==0?.20:-.25)+j*.31;
       for(int i=0;i<23;i++){
         double r=k+i*TAU/23.,w=.5+.5*cos(3.*r+time*1.62);
         V p=polar(r,8.44+1.33*j+.64*w,(j-.5)*1.96+cos(2.*r)*1.24);
         V n=circle(r),h=tangent(r),z=new V(0,0,1);
         V a=p.sub(h.mul(1.12)).add(n.mul(.29)),b=p.add(n.mul(.79)),d=p.add(h.mul(1.12)).add(n.mul(.29));
         V e=p.add(h.mul(.93)).sub(n.mul(.43)),f=p.sub(n.mul(.87)),g=p.sub(h.mul(.93)).sub(n.mul(.43)),mid=p.add(z.mul(.42+w*.55));
         V[] vs={a,b,d,e,f,g,a};
         for(int t=0;t<6;t++){
           V px=vs[t],qx=vs[t+1];
           double lum=pow(.5+.5*cos(r*3.+t*.72+time*1.63),4.);
           face(px,qx,mid,steel.mul(.41+.69*lum+.15*sin(t)).add(W.mul(.11)),.99,SOLID,t);
           ray(px,qx,.073,shine,.65+.38*lum);
           if(t%2==0)ray(qx,mid,.052,W,.62*lum);
         }
         spot(mid,.43,shine,w*.94);
       }
    }
    finishOpaque();
    dust(89,.23,11.18,.24,shine,STAR,33);
 }
 void impact(){
   V red=c(0xff2416),flare=c(0xffbf54);
   for(int j=0;j<5;j++){
      double f=fract(time*.51+.2*j),k=j*2.39996-time*.09,a=k-.41*f;
      V origin=polar(a,8.72+.64*sin(k+time),1.23*cos(a*2.31));
      double blast=1.-pow(1.-f,3.);
      cloud(origin,.64+blast*1.81,k,c(0x4f1018),.96*env(f),INK);
      for(int i=0;i<36;i++){
        V d=unitRandom(j,i+32),p=origin.add(d.mul(blast*(1.+2.11*rand(i,41))));
        double size=(.05+.22*sq(rand(i,11)))*edge(f,.17);
        prism(p,d.ry(time*2.),size,1.81*size,time+i,c(0x893628),1.,0,5,i*2.);
        streak(p.sub(d.mul(.92*(1.-f))),p,size*.71,red.mix(flare,rand(i,39)),env(f));
      }
      loop(56,x->origin.add(polar(x*TAU,3.24*blast,0).rx(k*.19)),.18*sq(1.-f)+.03,red,edge(f,.20),LINE);
      spot(origin,2.17,red,pow(1.-f,2)*1.81);star(origin,.63+2.*(1.-f),flare,env(pow(f,.37))*1.31,k);
   }
   dust(157,.49,11.13,.22,red,PULSE,28);
 }
 void meteor(){
    V red=c(0xff1f08),gold=c(0xff9f34);
    for(int j=0;j<9;j++){
       double k=j*TAU/9.-time*.56,f=fract(time*.81+j*.34),amp=edge(f,.24);
       double start=k-.72*f*f,b=rand(j,10);
       V root=polar(start,12.54-2.5*f*f,3.95*sin(j+time)),head=polar(start-.73,9.3-2.2*f,3.95*sin(j+time)+1.48*cos(j));
       V dir=head.sub(root).norm();
       ray(root,head,.017,.46,red,gold,0,amp*1.61,LINE);
       ray(root,head,.18,1.06,red,red,0,amp*1.21,FLARE);
       for(int i=0;i<7;i++){
         V spl=unitRandom(i,j).mul(.97),mid=root.mix(head,rand(i,34)*.6+.14);
         V to=mid.add(spl).add(dir.mul(1.52+rand(i,3)));
         ray(mid,to,.09,.02,gold,red,.74*amp,.1*amp,LINE);
       }
       prism(head,dir,.36*amp,.81*amp,start,gold,.96,1,5,j);
       star(head,.67,white,amp,PI*.25);spot(head,1.1,red,amp);
    }
    dust(213,.49,10.5,.26,gold,PULSE,2);
 }
 void sun(){
   V honey=c(0xffaf23),core=c(0xfff8ae);
   for(int j=0;j<10;j++){
     double a=j*TAU/10.-time*.42,h=fract(.29*time+.113*j),strength=edge(h,.23),sgn=j%3==0?-1.:1.;
     V p=equator(a,10.56,1.21*sin(time+a)),q=equator(a+.70,11.31,1.13*cos(a+time));
     V peak=equator(a+.36,12.24+2.79*env(h),(4.52+5.73*env(h))*sgn);
     Path flare=u->bez(p,peak,q,u).add(meridian(a+.70*u).mul(.28*sin(u*14.13+time*2.)));
     ribbon(61,flare,1.31,honey,.37*strength,SILK,a);
     ribbon(61,flare,.42,honey,.91*strength,FLARE,a);ribbon(58,flare,.16,core,.89*strength,LINE,a);
     for(int i=0;i<24;i++){
        double f=fract(time*.54+rand(i,j));
        V mote=flare.at(f).add(unitRandom(i,j).mul(.59));
        streak(mote.sub(NORMAL.mul(sgn*.37)),mote,.11,honey,env(f)*strength);
     }
     spot(p,.78,core,.74*strength);
   }
   for(int j=0;j<190;j++){
     double k=j*2.3999-.24*time,h=fract(.46*time+rand(j,22)),length=rand(j,0);
     V p=equator(k,9.96+2.22*h,1.67*sin(k*3.+time));
     ray(p,p.add(meridian(k).mul(.76+1.18*length)).add(NORMAL.mul(.83*sin(k*3.+time))),.21,.016,core,honey,.77*env(h),.02,FLARE);
   }
   dust(166,.24,10.4,.21,honey,STAR,5);
 }
 void eclipse(){
   V dark=c(0x060011),lit=c(0xff13e1);
   for(int j=0;j<3;j++){
      double k=j*TAU/3.+time*.45;
      Path shadow=u->free(k+2.65*u,8.91+.44*sin(7.*u+k),2.11*sin(k+u*6.28),.28*cos(k),.01);
      ribbon(91,shadow,1.48,dark,1.5,FLAT,k);
      ribbon(91,shadow,.93,c(0x1d042f),.78,SILK,k);
      for(int i=0;i<2;i++){
        double b=i==0?1.15:-1.13;
        Path edge=u->shadow.at(u).add(circle(k+2.65*u).mul(pow(env(u),.58)*b));
        ribbon(80,edge,.19,lit,1.21,LINE,k);
        ribbon(80,edge,.75,lit,.57,SILK,k);
        star(edge.at(.51),.91,hot,.91,k);
      }
   }
   for(int i=0;i<112;i++){
     double u=fract(.4*time+rand(i,12)),a=i*2.4+time*.29+.28*u;
     V at=polar(a,11.7-3.*u,2.41*sin(a*3.1+time));
     V delta=polar(a,.52,.18);
     streak(at.add(delta),at,.07+.073*rand(i,62),lit,env(u));
   }
 }
 void timewheel(){
   V pale=c(0x9ebdff),antique=c(0xffc778),violet=c(0x9755ff);
   for(int j=0;j<3;j++){
     int n=48+j*12;
     double r=11.24-1.51*j,shift=(j==1?-.30:.27+j*.09)*time,tilt=.15+j*.21,roll=.16-.17*j,height=(j-1)*1.24;
     V color=j==0?pale:j==1?violet:antique;
     Path ring=t->free(t*TAU,r,height,tilt,roll);
     loop(124,ring,.087,color,1.,LINE);
     for(int i=0;i<n;i++){
       double k=i*TAU/n+shift,h=i%6==0?.81:i%3==0?.52:.31;
       V p=free(k,r-h*.12,height,tilt,roll);
       ray(p,free(k,r-h,height,tilt,roll),i%6==0?.113:.067,color,1.1);
       if(i%12==0)star(p,.41,color,.92,k);
     }
     Path path=t->free(shift*1.13-.94*t,r,height,tilt,roll);
     ribbon(57,path,.57,color,.72,SILK,0.);
     spot(path.at(.12),1.25,color,.81);star(path.at(.12),.89,W,1.04,shift);
   }
   dust(73,.21,10.46,.18,violet,STAR,41);
 }
 void folding(){
   V blue=c(0x797aff),bright=c(0xefb5ff);
   for(int j=0;j<3;j++){
      double k=j*PI/3.-time*.21,sinT=sin(time*.68+j*TAU/3.);
      V[] front=new V[6],back=new V[6];
      for(int i=0;i<6;i++){
         double a=TAU*i/6.+.07*time,z=1.9+.95*sinT;
         front[i]=polar(a,9.94+1.1*sinT,z).rx(.68*sinT).ry(.3*cos(k)).rz(k);
         back[i]=polar(a+.29*cos(time+j),8.61-.83*sinT,-z).rx(.68*sinT).ry(.3*cos(k)).rz(k);
      }
      for(int i=0;i<6;i++){
        int other=(i+1)%6;
        V p=front[i],q=front[other],c=back[i],d=back[other];
        face(p,q,d,blue,.11,SOLID,0);face(p,d,c,blue,.092,SOLID,0);
        ray(p,q,.139,blue,1.12);ray(c,d,.11,bright,.91);ray(p,c,.086,bright,.83);
        star(p,.48,white,.97,k);spot(c,.46,blue,.98);
        double s=fract(time*.51+i*.19);
        spot(p.mix(q,s),.38,bright,1.04*env(s));
      }
   }
   dust(74,.27,10.51,.23,bright,STAR,15);
 }
}