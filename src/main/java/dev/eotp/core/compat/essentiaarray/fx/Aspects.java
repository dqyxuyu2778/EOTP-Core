package dev.eotp.core.compat.essentiaarray.fx;

import static java.lang.Math.*;
/** Composite aspects. Spatial cues use the same block scale as the emitter's carrier. */
abstract class Aspects extends Elements{
 Aspects()throws Exception{}
 void alien(){
   V other=c(0x90ffaf),sepia=c(0xd6915c);
   for(int i=0;i<7;i++){
    double k=i*TAU/7,a=k-time*.29,h=sin(k*3+time)*1.55;
    V pivot=polar(a,8.75+h*.55,h*1.46),l=tangent(a).add(0,0,.53*cos(k+time)).norm(),u=circle(a),n=l.cross(u);
    for(int j=0;j<4;j++){
     double offset=(j-1.5)*.54,len=1.46+j*.49,r=.59+.15*j;
     Path warp=t->pivot.add(l.mul(len*cos(t*TAU))).add(u.mul(.41*offset+r*sin(t*TAU))).add(n.mul(offset*1.4+.27*cos(t*TAU*2.+time+k)));
     loop(52,warp,.15,j%3==1?other:sepia,1.-.17*j,LINE);
     if(j==0)ribbon(38,warp,.67,INDIGO,.47,SILK,k);
    }
    V p=pivot.add(u.mul(.42));
    cloud(p,2.02,k,c(0x120818),.93,INK);
    star(p,1.00,other,1.,a-.32);
   }
   dust(75,.24,10.74,.24,sepia,STAR,5);
 }
 void elixir(){
    V oil=c(0x2ce3a1),lime=c(0xb6ff21);
    for(int j=0;j<2;j++){
      double k=PI*j-time*.52;
      Path track=t->equator(k-3.53*t,12.11-.93*t,1.42*sin(6.28*t+.71*time+k)+.43*sin(13.*t+k));
      ribbon(84,track,1.27,oil,.81,WATER,k);
      ribbon(74,track,.12,lime,.74,LINE,k);
    }
    for(int i=0;i<150;i++){
      double life=fract(time*(.14+.16*rand(i,13))+rand(i,8)),phi=i*2.39996-time*.22+sin(life*TAU)*.09;
      V p=equator(phi,12.71-2.67*life+1.18*sin(i+time*.87),1.43*sin(i*2.71+time*.54)+6.34*life-2.07);
      double sz=(.108+1.09*pow(rand(i,18),4))*edge(life,.18),q=rand(i,7)+time;
      V dye=oil.mix(lime,.84*sq(rand(i,9)));
      card(p,sz,sz,0,dye,1.22,BUBBLE,i);
      spot(p,sz*1.89,dye,.52);
      if(sz>.45){
        V loc=p.add(polar(q,sz*1.15,.61*sz));double r=sz*.31;
        card(loc,r,r,0,lime,1.04,BUBBLE,i);
        star(p.add(-sz*.38,sz*.41,sz*.28),sz*.63,W,.95,.28);
      }
    }
 }
 void auras(boolean source){
   V a=source?c(0x9534ff):c(0xe869a9),b=source?c(0x7de6ff):c(0xfddacf);
   for(int i=0;i<(source?4:3);i++){
     double k=TAU*i/(source?4:3),theta=k-time*(source?.61:.41);
     Path orbit=u->equator(theta-3.1*u,12.48-1.36*u+.39*cos(k+u*9.-time*1.45),2.39*sin(u*5.6+k+time*.32)+.66*cos(7.2*u+k));
     ribbon(91,orbit,source?1.3:2.26,a,source?.73:.56,SILK,k);
     strip(96,orbit,null,t->(.17+.16*cos(t*7.+time+k))*env(t)+.11,t->a.mix(b,.25+.22*sin(t*9.5)),t->edge(t,.21),source?WIND:SILK,k);
     for(int j=0;j<47;j++){
       double u=fract(rand(j,i+1)+time*.29),l=rand(j,i+19),h=rand(j,i+29),r=.06+.40*sq(h);
       V p=orbit.at(u).add(NORMAL.mul(l*2.-1.)).add(meridian(theta-3.1*u).mul(.76*sin(j+time)));
       if(j%8==0)star(p,r*2.,b,env(u),k+time*.27);
       if(source)streak(p.sub(ahead(theta-3.1*u).mul(.36+h*.57)),p,.026+r*.18,b,env(u));
       spot(p,r,a.mix(b,h),.85*env(u));
     }
   }
   if(!source)for(int i=0;i<81;i++){
      double phase=i*2.3999-.37*time,t=fract(time*.13+rand(i,5));
      V p=equator(phase,12.41-2.9*t+.6*sin(i+time),3.11*sin(2*phase+i)+t*1.01);
      cloud(p,.6+rand(i,6)*1.75,i,a.mix(b,t),env(t)*.6,VAPOR);
      star(p,.15+.48*rand(i,7),W,env(t),time*.7);
   }else for(int j=0;j<6;j++){
      double k=j*TAU/6.-time*.49,f=fract(.36*time+j*.218);
      Path curl=u->equator(k-1.12*u-.11*sin(3.29*u+k+time),12.54-2.19*u,.71*sin(k)+2.72*sin(4.*u+k+time));
      ribbon(57,curl,.26,a,.69,PULSE,k);
      V tip=curl.at(f);spot(tip,1.77,a,env(f)*1.03);star(tip,.82,b,env(f)*1.4,.16+f);
      for(int n=0;n<16;n++){
        double h=fract(rand(n,j)+time*.43);V p=tip.add(unitRandom(n,j).mul(h*1.31));
        star(p,.11+.19*rand(n,16),hot,env(h)*env(f),.12);
      }
   }
 }
 void clash(boolean feral){
   V edge=feral?c(0xfcb142):c(0xff311d),glare=feral?c(0xffedac):c(0xffb58c);
   for(int j=0;j<3;j++){
     double k=TAU*j/3.-time*(feral?.27:.36),phase=fract(.72*time+.339*j);
     V center=polar(k,9.53,sin(k*3.+time)*1.31),h=tangent(k),v=circle(k).mul(.69).add(Z.mul(.73));
     if(feral){
       for(int i=-1;i<=1;i++){
         double l=fract(phase-.047*i),f=ease(l*4.15),x=i*1.04;
         V a=center.sub(h.mul(3.23+.27*x)).add(v.mul(x+1.42)),b=center.add(h.mul(4.13-abs(x))).add(v.mul(x-1.41)),m=center.add(v.mul(x-1.1)).add(Z.mul(.8));
         Path gouge=t->bez(a,m,b,t*f);
         double alive=edge(l,.18)*(1.-ease((l-.64)/.36));
         ribbon(32,gouge,.93,edge,.81*alive,SILK,x);
         ribbon(32,gouge,.43,glare,1.43*alive,LINE,x);
         ribbon(32,gouge,.61,edge,alive*.91,RIP,x);
         spot(gouge.at(.86),.79,glare,env(l));
       }
     }else for(int dir=-1;dir<=1;dir+=2){
       double side=dir;
       Path cut=t->center.add(h.mul((t-.5)*9.26)).add(v.mul((t-.5)*side*4.08+sin(t*PI)*1.09-1.1)).add(Z.mul(.46*cos(5.*t)));
       double w=edge(phase,.20)*.84+.21;
       ribbon(45,cut,.51,edge,.93*w,SILK,side);
       ribbon(45,cut,.24,side>0?edge:glare,1.32*w,LINE,side);
       double u=(dir>0?phase:1-phase);
       spot(cut.at(u),.85,glare,w*edge(u,.14));
     }
     double flare=fract(phase-.37);V impact=feral?center.add(h.mul(1.9)):center;
     if(!feral)star(impact,1.82,glare,1.47*pow(env(1.-pow(1.-flare,5)),3.),k+.1);
     for(int i=0;i<48;i++){
       double u=fract(flare+rand(i,j)*.17),q=rand(i,j+31);
       V dir=unitRandom(i,23+j);V p=impact.add(dir.mul((1.-sq(1.-u))*(1.42+q*2.73))).add(0,-.51*u*u,.0);
       streak(p.sub(dir.mul(.69*(1.-u)+.07)),p,.041+.097*q,edge.mix(glare,q),env(sqrt(u)));
     }
   }
   dust(74,.32,10.,.18,edge,PULSE,81);
 }
 void nerves(boolean heart){
    V warm=heart?c(0xff1437):c(0xff9155),cool=heart?c(0xff6552):c(0xc788ff);
    double beat=fract(1.14*time),wave=exp(-sq((beat-.21)*18.))+.62*exp(-sq((beat-.44)*14.));
    if(heart){
      for(int j=0;j<5;j++){
        double k=j*TAU/5.-time*.24,shift=sin(k*7.);
        Path artery=t->free(k-1.68*t,9.06+.46*sin(t*8.36+shift)+wave*.36,1.81*cos(k+t*9.),.54*shift,.16);
        ribbon(60,artery,.65+.18*wave,warm,.68,SILK,k);
        ribbon(60,artery,.18+wave*.08,cool,.94,LINE,k);
        for(int i=0;i<23;i++){
          double t=.09+.79*rand(i,j),q=rand(i,j+11),sign=i%2==0?-1:1,a=k-1.68*t;
          V root=artery.at(t),dir=circle(a).mul(sign);
          V end=root.add(dir.mul(1.+1.13*q)).sub(tangent(a).mul(1.35+q));
          Path vein=s->bez(root,root.add(dir).add(Z.mul(.4)),end,s).add(dir.mul(.15*sin(s*8.+q*17.)));
          strip(16,vein,null,s->.097*(1.-s)+.02,s->warm.mix(cool,s),s->.86+.28*wave,LINE,q);
          V fork=vein.at(.55);ray(fork,fork.add(dir.mul(.82)).sub(tangent(a).mul(.35)),.056,.0,warm,cool,.84,.11,LINE);
        }
        spot(artery.at(beat),1.32,cool,env(beat));
      }
    }else {
      int n=33;
      V[] soma=new V[n];
      for(int i=0;i<n;i++){
        double a=i*TAU/n-time*.18;
        soma[i]=polar(a,7.21+rand(i,3)*3.9+.44*sin(a*7.+time),3.24*sin(i*.79+time*.84));
      }
      for(int i=0;i<n;i++){
        V p=soma[i],hue=warm.mix(cool,rand(i,9));
        double f=fract(1.05*time+i*.21),m=pow(env(f),9);
        spot(p,.68+.81*m,hue,1.11);star(p,.46+.39*m,white,1.34,i+time*.29);
        for(int j=1;j<=3;j++){
          V b=soma[(i+j)%n];
          V q=p.mix(b,.56).add(unitRandom(i,j).mul(.82));
          Path connect=u->bez(p,q,b,u);
          loop(12,connect,.080+.045*m,hue,.81,LINE);
          double t=fract(f+.5*j);
          spot(connect.at(t),.41,hue,env(t)*1.8);streak(connect.at(sat(t-.13)),connect.at(t),.141,white,env(t));
          V fork=connect.at(.65);ray(fork,fork.add(unitRandom(i,j+22)),.055,0,hue,cool,.81,.12,LINE);
        }
      }
    }
    dust(98,.2,10.77,.17,warm,STAR,86);
 }
 void avarice(){
   for(int i=0;i<630;i++){
     double f=fract(rand(i,0)+time*(.23+rand(i,12)*.34)),q=rand(i,8);
     double a=(i%4)*TAU*.25 +time*.35+.74*q-f*f*2.64;
     V p=free(a,10.39+rand(i,3)*1.2-3.12*f,(rand(i,34)-.38)*4.73,.27*sin(i+time*.74),.11);
     double r=.037+.134*sq(rand(i,5));V d=GOLD.mix(c(0xffff9d),q);
     streak(p.add(tangent(a).mul(.13+.68*f*f)),p,r,d,edge(f,.22));
     if(i%6==0)star(p,r*2.94,d,edge(f,.17),time*.33+q);
   }
   for(int j=0;j<4;j++){
      double k=j*PI*.50+time*.35;
      Path path=t->free(k+.4-t*t*2.64,11.-3.12*t,1.28*sin(t*6.6+k),.25*sin(k),.11);
      ribbon(60,path,1.07,GOLD,.57,SILK,k);ribbon(60,path,.18,white,.88,PULSE,k);
   }
 }
 void souls(boolean ghost){
   V glow=ghost?c(0xb5f158):c(0xbb85ff),edge=ghost?c(0x526631):c(0x81ecff);
   int n=ghost?8:15;
   for(int j=0;j<n;j++){
      double k=(j+1)*TAU/n,a=k-time*(ghost?.46:.71),r=8.23+1.66*sin(k*7.+time*.78);
      double drift=rand(j,31),span=ghost?.79:.48+drift*.49;
      Path wisp=u->free(a+(1.-u)*span,r+.46*sin(time*2.35+u*6.+k)+.52*sin(2.28*u+k),3.33*sin(k*1.68+u*1.24+time*.64),.44*sin(k),.10);
      V loc=wisp.at(1.),shade=glow.mix(edge,drift*.74);
      double flash=.57+.41*sin(k*4.3+2.0*time);
      if(ghost)cloud(loc,1.44,k,c(0x353a0e),.67,INK);
      ribbon(42,wisp,ghost?.81:.61,shade,.64,SILK,k);
      ribbon(43,wisp,ghost?.32:.15,glow,.96,ghost?FIRE:WIND,k);
      for(int i=0;i<3;i++){
        double s=i*TAU/3.;
        Path thread=t->wisp.at(t).add(polar(a+(1.-t)*span,.50*(1.-t)*sin(t*8.+time*3.5+s),.52*(1.-t)*cos(t*8.+time*3.5+s)));
        ribbon(43,thread,.071,edge.mix(W,.24),.91,LINE,s);
      }
      spot(loc,1.21+.45*flash,shade,1.3);
      if(ghost)card(loc,.39,.59,a,glow,1.32,BUBBLE,drift);
      star(loc,ghost?.41:.36+flash*.68,white,1.14,time*.56+k);
   }
   dust(123,.21,10.9,.19,glow,GLOW,1);
 }
 void fabric(){
   V metal=c(0xabc79c),energy=c(0xa4fff2);
   for(int j=0;j<5;j++){
     double k=TAU*j/5.-time*.22,t=fract(.36*time+.2*j),p=1.-ease((cos(TAU*t)+.16)*.88);
     V center=polar(k,9.1,2.9*sin(k*1.6+time*.5));double w=.24;
     for(int i=0;i<27;i++){
       V grid=new V(i%3-1,i/3%3-1,i/9-1).mul(.553).ry(t*TAU).rz(k);
       V drift=unitRandom(i,j).rz(time*1.1).mul(2.31+rand(i,28));
       V at=center.add(grid).add(drift.mul(1.-p));
       box(at,new V(w,w,w),t*TAU+(1.-p)*i*.56,(1.-p)*2.,k,metal,.95,.12+.3*p);
     }
   }
   finishOpaque();
   for(int j=0;j<5;j++){
     double k=TAU*j/5.-time*.22,t=fract(.36*time+.2*j),p=1.-ease((cos(TAU*t)+.16)*.88);
     V center=polar(k,9.1,2.9*sin(k*1.6+time*.5));
     for(int i=0;i<27;i+=2){
       V delta=unitRandom(i,j).rz(time*1.1).mul(2.31+rand(i,28));
       V loc=center.add(delta.mul(1.-p));
       ray(loc,center,.087,.0,energy,metal,env(p),0,PULSE);
     }
     spot(center,1.71,energy,.7*p);
     star(center.add(.53,.53,1.15),.67,energy,p*.84,time*.72);
   }
   dust(92,.32,10.4,.24,energy,PULSE,42);
 }
 V stem(int j,double s,boolean gold){
   double angle=j*TAU/3.-time*.14-(gold?2.0:2.29)*s;
   return free(angle,9.+.73*sin(angle*4.+time*.82+j)+.47*cos(12.*s-j),1.71*sin(time*.55+6.38*s+j),.45*cos(j+time*.16),.16);
 }
 void garden(boolean gold,boolean bloom){
    V dark=gold?c(0x8a4c18):c(0x1b602f),bud=gold?c(0xe59417):c(0x27e162),leaf=gold?c(0xffec72):c(0xbeff48);
    for(int i=0;i<3;i++){
      int j=i;double k=j*TAU/3.,growth=.72+.28*sin(time*1.32+j);
      Path stalk=t->stem(j,t*growth,gold);
      ribbon(74,stalk,.20,dark,1.,FLAT,k);ribbon(71,stalk,.074,bud,.91,LINE,k);
      for(int n=1;n<=(bloom?9:18);n++){
        double u=.025+.05*n+(bloom?.042*n:0),a=k-time*.14-2.24*u,scale=.76+.34*sin(time*1.1+u*4.+k);
        V o=stalk.at(u),d=polar(a,n%2==0?.78:-.78,.51*cos(j+n+time*.83)).sub(tangent(a).mul(.37));
        V q=o.add(d.mul(scale*1.34)),b=o.add(d.mul(.57)).add(tangent(a).mul(.32));
        Path twig=t->bez(o,b,q,t);
        ribbon(12,twig,.094,bud,.93,FLAT,k);
        if(bloom&&(n%2==0||n==1)){
           for(int m=0;m<6;m++){
              double angle=m*TAU/6.+.51*time+n;
              V p=polar(angle,1.,.28);
              petals(q.add(p.mul(scale*.46)),p,scale*.77,m%2==0?leaf:bud,1.,.76*sin(time+m));
           }
           spot(q,scale*.85,leaf,1.2);star(q,.52,W,1.3,a);
        }else{
          petals(q,d.sub(tangent(a).mul(.5)),.64*scale+.24,bud.mix(leaf,rand(n,j+3)),.98,.77*sin(j+n+time*1.16));
          petals(twig.at(.51),d.add(tangent(a).mul(1.29)),.44*scale+.09,bud,.83,.65*sin(n+time));
        }
        if(gold){
          for(int v=0;v<3;v++){
           double r=rand(n,v+8);V z=twig.at(.46+.21*v),tip=z.add(d.rz(r*1.8-.95).mul(.4+r*.81));
           ray(z,tip,.072,.014,GOLD,leaf,.96,.43,LINE);
           spot(tip,.30,leaf,.94);
          }
        }
      }
    }
    for(int j=0;j<68;j++){
       double f=fract(time*.3+rand(j,3)),a=j*2.40-.16*time-.25*f;
       V p=polar(a,8.47+rand(j,12)*2.4,2.1*sin(a*2.+time+j)).add(.64*sin(f*4.+j),1.22-2.86*f,0);
       if(j%3==0)petals(p,unitRandom(j,2).rz(6.*f),.31+rand(j,3)*.29,leaf,env(f),time*.98+j);
       else star(p,.13+rand(j,3)*.23,leaf,env(f),a);
    }
 }
 void mortal(){
   V cold=c(0x71f1ff),warm=c(0xffb46b);
   for(int j=0;j<2;j++){
     double s=j*PI-.24*time;
     Path p=t->polar(s-t*PI,9.09,1.5*sin(t*6.28+s));
     Path axis=t->polar(s-t*PI,1.38*sin(t*18.85-time*2.2),1.65*cos(t*18.85-time*2.2));
     Path a=t->p.at(t).add(axis.at(t)),b=t->p.at(t).sub(axis.at(t));
     ribbon(135,a,.17,warm,1.12,LINE,s);
     ribbon(135,b,.17,cold,.96,LINE,s);
     for(int i=1;i<32;i++){
       double u=i/32.,k=env(u),pulse=pow(.5+.5*cos(u*9.42-5.2*time),9.);
       V x=a.at(u),y=b.at(u);
       ray(x,y,.11,.11,warm,cold,k*(.54+pulse),k*(.54+pulse),LINE);
       spot(x,.19+.25*pulse,warm,.93*k);spot(y,.19+.25*pulse,cold,.93*k);
       if(i%4==2)star(x,.42,white,k,.2);
     }
   }
   dust(64,.32,10.52,.18,white,STAR,5);
 }
 void sharpen(){
   V blue=c(0x476dff),hot=c(0xffb84a);
   for(int i=0;i<4;i++){
    double k=i*PI*.5-.72*time;
    Path rail=t->free(k+1.17*t,9.22-1.8*t+1.19*sin(t*PI),2.21*sin(6.2*t+k),.35*sin(k),.11);
    ribbon(56,rail,1.18,blue,.68,SILK,k);ribbon(56,rail,.24,blue,1.26,LINE,k);ribbon(56,rail,.075,white,1.15,LINE,k);
    V tip=rail.at(.08);spot(tip,1.23,blue,1.86);star(tip,1.03,W,1.42,k);
    for(int j=0;j<78;j++){
      double f=fract(time*(.91+.83*rand(j,i+6))+rand(j,i)),q=rand(j,22);
      V v=tangent(k).add(circle(k).mul(.83)).add(unitRandom(j,i).mul(q*.92));
      V p=tip.add(v.mul(f*(1.4+q*3.27))).add(0,-f*f*1.64,0.);
      streak(p.sub(v.mul(.10+.59*q)),p,.05+.072*q,j%4==0?hot:blue.mix(W,.43),env(f)*1.21);
    }
   }
 }
 void rays(){
   for(int j=0;j<8;j++){
     double a=j*PI*.25+time*.14,r=8.54+1.06*cos(j*3.+time*.78),b=.57+.43*pow(.5+.5*cos(time*2.47+j*2.73),4.);
     V p=polar(a,r,2.73*sin(2.*a+time*.74));
     star(p,2.1*b+.83,tint,2.15*b,.24);
     spot(p,1.84*b+.52,GOLD,b);
     for(int i=0;i<15;i++){
       V dir=polar(i*2.4+time*.27,.82,rand(i,j)*1.1-.55);
       V q=p.add(dir.mul((1.05+rand(i,j+15)*3.0)*b));
       ray(p,q,.19*.98*b,.0,tint,white,1.02*b,0.,LINE);
     }
   }
   for(int i=0;i<160;i++){
     double q=rand(i,24),a=i*2.39996+.22*time,f=fract(time*.52+q);
     V x=polar(a,6.53+1.15*rand(i,14),4.*cos(i));
     ray(x,x.add(circle(a).mul(2.69+2.45*rand(i,9))),.048+.069*q,.0,GOLD,white,env(f)*.71,.04,LINE);
   }
   dust(132,.26,10.71,.28,white,STAR,31);
 }
}