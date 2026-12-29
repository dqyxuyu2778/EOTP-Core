package dev.eotp.core.integration.aoaspells;

import static dev.eotp.core.integration.aoaspells.ScrollArt.*;
import static dev.eotp.core.integration.aoaspells.ScrollStyle.*;
import static java.lang.Math.*;

final class ScrollImpacts {
    private ScrollImpacts(){}
    static void returnThread(ScrollArt g,V from,V to,int c,int b,double t,double a,double width,double curve){
        if(from.sub(to).sq()>96*96)return;
        double end=out(t*1.13),start=ease((t-.19)/.79);
        if(end<=start)return;
        V prev=null;
        V n=to.sub(from).unit(X).side();
        for(int j=0;j<=12;j++){
            double u=start+(end-start)*j/12.;
            V q=from.to(to,u).up(sin(PI*u)*.77).go(n,.26*curve*sin(PI*u)+.16*sin(u*TAU*2.1+t*9.)*sin(u*PI));
            if(prev!=null)g.beam(prev,q,width,mix(c,b,j/12.),a*(.35+.65*j/12.));
            prev=q;
        }
        g.orb(prev,width*2.18,b,WHITE,a,t);
    }
    static void briar(ScrollArt g,V ground,double age,int seed,boolean ring,double fade){
        double u=age*.05;
        double r=(ring?.65:1.)*(.93+.061*sin(u*5))*out(age/5.);
        g.clock(age);
        g.tide(ground.up(.022),r*1.44,0xd04663,.57*fade,u,.05,7);
        int n=ring?4:7;
        for(int i=0;i<n;i++){
            double j1=2.4*i+.023*seed;
            V n1=radial(j1),x=radial(j1+PI/2);
            double h=(.41+.61*rng(i+seed))*r;
            V p=ground.go(n1,r*(.1+.12*(i%3)));
            V prev=p;
            for(int j=1;j<=6;j++){
                double f=j/6.;
                V q=p.go(n1,r*.51*f).go(x,r*.18*sin(f*TAU)*f).up(h*f*(1.+.06*sin(5*u+i)));
                g.strip(prev,q,.083*r*(1.18-f),.065*r*(1.08-f),0x773828,.98*fade,0,0,0,0);
                if(j%2==1)g.ray(q,q.go(x,(j==1?1:-1)*.146*r).up(.155*r),r*.07,0xe0776c,fade);
                prev=q;
            }
            if(i%2==0)ScrollBolts.blossom(g,prev,.108*r,u+i,0xef336b,0xffbf65,fade);
        }
    }
    static void hit(ScrollArt g,ScrollStyle s,int type,V p,V foot,V returnTo,double ticks,boolean ring,int seed,double opacity){
        double u=clamp(ticks/(type==PULSE?4.5:s.holdTicks(ring)));
        double k=out(u),a=(1.-ease((u-.29)/.71))*opacity;
        if(a<.015)return;
        double t=ticks*.05,r=s.scale(ring);
        int c=s.color,b=s.accent;
        g.clock(ticks);
        if(type==PULSE){
            g.card(p,(.15+.91*k)*r,(.15+.87*k)*r,t,c,.75*a,3,seed%18,.08,3);
            g.glow(p,.87*r,b,.42*a);
            return;
        }
        boolean major=type==BURST;
        if(major)r*=s==SUN?2.78:s==DESTRUCTION?2.16:1.28;
        if(s==NOXIOUS)r*=.89;
        double snap=1.-ease(ticks/(ring?3.3:5.6));
        double peak=snap*a;
        g.glow(p,r*(.92+.72*k),c,(.59*snap+.23)*a);
        g.star(p,(.45+.69*k)*r,(.31+.85*k)*r,seed*.43+.61*u,mix(b,WHITE,.48),peak);
        g.burst(p,1.16*r,clamp(u*1.28),a,c,b,seed,ring?(major?10:5):(major?27:15));
        switch(s){
            case FIRE,FIRESTORM->{
                V center=s==FIRESTORM?foot:p;
                double size=s==FIRESTORM?1.75*r:r;
                for(int i=0;i<(ring?3:7);i++){
                    V q=center.go(radial(2.4*i+u),size*(.05+.4*k)*rng(seed+i+3));
                    g.card(q.up(size*(.12+.51*u)),.268*size,size*(.52+.35*rng(i)),.26*sin(t*6+i),i%3==1?b:c,a,12,i,0,0);
                    g.card(q.up(size*1.32*u),size*.035,size*.087,.32*seed,0x982820,a,28,0,0,0);
                }
                if(s==FIRESTORM)g.tide(foot,size*(1.04+.59*k),c,.78*a,u,.137,12);
            }
            case FIREFLY->{
                // The actual children are separate tracked shots. No extra visual-only split missiles.
                for(int i=0;i<(ring?3:7);i++){
                    V q=p.go(radial(2.399*i+u),r*(.1+.62*k)).up(r*(.12+.5*u)*sin(i+4.));
                    g.star(q,.196*r,.194*r,i-t*4,b,a*(.61+.38*cos(i+t*21)));
                }
            }
            case AQUATIC,WATER,MOONLIGHT->{
                int n=s==AQUATIC?2:3;
                for(int j=0;j<n;j++){
                    double v=clamp(1.28*u-.12*j),sz=r*(s==AQUATIC?.32+out(v)*1.17:1.68-.88*ease(v));
                    V o=foot.up(r*(.063+j*.161+sin(v*PI)*.18));
                    g.tide(o,sz,j%2==0?c:b,a*(1.-v*.43),j+t*3,.072,3);
                    if(s==MOONLIGHT)g.card(o.go(radial(3.*u+2.1*j),sz*.51),r*.22,r*.21,2*j-u,b,a,27,0,0,0);
                }
                if(s==AQUATIC){
                    g.wave(foot,.91*r*k,.61*r*(1.-u),b,a*.76,t,ring?7:12);
                    for(int i:new int[]{-1,1})g.card(p.go(g.right,i*r*.32*k),.46*r,.13*r,i*(1.-k)*1.7,c,a,16,0,0,0);
                }
            }
            case WIND->{
                V d=p.sub(returnTo).unit(X),e=d.side(),v=e.cross(d);
                for(int j=0;j<3;j++){
                    V mid=p.go(d,(1.3*k-j*.326)*r);
                    double w=(.3+.41*k-.074*j)*r;
                    g.plate(mid,v.mul(w),e.mul(w),j==1?b:c,a,3,4*u-j,.088,3);
                }
            }
            case BARON,POWER->{
                for(int i=0;i<3;i++){
                    V j=p.up((.28+.32*i-.94*k)*r);
                    for(int n:new int[]{-1,1}){
                        V side=j.go(g.right,.264*r*n).up(.23*r);
                        g.beam(j,side,.059*r,i==1?b:c,a);
                        if(s==BARON)g.ray(side,side.go(g.right,.13*r*n).up(.219*r),.086*r,b,a);
                    }
                }
            }
            case MECHA->{
                for(int i=0;i<6;i++){
                    double t1=i*PI/3;
                    V q=p.go(turn(g.right,g.up,t1),r*(.118+.429*k)).up(-r*u*u*.34);
                    g.card(q,r*.191,r*.182,t1+u*1.2,c,a,29,0,0,0);
                    g.ray(q,q.up(.13*r),.036*r,b,a);
                }
                g.card(p,.49*r,.49*r,-k*1.2,b,peak*.77,24,10,t*2,0);
            }
            case GHOUL,NIGHTMARE,HAUNTERS->{
                for(int i=0;i<4;i++){
                    V q=p.go(radial(1.57*i+.96*k),.62*r*k).up(sin(2.4*i+u)*r*.36);
                    g.fog(q,.53*r,c,.81*a,i);
                    g.card(q,.16*r,.094*r,.25*sin(i+u),b,a,18,0,0,0);
                }
                if(s==NIGHTMARE)g.tide(foot,(1.1+k)*r,b,.77*a,k,.076,8);
            }
            case POISON,NOXIOUS->{
                double h=s==POISON?1.:.38;
                for(int i=0;i<(ring?4:9);i++){
                    V q=(s==POISON?p:foot).go(radial(i*2.4+u),r*(.08+.77*k)*(.56+.43*rng(seed+i))).up(h*r*(.07+.94*frac(.69*i+u)));
                    if(s==NOXIOUS)g.fog(q,r*(.39+.27*u),i%2==0?0x3f9327:c,.61*a,i);
                    g.card(q,.081*r,.086*r,i,i%2==0?b:c,a,30,i,.71,.31);
                }
                if(s==NOXIOUS)g.tide(foot,(.36+k)*r,c,.79*a,-u*4,.067,5);
                else for(int i:new int[]{-1,1})g.ray(p.go(g.right,.14*i*r).up(.24*r),p.go(g.right,.08*i*r).up(-.28*r),.101*r,b,peak);
            }
            case WITHER,PRIMORDIAL,UNDERWORLD->{
                if(s==UNDERWORLD){
                    for(int j=0;j<3;j++){
                        V anchor=foot.go(radial(j*TAU/3),.83*r);
                        for(int i=0;i<6;i++){
                            V mid=anchor.to(p.up(.21*r),(i+.5)/6.);
                            g.card(mid,.069*r,.161*r,.32*sin(i*PI*.5),i%2==0?c:b,a,3,0,.17,1);
                        }
                    }
                    g.fog(foot,.89*r,DARK,.89*a,seed%27);
                } else if(s==WITHER) {
                    g.fog(p.up(.21),.71*r,DARK,.73*a,3);
                    for(int i=0;i<(ring?4:10);i++){
                        V q=p.go(radial(i*2.4+u),r*(.12+.55*k)).up(r*(rng(i)+u)*.66);
                        g.card(q,.055*r,.143*r,(3.*rng(i))+u*4,i%3==0?b:c,a,28,0,0,0);
                    }
                }else{
                    for(int i=0;i<6;i++){
                        V d=radial(i*TAU/6);
                        V q=foot.go(d,.49*r*k).go(d.side(),.16*r);
                        g.beam(foot.up(.012),q,.061*r,DARK,a);
                        g.ray(q,foot.go(d,1.14*r*k),.053*r,DARK,a);
                    }
                    g.tide(foot.up(.014),r*(1.73-.95*k),b,.71*a,t,.045,5);
                }
            }
            case CELESTIAL,METEOR,LUNAR->{
                for(int i=0;i<3;i++){
                    double size=(.17+k*(1.18+.54*i))*r;
                    g.flat(foot.up(.036+.12*i),size,i==1?b:c,a*(1.-i*.17),k*(i==1?-1:1),20,s==CELESTIAL?8:5,u,0);
                    if(s==METEOR){
                        V q=foot.go(radial(i*2.4+seed),size*.51).up(.547*r*sin(u*PI)+.04);
                        g.crystal(q,radial(t+i),.344*r,.113*r,0x502c27,c,a,t*9,4);
                    }
                    if(s==LUNAR)g.card(p.go(g.right,r*(i-1)*.27),.71*r,.92*r,k*3+i*.8,b,a,27,0,0,0);
                }
            }
            case TANGLE->briar(g,foot,ticks,seed,false,a);
            case DESTRUCTION,SUN->{
                for(int j=0;j<(ring?3:5);j++){
                    double v=clamp(u*1.32-j*.074),w=(.11+out(v)*1.12)*r;
                    g.card(p,w,w*.94,t,j%2==0?b:c,a*(1.-v),3,j,.17-.107*v,6);
                    V q=p.go(radial(j*2.399+seed),.79*r*k).up(.275*r*sin(j*3.088+u));
                    if(s==SUN)g.card(q,.37*r,.65*r,sin(j+u),j%2==0?b:c,a,12,t+j,0,0);
                    else g.crystal(q,q.sub(p),.325*r,.127*r,DARK,j%2==0?b:c,a,3.*t+j,4);
                }
            }
            case ROSIDIAN->{
                if(type==ENTITY){
                    ScrollBolts.blossom(g,p,.337*r*k,t,b,0xffefad,a);
                    returnThread(g,p,returnTo,b,0x88ff88,u,opacity,.037*r,.72);
                }
            }
            case SHYRE->{
                for(int i=0;i<5;i++){
                    V m=foot.go(radial(2.4*i),r*(.28+.41*k)).up(r*(.48+u));
                    g.crystal(m,Y,r*(.85+.33*k),.087*r,c,i%2==0?WHITE:b,a,i*2.4+u*3.,4);
                }
                g.tide(foot,1.27*r,c,a,3.*u,.076,4);
            }
            case ULTIMATUM->{
                V top=foot.up(2.03);
                double tilt=sin(u*PI*3.1)*.43*(1.-ease(u));
                g.beam(top.up(-.13*r),top.up(.33*r),.031*r,WHITE,a);
                for(int v:new int[]{-1,1}){
                    V end=top.go(turn(g.right,Y,tilt),v*r*.58);
                    V lower=end.up(-.28*r);
                    int h=v==-1?c:b;
                    g.beam(top,end,.043*r,h,a);
                    g.beam(end,lower,.033*r,h,a);
                    g.arc(lower,g.right.mul(.191*r),Y.mul(.104*r),PI,PI,.038*r,h,a,6);
                }
            }
            default->{}
        }
    }
}
