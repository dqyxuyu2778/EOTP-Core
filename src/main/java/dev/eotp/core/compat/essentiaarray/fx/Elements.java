package dev.eotp.core.compat.essentiaarray.fx;

import static java.lang.Math.*;
/** Primary flow fields and reusable matter, plasma and gas emitters. */
abstract class Elements extends Vortex {
 Elements() throws Exception{}
 void windBelts(){
   for(int i=0;i<3;i++){
     double p=i*TAU/3,t=p-time*(.64+.059*i),level=(i-1)*1.71;
     Path curl=u->equator(t-2.89*u,12.64-u*1.21+.59*cos(6.*u+p+time*.58),level+.85*sin(6.32*u+p*1.6-time*.81)+.33*sin(9.75*u+p));
     ribbon(84,curl,.99,tint,.30,SILK,t);
     ribbon(84,curl,.48,tint.mix(W,.22),.83,WIND,p);
     for(int j=-1;j<=1;j++){
       double q=j;
       Path track=u->curl.at(u).add(NORMAL.mul(q*.36+.12*sin(7.*u+q+p+time))).add(meridian(t-u*2.89).mul(q*.17));
       ribbon(84,track,.077-q*.015,white,.85,LINE,p);
     }
     for(int j=0;j<36;j++){
       double u=fract(rand(j,i)+time*.32),h=rand(j,24)*1.72-.86;
       V loc=curl.at(u).add(NORMAL.mul(h));
       streak(loc.sub(ahead(t-2.89*u).mul(.4+1.19*rand(j,i+28))),loc,.063,white,env(u));
     }
   }
 }
 void air(){
   V fresh=c(0xffde53);
   windBelts();
   // Small wind wakes circulate on the outer rim as the primary bands shear past.
   for(int j=0;j<4;j++){
     double b=j*PI*.5-time*(.89+.051*j),k=j*4.37,r=12.75-.51*(j%3);
     Path curve=u->equator(b-1.72*u,r+.48*cos(u*6.74+k)-1.15*u,
                              1.42*cos(k)+.93*sin(u*5.31+k+time)+.51*sin(u*12.57+k-time*1.26));
     ribbon(60,curve,.92,fresh,.22,SILK,k);
     ribbon(64,curve,.69+.16*sin(k),fresh.mix(W,.29),.88,WIND,k);
     for(int i=0;i<12;i++){
        double u=fract(rand(i,j)+time*.48),a=b-1.72*u,sz=.42+.66*rand(i,12);
        V p=curve.at(u).add(NORMAL.mul(1.48*rand(i,j+9)-.74));
        streak(p.sub(ahead(a).mul(sz)),p,.093,white,env(u));
     }
   }
   dust(92,.21,10.81,.16,white,PULSE,71);
 }
 void water(){
   V blue=c(0x118fff),foam=c(0x8dfbff);
   for(int i=0;i<3;i++){
    double k=i*TAU/3.,a=k-(.61+.076*i)*time;
    Path flow=u->equator(a-2.67*u,12.21+.75*cos(6.41*u+time*1.03+k)-1.09*u,
                  1.49*cos(k)+1.14*sin(u*7.86+k+time*1.24)+.24*cos(28.*u+k+time*2.5));
    Path normal=u->NORMAL.add(meridian(a-2.67*u).mul(.47+.42*sin(4.*u+k+time*1.37)));
    ribbon(83,flow,1.89,blue,.27,SILK,k);
    strip(98,flow,normal,u->(.25+1.38*pow(env(u),.57))*(.86+.15*sin(9.*u+time*1.3+k)),
            u->blue.mix(foam,.16*env(u)),u->.93,WATER,k);
    for(int f=0;f<5;f++){
      double j=f,offset=(j-2.)*.41;
      Path whitecap=u->flow.at(u).add(normal.at(u).mul(env(u)*offset+.22*sin(u*27.+time*2.+k+j))).add(meridian(a-2.67*u).mul(.12*j));
      ribbon(85,whitecap,f==4?.18:.082,f==4?W:foam,.67+.17*sin(j),WIND,k+j);
    }
    for(int j=0;j<106;j++){
       double l=fract(rand(j,i+6)+time*(.58+.47*rand(j,82))),q=rand(j,i+17),b=rand(j,67),ss=rand(j,127);
       double u=.09+q*.62+.24*l;
       V root=flow.at(u);
       V spout=normal.at(u).mul(.51+env(l)*(.65+1.73*b)).add(meridian(a-2.67*u).mul((ss-.43)*2.63*l));
       V p=root.add(spout).add(0,-l*l*1.58,0.);
       double r=(.035+.17*sq(ss))*(1.-l*.42),alpha=edge(l,.16);
       if(j%5==0)card(p,r*1.36,r*1.65,-a+2*u,foam,alpha*1.5,BUBBLE,q);
       else{ray(p.sub(ahead(a-2.67*u).mul(r*1.85)),p,r*.12,r*.99,foam,W,alpha*.2,alpha*1.5,FLAT);spot(p,r*2.,foam,.64*alpha);}
    }
   }
 }
 void fire(boolean blue,boolean ember){
    V outer=blue?c(0x074aff):ember?c(0xe0480e):c(0xed2608),heat=blue?c(0x50d9ff):ember?c(0xff9623):c(0xff800b);
    V light=blue?c(0xc3ffff):c(0xffdd69);
    int count=ember?3:blue?4:3;
    for(int i=0;i<count;i++){
      double k=TAU*i/count,a=k-time*(blue?.44:ember?.52:.61);
      double length=TAU/count*(ember?.67:1.21);
      Path bed=u->equator(a-length*u,11.91-1.34*u+sin(k+u*6.+time*1.53)*.65,1.47*sin(u*5.1+k+time*.68)+.62*sin(k));
      if(!ember){
        ribbon(64,bed,1.86,outer,.42,SILK,k);
        ribbon(72,bed,1.21,outer,.89,FIRE,k);
        ribbon(62,bed,.43,heat,.78,FIRE,k+3.);
        ribbon(54,bed,.14,light,1.18,LINE,k);
      }
      for(int j=0;j<(ember?8:21);j++){
       double d=rand(j,i+16),b=rand(j,i+4),l=fract(d+time*(blue?.72:1.34)+b*.66),f=rand(j,51);
       double a1=.13+.68*b+(.13-l*.13),phi=a-a1*length,len=(1.36+2.05*f)*(ember?.58:1.);
       double sign=blue?1.:rand(j,i+123)>.42?1.:-1.;
       V radial=meridian(phi),flow=ahead(phi),rise=NORMAL.mul(sign);
       V p=bed.at(a1).add(radial.mul((d-.43)*1.63)).add(rise.mul((f-.32)*.83));
       V dir=flow.mul(.42+.43*b).add(radial.mul(.11+.41*f)).add(rise.mul(blue?.91:.72)).mul(len);
       Path tongue=q->p.add(dir.mul((q+l*.5)*.85)).add(radial.mul(len*(.20*q*q+.18*pow(q,.66)*sin(q*7.4+time*5.2+k*2.+f*9.)))).add(flow.mul(.64*sin(q*6.18+k+time*4.7)*q));
       double power=edge(l,.32);
       ribbon(17,tongue,.56+.34*b,outer,.93*power,FIRE,j*2.);
       ribbon(16,tongue,.32+.19*d,heat,1.14*power,FLARE,j*2.);
       spot(tongue.at(.31),.54+.51*d,heat,.76*power);
      }
      for(int j=0;j<(ember?93:57);j++){
       double l=fract(rand(j,i)+time*(.56+.39*rand(j,11))),b=rand(j,19),f=rand(j,24),a1=.06+.86*f;
       V p=bed.at(a1).add(meridian(a-length*a1).mul((b-.28)*(1.42+2.36*l))).add(NORMAL.mul((rand(j,5)-.5)*5.6));
       V dir=ahead(a-length*a1).mul(.61).add(NORMAL.mul((b<.28?-1.:1.)*(.49+b*.61)));
       p=p.add(dir.mul(2.23*l));
       double w=.026+.108*sq(b);
       streak(p.sub(dir.mul(.085+.57*l)),p,w,heat.mix(light,b),env(l)*1.7);
      }
    }
    if(ember){
       for(int i=0;i<45;i++){
          double a=rand(i,0)*TAU-time*.58,l=fract(time*.225+rand(i,14)),q=rand(i,33);
          V p=equator(a,12.13-2.47*l,(q-.48)*(3.41+7.42*l));
          double w=.05+.48*pow(rand(i,1),2.);
          prism(p,ahead(a).rx(time),w*.87,w*1.4,time+i,c(0x91331c),edge(l,.23),0,5,i);
          ray(p.sub(ahead(a).mul(w*.82)),p.add(ahead(a).mul(w*.74)),.15*w,light,env(l)*1.7);
          spot(p,w*3.45,heat,env(l)*1.45);
       }
    }
 }
 void rocks(boolean hyle){
    V mineral=hyle?c(0x9c9089):c(0x5e4337),edge=hyle?c(0xffecd2):c(0xb2ff57);
    for(int i=0;i<(hyle?76:104);i++){
      double q=rand(i,9),b=rand(i,52),dir=rand(i,7),l=fract(rand(i,16)+time*.081);
      double a=i*2.39996-time*(.20+.08*q)-.35*l;
      double r=10.42+1.6*dir-3.72*l;
      V p=free(a,r,(q-.5)*4.3,.57*sin(1.13+time*.3),.28);
      V v=unitRandom(i,98).ry(time*.69);
      double sz=(i<13?.84+q*.51:.066+.55*b*b)*edge(l,.21);
      if(hyle)box(p,new V(sz,sz*.72,sz*.92),a*.95,q+time*.52,.28, mineral,1,.09);
      else prism(p,v,sz,sz*1.33,a-time*.68,mineral,1.,0,6,q*72);
    }
    finishOpaque();
    for(int i=0;i<13;i++){
      double q=rand(i,9),b=rand(i,52),dir=rand(i,7),l=fract(rand(i,16)+time*.081);
      double a=i*2.39996-time*(.20+.08*q)-.35*l;
      V p=free(a,10.42+1.6*dir-3.72*l,(q-.5)*4.3,.57*sin(1.13+time*.3),.28);
      double sz=(.84+q*.51)*edge(l,.21);
      spot(p,sz*2.9,edge,.73);
      if(!hyle)for(int j=0;j<11;j++){
         double u=fract(rand(j,i+3)+time*.25),e=rand(j,i+21),w=sz*(.036+e*.14)*env(u);
         V spl=p.add(tangent(a).mul(sz*u*2.92)).add(unitRandom(j,i+6).mul(sz*(.60+u*.83)));
         prism(spl,unitRandom(i,j+23),w,w*1.33,j+u*5.,mineral,.97,0,4,u);
         if(j%3==0)spot(spl,w*3.83,edge,.72);
      }
      for(int j=0;j<6;j++){
        V d=unitRandom(i,j).ry(time*.62);
        V frag=p.add(d.mul(sz*1.2));double k=.065+.19*rand(i,j+41);
        if(!hyle)prism(frag,d,sz*k,sz*k*2.,i,tint.mix(edge,.45),.89,1,4,q);
        else ray(frag,frag.add(d.mul(k)),k*.5,edge,1.);
      }
      if(!hyle){
        Path seam=t->p.add(polar(t*TAU,sz*1.08*(1.+.16*sin(6.*TAU*t+iota(q))),sz*(.19+.12*sin(t*TAU*4))).rx(time*.64+q*16).rz(q*19+time*.5));
        loop(24,seam,.155*sz,edge,1.28,LINE);
      }
    }
    dust(202,.26,10.3,.21,edge,hyle?SOLID:PULSE,29);
 }
 double iota(double t){return t*TAU;}
 void order(){
    V c=c(0xa8b9ff),d=c(0xffdf98);
    for(int i=0;i<3;i++){
      double rot=(i%2==0?.14:-.16)*time+PI/8*i,h=sin(.7*time+.54*i)*.41;
      double r=7.68+1.34*i;
      Path plane=u->free(u*TAU+rot,r,(r-9.02)*.89,h,.0);
      loop(140,plane,.07,c,.8,LINE);
      for(int j=0;j<8;j++){
        double a=j*.125,phase=TAU*a+rot;V p=plane.at(a);
        ray(p,plane.at(a+.125),.092,i==1?d:c,.83);
        if(i==1){
          V n=p.norm(),q=plane.at(a+.006).sub(p).norm();
          for(double sign:new double[]{1.,-1.}){
            V b=p.add(q.mul(.42*sign));
            ray(p.add(n.mul(.88)),b,.091,d,1.5);ray(p.sub(n.mul(.88)),b,.091,d,1.5);
          }
          spot(p,.65,c,1.2);
        }else star(p,.40,c,1.1,phase);
      }
    }
    dust(54,.14,10.51,.16,white,SOLID,2);
 }
 void entropy(){
    for(int i=0;i<6;i++){
      double a=i*TAU/6-time*.34,j=i,k=rand(i,42);
      Path path=t->polar(a-1.4*t+.068*sin(7.*t+time+j),10.98-2.72*t+.84*sin(t*8.+k*7.4+time*.37),2.06*cos(4.*t+k*6.+time));
      ribbon(54,path,1.13,tint.mix(c(0xadb6ff),.6),1.0,RIP,k*16.);
      for(int z=0;z<40;z++){
        double u=fract(time*(.28+rand(z,7)*.33)+rand(z,i+21)),b=rand(z,i+4),size=.05+.32*b*b;
        V p=path.at(u).add(unitRandom(z,i).mul(.34+1.43*rand(z,39)));
        V dye=(z%3==0)?c(0xbbb9ec):c(0x130e20);
        box(p,new V(size,.71*size,size*.8).mul(edge(u,.17)),time+b*TAU,.4+u*3.,time*.7,dye,.97,.01);
        if(z%7==1)spot(p,size*2.,W,env(u));
      }
    }
 }
 void crystal(boolean frost){
   V ice=frost?c(0x3ca9ff):c(0x43e6ee);
   for(int i=0;i< (frost?7:10);i++){
       double angle=i*TAU/(frost?7:10)-time*.231,v=rand(i,2);
       double l=fract(time*(.291+.063*v)+i*.39),power=edge(l,.28);
       V origin=free(angle,8.12+.87*sin(i*4.54+time*.6),(v-.5)*4,.27,.21);
       for(int z=0;z<(frost?7:3);z++){
         double r=rand(i,z+9),d=rand(z,i+3),a=angle+(z==0?0:(d-.5)*1.81);
         V axis=polar(a,1.,(r-.5)*.76).norm();
         double height=(z==0?2.13:.45+.94*r)*power*(frost?1.:.94);
         V p=origin.add(axis.mul(height*(frost?.6:.43))).add(tangent(angle).mul(z==0?0:(r-.5)*1.55));
         V hue=ice.mix(frost?W:rainbow(d),frost?.39:.64);
         double radius=(frost?.285:.43)*height;
         prism(p,axis,radius,height,angle+time*.7,hue,.94,1,frost?5:6,r);
       }
   }
   finishOpaque();
   for(int i=0;i<(frost?7:10);i++){
       double angle=i*TAU/(frost?7:10)-time*.231,v=rand(i,2);
       double l=fract(time*(.291+.063*v)+i*.39),power=edge(l,.28);
       V origin=free(angle,8.12+.87*sin(i*4.54+time*.6),(v-.5)*4,.27,.21);
       spot(origin,2.12,ice,.61*power);
       for(int j=0;j<14;j++){
          double f=fract(l+rand(i,j)*.52),a=angle+(rand(j,2)-.52)*1.94;
          V dir=polar(a,1.,rand(i,j+3)-.5);
          V p=origin.add(dir.mul(.61+f*(2.+rand(j,i)*2.36))).add(0.,-2.*f*f,0.);
          double r=.047+.165*rand(j,1);
          prism(p,dir.ry(time*2.+j),r,r*1.7,f,ice.mix(W,.38),env(f),1,4,j);
          if(j%5==2)star(p,r*3.85,W,env(f),.23);
       }
   }
   dust(96,.29,10.85,.28,ice.mix(W,.55),STAR,90);
 }
 void aurora(){
    V ver=c(0x2ae5a3),vio=c(0xb161fa);
    for(int j=0;j<3;j++){
       double m=j*TAU/3.-time*(.38+.058*j),p=j*1.731;
       Path path=u->equator(m-2.76*u,11.86+.88*sin(12.*u+time*1.23+p)+.32*cos(u*26.+time*.82+p),
                        .94*sin(m+u*4.6+time*.29)+.39*cos(u*10.7+p+time));
       Path radial=u->NORMAL.add(meridian(m-2.76*u).mul(.25*cos(u*8.35+p+time*.87))).add(ahead(m-2.76*u).mul(.18*sin(7.*u+p-time)));
       strip(176,path,radial,u->(4.18+1.66*sin(9.*u+p+time*.8)+.86*sin(4.*u+time*.93+p))*(.48+.52*env(u)),u->ver,u->1.14,AURORA,p);
       for(int k=0;k<81;k++){
        double u=rand(k,7+j),life=fract(time*.47+rand(k,j));
        V a=path.at(u),b=radial.at(u),point=a.add(b.mul(life*4.23-1.45));
        streak(point,point.add(b.mul(.51+rand(k,89))),.077,ver.mix(vio,life),env(life)*env(u)*.91);
       }
    }
    dust(124,.23,10.6,.26,ver,STAR,1);
 }
 void steam(){
    V mist=c(0xb8daef);
    for(int j=0;j<6;j++){
       double a=TAU*j/6-time*.52,k=j*1.174;
       Path curl=u->equator(a-1.23*u-.13*sin(6.*u+time*.9+k),10.26+1.92*u+.53*sin(8.*u+k-time),
             1.42*cos(k+5.1*u+time*.81)-.98+3.47*u*u);
       for(int z=0;z<33;z++){
          double l=fract(rand(z,19)+time*(.31+.09*rand(z,23))),f=rand(z,j),b=rand(j,z+54);
          V p=curl.at(l).add(unitRandom(z,j).mul(.21+l*1.4));
          double size=(.36+1.4*l)*(.71+.75*f);
          cloud(p,size,b*7.1,mist,.49*edge(l,.28),VAPOR);
          if(z%3==0)card(p.add(0.,-sq(l)*1.78,0.),f*.10+.04,f*.17+.04,.1,hot,env(l)*1.11,BUBBLE,k);
       }
       ribbon(61,curl,.86,hot,.36,SILK,k);
    }
    dust(78,.28,9.58,.091,white,GLOW,48);
 }
 void power(boolean twin){
    V col=twin?c(0x40aeff):c(0x48ffff);
    int m=twin?2:5;
    for(int j=0;j<m;j++){
       double a=TAU*j/m-time*(twin?.36:.38),d=rand(j,6);
       V p=free(a,twin?9.47:10.0,1.94*sin(a+time),.55*sin(.43*time+1.2),.07);
       spot(p,1.33,col,.98);star(p,.94,W,1.48,.68+time*.37);
       if(twin){
         for(int k=0;k<5;k++){
           double ang=TAU*k/5+time*.8;V b=p.add(polar(ang,2.56,.56)).sub(p.norm().mul(2.41));
           bolt(67*j+k,p,b,1.33,col,.106,.85,16,k%2==1);
         }
         V forward=p.norm();
         for(int k=0;k<4;k++){
           double base=TAU*k/4;
           Path beam=u->p.sub(forward.mul(u*3.47)).add(tangent(a).mul(sin(u*9.31+base-time*2.6)*u*1.76)).add(0.,0.,cos(u*10.6+base-time*2.6)*u*1.4);
           ribbon(28,beam,.48,col,.76,FIRE,j);
           ribbon(28,beam,.14,white,1,LINE,8);
         }
       }else{
         V b=free(a-TAU/m,10.,1.94*sin(a-TAU/m+time),.55*sin(.43*time+1.2),.07);
         bolt(j+10,p,b,2.71,col,.138,.93+.44*cos(time*6.+d*16.),29,true);
         V end=polar(a+.48,6.14,.65);
         bolt(j+2,p,end,1.22,col,.085,.95,13,false);
         Path fog=u->p.mix(b,u).add(polar(a-TAU*u/m,1.4*env(u),.46));
         ribbon(20,fog,.88,col,.47,SILK,12.);
       }
    }
    dust(106,.24,10.4,.21,hot,PULSE,74);
 }
 void prismLight(){
    for(int j=0;j<3;j++){
      double a=TAU*j/3-time*.59,k=j*7.12;
      for(int i=0;i<7;i++){
       double phase=(i-3.)/3.;
       Path curve=t->equator(a-2.59*t,12.05+.69*cos(t*5.7+time+k)+.78*phase,1.56*cos(k*.38)+phase*1.21+1.13*sin(7.63*t+k+time*.64+phase*1.45));
       strip(85,curve,null,u->(.124+.072*env(u))*env(u),u->rainbow(time/12.+.57*u+.21*phase+j0(k)),u->edge(u,.14)*1.21,LINE,.14);
       if(i%3==0)ribbon(71,curve,.64,rainbow(time/12.+.33*phase),.27,SILK,k);
       if(i%2==0){
        double x=fract(.17*time+i*.4);
        star(curve.at(x),.48+.32*env(x),W,env(x)*1.35,phase*.43+time*.72);
       }
      }
    }
    dust(122,.27,10.1,.21,white,STAR,4);
 }
 double j0(double k){return k*.036;}
}
