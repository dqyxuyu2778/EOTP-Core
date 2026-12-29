package dev.eotp.core.compat.essentiaarray.fx;

import static java.lang.Math.*;
abstract class Relics extends Aspects{
 Relics()throws Exception{}
 void gears(){
   V steel=c(0xa1bcdf),edge=c(0xffc773);
   for(int s=0;s<2;s++){
     int n=s==0?52:40;double r=s==0?10.38:8.41,phi=s==0?-time*.225:time*.306,z=s==0?-1.48:1.24;
     for(int i=0;i<n;i++){
       double a=phi+TAU*i/n;
       V at=polar(a,r,z+.65*sin(3.*a+.27*time));
       box(at,new V(.49,.33,.21),.0,.0,a+PI*.50,steel,.97,.09);
       if((i&1)==1)box(at.add(circle(a).mul(s==0?-.54:.54)),new V(.34,.39,.18),0.,0.,a+PI*.5,steel,1.,.04);
     }
   }
   finishOpaque();
   for(int j=0;j<2;j++){
     int n=j==0?52:40;double r=j==0?10.38:8.41,phi=j==0?-time*.225:time*.306,z=j==0?-1.55:1.2;
     Path track=t->polar(t*TAU,r,z-.24+.65*sin(3.*t*TAU+.27*time));
     loop(141,track,.14,j==0?edge:hot,.97,LINE);
     for(int i=0;i<n;i++){
       double t=phi+TAU*i/n;
       V p=polar(t,r,z-.28+.65*sin(t*3.+time*.27)),q=circle(t);
       ray(p.sub(q.mul(.30)),p.add(q.mul(.30)),.062,i%5==0?edge:white,1.26);
       if(i%8==0)star(p,.38,edge,1.05,t);
     }
   }
   dust(97,.37,10.33,.19,edge,PULSE,24);
 }
 void silver(){
   for(int j=0;j<111;j++){
     double k=j*2.4-.79*time,q=rand(j,3),f=fract(time*.21+rand(j,10)),sz=(.17+.53*q*q)*edge(f,.21);
     V p=equator(k,12.5-2.12*f,(rand(j,11)-.5)*8.66+cos(.48*time+j));
     prism(p,ahead(k).add(unitRandom(j,21).mul(.37)),sz*.59,sz*2.,time+j,tint,1.,2,4,j);
   }
   finishOpaque();
   for(int j=0;j<5;j++){
     double a=j*TAU/5.-time*(.66+.04*j),z=(j-2.)*1.34;
     Path path=t->equator(a-2.43*t,12.24-.66*t+.51*sin(t*7.+a),z+1.05*sin(7.2*t+time*.85+jOffset(z)));
     strip(86,path,null,t->.47*env(t),t->hot.mix(c(0x35496b),.5+.45*sin(14.47*t+time*1.84+a)),t->edge(t,.19),ICE,a);
     for(int i=0;i<3;i++){
       double offset=(i-1.)*.29;
       Path thread=t->path.at(t).add(NORMAL.mul(offset*env(t)));
       ribbon(84,thread,.074,i==0?W:hot,i==1?.83:1.18,LINE,a);
     }
     star(path.at(.68),.72,white,.95,time*.38);
   }
   dust(93,.27,10.84,.24,hot,STAR,37);
 }
 static double jOffset(double t){return t*1.36;}
 void wither(){
   V coal=c(0x160a18),rose=c(0xc12633),ash=c(0xa08083);
   for(int j=0;j<65;j++){
     double a=j*2.40-.21*time,h=fract(time*.32+rand(j,9));
     V p=polar(a,8.38+h*1.31,2.91*sin(j+time)).add(0,-h*.8,.0);
     cloud(p,.93+rand(j,4)*1.17,j,coal.mix(rose,.11),.86*env(h),INK);
   }
   for(int j=0;j<170;j++){
      double h=fract(time*(.27+.18*rand(j,4))+rand(j,16)),a=j*2.39997-.21*time-.41*h,q=rand(j,5);
      V p=free(a,7.15+rand(j,38)*2.97,3.72*sin(j+time*.48),.32*sin(j+time*.33),.11).add(.77*sin(3.14*h+j),1.35-3.5*h,0);
      double r=.05+.43*sq(q);
      V shade=rose.mix(ash,h);
      if(j%3==0)petals(p,unitRandom(j,37).rz(-h*4.76+j),r*1.74,shade,edge(h,.22),time+j);
      else prism(p,unitRandom(j,6).rx(time*2.32),r*.6,r*1.24,j,shade,env(h),0,4,j);
      if(h<.67)spot(p,1.97*r,rose,.51*env(h/.67));
      if(h>.4){
        for(int i=0;i<4;i++){
          V loc=p.add(unitRandom(j,i).mul((h-.4)*1.52));
          streak(loc,loc.add(.04,-.21,.0),.047,ash,env((h-.4)/.6));
        }
      }
   }
   dust(81,.26,10.3,.35,rose,GLOW,5);
 }
 void motion(boolean astral){
   V blue=astral?c(0x1aeeca):c(0x647dff),ice=astral?c(0x9effb2):c(0xbeeaff);
   for(int i=0;i<(astral?12:32);i++){
     double q=rand(i,17),f=fract(rand(i,7)+time*(astral?.46:.63+.32*q)),z=rand(i,21)*8.12-4.07;
     double k=TAU*rand(i,55)-time*.43-(astral?1.59:3.11)*f*f,tail=astral?1.12:1.17+1.04*q;
     Path road=astral?t->equator(k+tail*(1.-t),12.54-2.53*f+.48*(1.-t),z*.69+1.66*sin(t*4.31+k))
                      :t->equator(k+tail*(1.-t),11.28+q*1.52-1.81*f,z+1.15*sin(5.3*t+z+time*.48));
     double life=edge(f,.24);V head=road.at(1.);
     strip(57,road,null,u->(.021+.62*u)*(astral?1.:.65),u->blue,u->u*life*.66,SILK,q);
     strip(59,road,null,u->.014+u*(astral?.19:.139),u->blue.mix(ice,u*u),u->life*u*1.42,LINE,q);
     spot(head,astral?1.26:.54,blue,life);
     if(astral){
        star(head,.56+.31*q,W,life*1.24,k);
        V dir=head.sub(road.at(.98)).norm();
        for(int j=0;j<8;j++){
           V p=head.sub(dir.mul(rand(i,j)*1.72)).add(unitRandom(i,j).mul(.52));
           streak(p.sub(dir.mul(.71)),p,.089,ice,life);
        }
     }
   }
   dust(113,.41,10.7,.21,ice,PULSE,30);
 }
 void exchange(){
   V sun=c(0xffb96d),moon=c(0x78ffd9);
   for(int j=0;j<2;j++){
     double start=j*PI-time*.56,m=j==0?-1.:1.;
     Path path=u->equator(start-u*TAU,11.53+1.25*m*sin(u*TAU*2.),2.58*m*sin(u*TAU*2.)+.19*m);
     strip(140,path,null,t->.89,t->moon.mix(sun,.5+.5*m*cos(2.*TAU*t)),t->.32,SILK,0.);
     strip(144,path,null,t->.19,t->moon.mix(sun,.5+.5*m*cos(2.*TAU*t)),t->.91,LINE,0.);
     for(int i=0;i<4;i++){
       double f=fract(time*.21+.25*i),q=sin(f*TAU*2.);
       V p=path.at(f),d=moon.mix(sun,.5+.5*m*cos(2.*TAU*f));
       spot(p,1.53,d,1.1);
       card(p,.45,.45,0,d,1.41,BUBBLE,j);
       star(p,.46+pow(abs(cos(f*TAU*2.)),20.)*1.1,W,1.23,start);
       for(int n=0;n<25;n++){
         double t=fract(f-.0021*n),r=1.-n/25.;
         V x=path.at(t).add(unitRandom(i,n).mul(.39*(1.-r)));
         spot(x,.12+.15*r,d,r);
       }
     }
   }
   dust(112,.27,11.,.21,moon,PULSE,5);
 }
 void sorcery(){
   for(int i=0;i<3;i++){
     double a=i*TAU/3.-time*.38,p=i*TAU/3.;
     V color=i==0?c(0xd95dfb):i==1?c(0x8446ff):c(0xff5ca0);
     Path ring=u->equator(u*TAU+a,11.27+1.12*sin(u*TAU*2.+p)+.32*sin(time*.83+p),2.31*cos(u*TAU*2.+p)+.34*sin(u*TAU*3.-time));
     loop(150,ring,.14,color,1.32,LINE);
     for(int j=0;j<3;j++){
        double shift=j*.33333-time*.084;
        Path flow=t->ring.at(shift-.24*t);
        ribbon(67,flow,.79,color,.69,FIRE,p);
        V tip=flow.at(.91);spot(tip,1.35,color,1.13);star(tip,.73,white,1.16,p);
     }
     for(int j=0;j<45;j++){
       double u=fract(rand(j,i)+time*.19);V at=ring.at(u);
       star(at.add(unitRandom(i,j).mul(.29)),.08+.19*rand(j,9),color.mix(W,.35),env(u),a);
     }
   }
 }
 void ward(){
    V sea=c(0x20d2bf),frost=c(0xa2fcff);
    // Six-sided cells are patches on the spherical perimeter, not two-dimensional emblems.
    for(int i=0;i<25;i++)for(int j=-2;j<=2;j++){
      double phi=(i+.50*(j&1))*TAU/25.-time*.17,lat=j*.211+.034*sin(i+time*.8);
      V n=polar(phi,cos(lat),sin(lat)),h=tangent(phi),v=n.cross(h);
      double k=1.8*time-phi*3.-lat*4.,pulse=pow(.5+.5*cos(k),5.);
      V p=n.mul(9.62+.23*pulse);
      double a=.21+.81*pulse;
      V prev=null;
      for(int m=0;m<=6;m++){
        double tilt=m*PI/3.+PI/6.;
        V q=p.add(h.mul(1.31*cos(tilt))).add(v.mul(1.31*sin(tilt)));
        if(prev!=null){
          face(prev,q,p,sea,.092+.24*pulse,SOLID,2.);
          ray(prev,q,.063+.039*pulse,sea.mix(frost,pulse),a);
        }
        prev=q;
      }
      if(pulse>.32)spot(p,1.17,sea,pulse*.49);
    }
    for(int i=0;i<3;i++){
       double u=fract(time*.63+i*.3333),a=i*TAU/3.+.6*time,s=1.-sq(1.-u);
       V loc=polar(a,9.7,1.23);
       loop(60,t->loc.add(tangent(a).mul(cos(TAU*t)*2.81*s)).add(circle(a).mul(sin(TAU*t)*2.03*s)),.13,frost,env(u),LINE);
       star(loc,.43+1.06*(1.-u),W,env(sqrt(u)),.21);
    }
 }
 void perception(){
   V green=c(0xbbea33),bright=c(0xebffa0);
   for(int j=0;j<4;j++){
       double a=j*PI*.5-time*.57;
       V spot=polar(a,7.4,.1);
       for(int i=0;i<5;i++){
          double h=fract(time*.49+i*.2),k=.64+4.34*h;
          Path wave=t->spot.add(polar(a+1.97*(t-.5),k,1.75*h*cos(t*3.14)));
          ribbon(36,wave,.21,green,edge(h,.21),LINE,a);
          ribbon(36,wave,.51,green,.36*env(h),SILK,a);
       }
       spot(spot,1.02,green,1.03);star(spot,.78,bright,1.16,a);
   }
   for(int j=0;j<128;j++){
      double a=j*TAU/128.-time*.57,g=fract(a*4./TAU+time*.57*4./TAU);
      V p=polar(a,10.93,.45*cos(a*4.));
      ray(p,p.add(circle(a).mul(.24+(.28+.38*sin(a*7.+time*5.))*sq(1.-g))),.052,bright,.2+.74*sq(1.-g));
   }
   shock(time*.58,6.71,11.54,.12,bright,.88,.31);
 }
 void dark(){
   V black=c(0x02010c),violet=c(0x8232c2);
   for(int i=0;i<7;i++){
     double a=i*TAU/7.-time*.35,k=i*4.13;
     Path curl=u->free(a-1.21*u,7.68+2.36*u+.94*sin(k+time*1.24+5.62*u),1.33*sin(iota(u)+k),.41*sin(k),.17);
     for(int j=0;j<18;j++){
       double t=fract(time*.32+rand(j,i)),s=rand(j,i+51);
       V p=curl.at(t).add(unitRandom(j,i+7).mul(.72));
       cloud(p,1.28+1.17*s,k+j,black,edge(t,.26)*1.29,INK);
     }
     ribbon(59,curl,1.1,c(0x28073c),.89,RIP,k);
     for(int j=0;j<3;j++){
       double off=.22-j*.53;
       Path tail=u->curl.at(u).add(circle(a-1.21*u).mul(off+.19*cos(u*9.42+time*1.86+k)));
       ribbon(54,tail,.093,violet,1.11,WIND,k);
     }
   }
   dust(142,.23,11.,.25,violet,STAR,4);
 }
 void vacuum(){
   V grey=c(0xe8eaff);
   for(int j=0;j<5;j++){
     double f=fract(.41*time+j*.20),rad=12.19-6.67*(.28*f+.72*sq(f)),h=env(f);
     Path wave=u->free(u*TAU,rad+.16*cos(u*TAU*6.+time*2.6),cos(u*TAU*3.-time)*.31,.46*sin(time*.44),-.14);
     loop(125,wave,.47,c(0x03020b),.91*h,FLAT);
     loop(125,wave,.093,grey,1.28*h,LINE);
   }
   for(int i=0;i<162;i++){
     double a=rand(i,8)*TAU-.15*time,h=fract(.63*time+rand(i,21));
     V p=polar(a,11.2-5.63*sq(h),3.31*sin(i+time*.5));
     streak(p.add(circle(a).mul(.14+1.41*sq(h))),p,.086,grey,edge(h,.22));
   }
 }
 void chains(){
   V iron=c(0x874148),glow=c(0xfc7141);
   for(int i=0;i<3;i++){
     double k=i*TAU/3.-time*.11,p=.5+.5*sin(3.74*time+2.*i),h=pow(p,5.);
     Path curve=t->polar(k-2.02*t,10.34-1.18*env(t)-h*.92*env(t),1.87*sin(k+t*3.71+time*.38));
     for(int j=0;j<18;j++){
       double x=j/17.,tw=(j%2==1?.25:1.32)+.24*sin(4.*x+time+i);
       V anchor=curve.at(x),a=curve.at(x+.023).sub(curve.at(x-.023)).norm(),b=a.cross(Z).norm().mul(cos(tw)).add(Z.mul(sin(tw)));
       Path link=u->anchor.add(a.mul(.76*cos(TAU*u))).add(b.mul(.38*sin(TAU*u)));
       loop(18,link,.19,iron,1.,FLAT);
       loop(18,link,.063,glow,.59+.64*h,LINE);
       if(j%6==0){
        box(anchor,new V(.34,.37,.33),time*.26,x,k,iron,.97,.14);
        star(anchor.add(.12,.33,.41),.46,glow,.66+h,tw);
       }
     }
     if(h>.06)ribbon(67,curve,.77,glow,.58*h,SILK,k);
   }
   dust(109,.26,10.7,.21,glow,PULSE,26);
 }
 void taint(){
   V frost=c(0xf63eef),dark=c(0x27082e),plum=c(0x872acc);
   for(int j=0;j<14;j++){
      double k=j*TAU/14.-time*.24,rad=9.13+.73*sin(time*1.72+j*3.4);
      V root=polar(k,rad,2.3*sin(k*2.+time*.44));
      cloud(root,1.89,k,dark,.94,INK);
      for(int i=0;i<7;i++){
         double f=fract(time*.23+rand(i,j)),s=rand(i,j+36);
         V dir=circle(k).add(unitRandom(i,j).mul(1.26)).norm();
         V p=root.add(dir.mul(s));
         prism(p,dir,.31*s+.17,.46+1.69*env(f),k+s,plum,1.,1,5,j+i);
         V end=p.add(dir.mul(.31+1.55*env(f)));
         spot(end,.74,frost,.86*env(f));
         if(i%3==1)ray(root,end,.145,.035,frost,white,.98,.1,LINE);
      }
      for(int i=0;i<18;i++){
         double f=fract(time*.49+rand(i,j+2));
         V at=root.add(unitRandom(i,j).mul((1.+1.11*f))).add(0,1.89*f,0);
         double r=.07+.26*sq(rand(i,j+5));
         card(at,r,r,1.,frost,env(f),BUBBLE,.5);
         if(i%6==0)cloud(at,1.03,i,plum,env(f)*.53,VAPOR);
      }
   }
 }
 void plume(){
   V pale=c(0xffefd2);
   for(int i=0;i<37;i++){
     double t=fract(time*.18+rand(i,5)),a=i*2.4-.62*time-.19*sin(time+i),k=rand(i,19);
     V p=equator(a,10.72+k*2.22,2.71*sin(i+time*.53)+3.86*t-1.33);
     V v=ahead(a).add(.16,.53,.26*sin(time+i)).norm(),h=v.cross(cam).norm();
     double w=.42+.75*k,u=edge(t,.19);
     Path shaft=x->p.add(v.mul((x-.5)*w*2.17)).add(h.mul(.42*w*env(x))).add(Z.mul(.3*w*sin(x*3.14)));
     ribbon(21,shaft,.076,white,u,LINE,i);
     for(int j=1;j<13;j++){
        double z=j/14.,size=pow(env(z),.7)*w;
        V root=shaft.at(z);
        for(int s=-1;s<=1;s+=2){
          V end=root.add(h.mul(s*.39*size)).sub(v.mul(.52*size));
          ray(root,end,.13*w,.014,pale,white,u*.93,u*.45,FLAT);
        }
     }
   }
   for(int i=0;i<5;i++){
     double k=i*TAU/5.-time*.41;
     Path path=t->equator(k-1.57*t,11.81-.72*sin(t*5.11+k),1.39*sin(k+5.1*t)+t*3.9-1.84);
     ribbon(57,path,.38,pale,.64,WIND,k);
   }
   dust(86,.23,10.8,.22,white,STAR,31);
 }
}