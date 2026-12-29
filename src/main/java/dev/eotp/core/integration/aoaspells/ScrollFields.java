package dev.eotp.core.integration.aoaspells;

import static dev.eotp.core.integration.aoaspells.ScrollArt.*;
import static dev.eotp.core.integration.aoaspells.ScrollStyle.*;
import static java.lang.Math.*;

/** Only handles presentation. AoA supplies the affected actors, positions, potions and terrain. */
final class ScrollFields {
    private ScrollFields(){}
    static void cast(ScrollArt g,ScrollStyle s,V origin,V owner,V forward,V[] marks,double ticks,int seed,double visibility) {
        if(visibility<.01||g.count>=MAX_QUADS)return;
        g.clock(ticks);
        double u=clamp(ticks/s.holdTicks(false)),a=visibility*(1.-ease((u-.54)/.46)),t=ticks*.05;
        int c=s.color,b=s.accent;
        V d=forward.unit(X),x=d.side(),y=x.cross(d);
        V hand=owner.up(1.33).go(d,.54).go(x,.284);
        V floor=origin.up(.037);
        if(s.route==Route.BOLT){
            double q=clamp(ticks/6.5),pulse=(1.-ease(q))*visibility;
            if(pulse<.01)return;
            double r=.222+.119*out(q);
            g.plate(hand,x.mul(r),y.mul(r),c,pulse,20,7,-q*.7,0);
            g.glow(hand,.55,c,pulse*.54);
            g.star(hand,.344,.291,t*3,b,pulse);
            if(s==AQUATIC)g.tide(owner.up(.032),.4+out(q)*1.34,b,pulse,q,.08,5);
            return;
        }
        if(s.route==Route.FALL){
            double r=.59+1.38*out(u);
            if(s==METEOR||s==FIRESTORM)r*=2.35;
            g.tide(floor,r,c,a*.76,t,.043,s==CELESTIAL?8:4);
            if(s==CELESTIAL)g.flat(floor,r,b,.71*a,t,20,8,t,0);
            if(s==LUNAR||s==MOONLIGHT)g.flat(floor,r*.71,b,.71*a,-t,27,0,0,0);
            if(s==NIGHTMARE)g.flat(floor,r*.64,b,.84*a,-t,18,0,0,0);
            return;
        }
        if(s.route==Route.MARK){
            if(marks.length==0) {
                // No invented secondary strike locations if an event was cancelled.
                g.tide(floor,s==STRIKER?1.5:5.1,c,a*.71,t,.087,8);
            }
            for(int i=0;i<marks.length;i++){
                V p=marks[i];
                double z=clamp((ticks-i*.024)/11.5);
                double f=(1.-ease(z))*a;
                if(f>.012){
                    if(s==STRIKER)lightning(g,p,p.up(11.6),c,b,1.2,seed+(int)(ticks/2),f);
                    else lightning(g,p,p.up(6.9),c,b,.53,seed+i*67+(int)(ticks/3),f);
                    g.glow(p.up(.17),1.32,c,f*.62);
                    g.star(p.up(.17),1.17,1.74,.167,b,f);
                }
                if(i%2==0)g.tide(p.up(.043),.23+1.32*out(z),c,.6*a*(1.-u),t,.063,4);
            }
            return;
        }
        double rise=out(u*1.69),snap=a*(1.-ease(u*2.2));
        switch(s) {
            case CANDY->{
                g.tide(floor,1.1+(1.-ease(u))*2.77,c,a,t,.096,5);
                for(int j=0;j<marks.length;j++){
                    V p=marks[j].up(.77);
                    ScrollImpacts.returnThread(g,p,owner.up(.96),j%2==0?c:b,WHITE,u,a,.033,j%2==0?1:-1);
                    double w=ease(u);
                    V q=p.to(owner.up(1.24),w).up(.63*sin(w*PI));
                    g.card(q,.201,.201,0,c,a,25,-t*7+j,0,0);
                    g.card(q.up(.25),.12,.12,0,b,a,25,t*8,0,0);
                    if(j<6)hook(g,q.up(-.19),x,y,c,a,t);
                }
            }
            case JOKER->{
                for(V p:marks){
                    g.tide(p.up(.029),.83,c,a,-t,.077,4);
                    V prev=p;
                    for(int i=1;i<=18;i++){
                        double f=i/18.;
                        V q=p.go(radial(6*PI*f+t*7),.31*(1.-.43*f)).up(f*1.79*rise);
                        g.beam(prev,q,.034,mix(c,b,f),a);
                        prev=q;
                    }
                    for(int j=0;j<4;j++){
                        V q=p.go(radial(t*3+j*PI*.5),rise*.71).up(rise*(.56+j*.47)-.19*u*u);
                        g.card(q,.129,.17,j*1.3+u*4,j%2==0?b:c,a,26,0,0,0);
                    }
                }
            }
            case CONCUSSION->{
                for(int j=0;j<4;j++){
                    double f=clamp(u*2.21-j*.2);
                    double r=6.7*out(f);
                    if(r>.04)g.tide(floor.up(.061*j),r,j%2==0?b:c,(1.-ease(f))*a,t+j,.09-.061*f,5);
                }
                g.burst(floor.up(.39),2.35,u,snap,c,b,seed,21);
                for(V p:marks){
                    for(int j=0;j<4;j++)g.star(p.up(2.13).go(radial(j*PI/2+t*7),.364),.139,.145,t,c,a);
                }
            }
            case ATLANTIC->{
                g.wave(floor,2.98*rise,.83*sin(PI*u),c,a*.84,t,22);
                for(V p:marks)for(int i=0;i<3;i++){
                    V q=p.up(.085+i*.17);
                    double radius=.92-.35*rise+i*.18;
                    g.tide(q,radius,i==1?b:c,a,-t*4+i,.107,3);
                }
            }
            case SHOW->{
                g.burst(owner.up(2.08),3.39,u,snap,c,b,seed,21);
                for(int i=0;i<marks.length;i++){
                    V q=marks[i].up(2.17);
                    g.card(q,.248,.128,0,c,a,18,0,0,0);
                    g.plate(q.up(1.),g.right.mul(.852),Y.mul(1.9),i%2==0?c:b,a*.43,10,t+i,0,0);
                    g.tide(marks[i].up(.032),.91,b,a,t,.06,5);
                }
            }
            case LIGHTSHINE->{
                for(int j=0;j<marks.length;j++){
                    V q=marks[j].up(1.14);
                    g.star(q,.58,.79,u*PI,c,snap);
                    ScrollImpacts.returnThread(g,q,hand,c,b,u,a,.046,j%2==0?1:-1);
                }
                g.orb(hand,.131+.2*rise,c,b,a,t);
                g.card(hand,.54*rise,.54*rise,t,c,a,20,12,-t,0);
            }
            case AMBER->{
                V q=owner.up(.93);
                for(int j=0;j<3;j++)for(int i=0;i<7;i++){
                    double rot=(i+(j%2)*.5)*TAU/7+t*.84;
                    V n=radial(rot);
                    V k=q.go(n,.807+.41*(1.-rise)).up((j-1)*.49-1.24*(1.-rise));
                    g.plate(k,n.side().mul(.41),Y.mul(.41),j==1?c:b,a*.94,29,0,0,0);
                    if(j==1)g.crystal(k,Y,.33,.12,c,b,a,t+i,4);
                }
                g.tide(owner.up(.032),1.44,c,a,t,.054,8);
            }
            case CORAL->{
                for(int i=0;i<marks.length;i++){
                    V center=marks[i].plus(0,1.021,0);
                    g.flat(center,.73,c,a*.57,t,23,i,0,0);
                    for(int j=0;j<3;j++){
                        V tip=center.go(radial(i+j*2.4),.3).up((.11+.28*rng(i+j))*rise);
                        g.ray(center,tip,.071,c,a);
                        V dot=tip.up(u*.67);
                        g.card(dot,.057,.071,0,b,a*.76,30,t+i+j,.51,1);
                    }
                }
            }
            case REJUVENATION->{
                bloom(g,owner,c,b,u,t,a);
                for(V p:marks)bloom(g,p,c,b,u,t,a);
            }
            case NATURE,FUNGAL->{
                g.tide(floor,.33+rise*5.9,c,.61*a,t,.047,9);
                for(int j=0;j<marks.length;j++){
                    V p=marks[j];
                    double f=out(u*1.91-.25*rng(j+seed));
                    if(f<=0)continue;
                    if(s==NATURE){
                        V tip=p.up(f*.83);
                        g.beam(p,tip,.032,c,a);
                        for(int i=0;i<2;i++){
                            double l=i==1?1:-1;
                            g.card(p.up((.24+i*.28)*f).go(g.right,l*.132),.211*f,.09*f,.46*l,c,a,16,0,0,0);
                        }
                        g.star(tip,.142,.182,t+j*2.4,b,a);
                    }else{
                        p=p.up(1.026);
                        for(int i=0;i<3;i++)g.ray(p,p.go(radial(i*2.4+j),.55*f),.042,c,a);
                        V q=p.up(f*(.41+.59*rng(j+seed)));
                        g.beam(p,q,.063,0xffe7db,a);
                        g.arc(q,g.right.mul(.38*f),Y.mul(.221*f),0,PI,.121,b,a,6);
                        g.card(q.up(.06),.4*f,.134*f,0,c,a,4,0,0,0);
                    }
                }
            }
            case SURGE->{
                V base=owner.up(.56).go(d,-.39);
                for(int j:new int[]{-1,1}){
                    V n=x.mul(j);
                    g.arc(base,n.mul(1.65*rise),Y.mul(.75*rise),-.66,1.94,.108,c,a,11);
                    for(int i=0;i<6;i++){
                        V k=base.go(n,.12*i*rise).up(i*.076);
                        V end=k.go(n,(1.53-.135*i)*rise).up((1.04-i*.19)*rise).go(d,-.64);
                        g.ray(k,end,.127,i%2==0?c:b,a);
                    }
                }
                g.tide(floor,rise*1.96,b,a,t,.103,4);
            }
            case WIZARDS->{
                V center=owner.go(d,-.37).up(1.1);
                g.plate(center,x.mul(1.31*rise),Y.mul(1.31*rise),c,a,13,t,0,0);
                for(int j=0;j<4;j++){
                    V v=turn(x,Y,j*PI/2+t);
                    V node=center.go(v,rise*.98);
                    g.plate(node,x.mul(.307),Y.mul(.307),b,a,20,5+j,-t,0);
                    switch(j){
                        case 0->g.star(node,.188,.19,t,c,a);
                        case 1->g.card(node,.166,.166,t,b,a,29,0,0,0);
                        case 2->g.card(node,.146,.181,t,c,a,5,0,0,0);
                        default->g.card(node,.159,.159,t,b,a,27,0,0,0);
                    }
                }
            }
            case RUNIC->{
                V q=owner.go(d,1.27).up(1.13);
                V e=turn(x,y,u*PI*.5),v=turn(y,x,-u*PI*.5);
                for(int i=0;i<3;i++){
                    double r=(.41+i*.154)*rise;
                    for(int j=0;j<4;j++){
                        V first=turn(e,v,(j+.5)*PI/2+i*.144);
                        V next=turn(e,v,(j+1.5)*PI/2+i*.144);
                        g.beam(q.go(first,r),q.go(next,r),.037,i%2==0?c:b,a);
                    }
                }
                g.plate(q,x.mul(.44*rise),y.mul(.36*rise),0x213943,a*.86,23,t,0,0);
                g.beam(q.go(x,-.39*rise).up(.11),q.go(x,.39*rise).up(.11),.045,c,a);
                g.card(q.up(.06),.083,.162,0,0xffd666,a,28,0,0,0);
            }
            default->throw new IllegalArgumentException(s.staff);
        }
    }
    static void lightning(ScrollArt g,V foot,V sky,int c,int b,double width,int seed,double a){
        V prev=sky;
        for(int j=1;j<=12;j++){
            int k=j*19+seed;
            double f=j/12.;
            V q=sky.to(foot,f).go(radial(TAU*rng(k)),(j==12?0:.08+.366*rng(k+1))*width);
            g.beam(prev,q,.16*width,c,.6*a);
            g.beam(prev,q,.045*width,b,a);
            if(j%3==1){
                V h=q.go(radial(k),.74*width).up(-.39);
                g.beam(q,h,.037*width,c,a);
                g.ray(h,h.up(-.73).go(X,rng(k+1)*width),.034*width,b,a);
            }
            prev=q;
        }
    }
    private static void hook(ScrollArt g,V p,V x,V y,int c,double a,double t){
        V e=turn(x,y,t),v=turn(y,x,-t);
        g.arc(p,e.mul(.113),v.mul(.114),0,PI,.038,c,a,9);
        for(int i=0;i<5;i++)g.beam(p.go(e,.113).go(v,-.068*i),p.go(e,.113).go(v,-.068*(i+1)),.041,i%2==0?c:WHITE,a);
    }
    private static void bloom(ScrollArt g,V foot,int c,int b,double u,double t,double a){
        g.tide(foot.up(.014),1.31*out(u),c,.93*a,-t,.053,6);
        for(int j=0;j<6;j++){
            double f=frac(.1667*j+.87*u);
            V p=foot.go(radial(j*2.4+t*2),.532).up(f*2.1);
            g.card(p,.17,.064,j*2.4+t,c,a*sin(PI*f),16,0,0,0);
        }
        ScrollBolts.blossom(g,foot.up(1.89+.26*out(u)),.199*out(u*2),t,c,b,a);
    }
}
