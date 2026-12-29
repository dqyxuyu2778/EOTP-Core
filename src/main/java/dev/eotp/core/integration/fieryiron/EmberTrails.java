package dev.eotp.core.integration.fieryiron;

import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;

class EmberTrails extends EmberBatch {
    FieryIronIgnis actor;
    OdachiMotion.Move move;
    double t;
    private static final double[] BEVEL={-1,-.82,-.623,-.57,-.46,-.25,0,.25,.50,.75,1};
    private static final double[] SWELLS={-1,-.81,-.635,-.5,-.38,-.23,-.06,.2,.48,.77,1};
    private static final double[] PRE={2.72,2.64,2.08,3,2.1},POST={1.12,1.34,.28,1.62,.22};
    private Vec3 blade(double time,double u){
        int i=(int)max(0,min(7,floor(u*8)));
        var a=move.chord((float)time,i);
        return a.lerp(move.chord((float)time,i+1),u*8-i);
    }
    private Vec3 edge(double time){return move.edge((float)time,2);}
    void build(){
        switch(move.name()){
            case "SWING_UPPERCUT" -> {
                swipe(23.6,30.06,4.95,.755,false,1.09,26);
                if(t>=24.66&&t<42){
                    var a=blade(24,.5);var v=blade(30,.5).subtract(a);
                    split(a.subtract(v.scale(.08)),a.add(v.scale(step(24,29.5,t)*1.34)),.73*step(24.45,26.72,t),t-24,17.5,48);
                }
                var pt=blade(26,.76);
                star(pt,1.57,(t-25.8)/4.6,1,.88);rain(pt,t-25.8,143,1.08,76);
            }
            case "SMASH" -> {
                swipe(12.7,16,3.85,.73,false,1.07,11);swipe(30,37,3.24,.60,true,1.4,65);
                blast(edge(15),t-15,1161,1.27);var p=blade(34,.76);
                rain(p,t-34,37,1.23,64);star(p,1.79,(t-34)/4.3,1.12,.33);
            }
            case "MAGIC_ATTACK" -> pursuit();
            case "REINFORCED_SMASH","REINFORCED_SMASH_SOUL" -> {
                swipe(20,23,2.96,.554,false,.81,142);swipe(39,42,3.32,.476,false,.80,81);
                blast(edge(42),t-42,554,.82);
                var tag=actor.odachiCast();
                for(int i=0;i<4;i++){
                    int on=i==0?23:42;double d=t-on;
                    if(d< -4||d>22)continue;
                    if(d<0){if(i<2)star(blade(t,.5),.96,-d/4,.83,.2);continue;}
                    if(tag.getInt("Release")!=on)continue;
                    var point=OdachiSkills.point(tag,"Aim");var ray=OdachiSkills.reinforced(actor,point,i);
                    var a=local(ray.a());var b=local(ray.b());
                    split(a,b,.77,d,i==0?10:12,19+i);
                    var v=b.subtract(a).scale(.5);var m=a.lerp(b,.5);
                    if(abs(m.y/v.y)<1.25)blast(m.subtract(v.scale((m.y-.03)/v.y)),d,55+i,.69);
                    if(i<2){rain(m,d,53+i,1,62);star(local(point),2,d/5,1.2,.27);}
                }
            }
            case "EARTH_SHUDDERS_ATTACK" -> {
                for(int k=0;k<3;k++){
                    int on=OdachiSkills.QUAKE[k];double a=t-on;
                    swipe(on-3.2,on,2.86,.483,true,.84,125+k);
                    if(a<0||a>=34)continue;
                    var p=actor.odachiCast().contains("Wave"+k+"X")?local(OdachiSkills.waveOrigin(actor,k)):edge(on);
                    p=new Vec3(p.x,max(.012,p.y),p.z);
                    blast(p,a,85+k,k==0?1.05:1.18);
                    for(int j=0;j<OdachiSkills.count(k);j++)wave(p,a,k,j);
                }
            }
            case "FRACTURE" -> {
                swipe(21,25,2.96,.55,false,.93,19);swipe(161.75,165.6,3.4,.81,false,1.26,31);
                eclipse();
            }
        }
    }
    private void pursuit(){
        var tag=actor.odachiCast();int at=tag.getInt("Release");
        for(int i=0;i<OdachiSkills.PURSUIT.length;i++){
            int on=OdachiSkills.PURSUIT[i];double d=t-on;
            if(d< -18||d>=22)continue;
            swipe(on-PRE[i],on+POST[i],i==4?2.1:2.4,i==4?.32:.408,false,.69,246+i);
            if(d<0){
                var a=blade(t,.5);var b=a.lerp(local(OdachiSkills.aim(actor)),step(-18,-14,d));double f=sat(1+d/18);
                quad(a,b,cross(a,b).scale(.031+.035*f+.032*pow(f,4)),11,1,1,f,1,(d+17)/5);
                star(a,.24+.34*f,0,.57+.45*f,t*.03);
                if(f>.28)star(b,.16+.23*f,.1,.73,t*.03);
            }else if(at==on){
                // Latch the exact endpoints used by the authoritative release, even if the target moves.
                var a=local(OdachiSkills.point(tag,"StartCut"));var b=local(OdachiSkills.point(tag,"EndCut"));
                var hit=b.subtract(b.subtract(a).normalize().scale(2));
                split(a,b,.97,d,18.5,27+i);star(hit,2.21,d/5.2,.99,.14+i*.93);
                rain(hit,d,941+i,1,58);
            }
        }
    }
    private void swipe(double a,double b,double win,double ratio,boolean tip,double wind,int seed){
        if(t<a||t>b+win+6)return;
        double first=max(a,t-win),last=min(b,t);
        if(last>first+.015){
            int n=(int)ceil((last-first)*12);
            Vec3[] r=new Vec3[n+1];double[] u=new double[n+1];
            for(int i=0;i<=n;i++){
                r[i]=edge(first+(last-first)*i/n);
                if(i>0)u[i]=u[i-1]+r[i].distanceTo(r[i-1]);
            }
            double length=u[n],pull=sat((t-b)/win),phase=(t-a)*.22,peak=step(.02,.42,length)*step(1,.21,pull);
            double size=ratio*(tip?.05+.95*step(a,a+3.4,last):1);
            Vec3[] prev=null;Vec3 prevTop=null,prevLine=null,prevLip=null;double age0=0;
            for(int i=0;i<=n&&peak>.001;i++){
                double time=first+(last-first)*i/n,s=u[i]/length;
                double width=size*(.43+.57*pow(sin(PI*s*.59),.84))*(1-.09*pull),age=(t-time)/win;
                var q=new Vec3[BEVEL.length];
                for(int j=0;j<q.length;j++)q[j]=blade(time,max(-.05,min(1.165,1-width*(BEVEL[j]+.623)*.86)));
                var v=q[2].subtract(q[6]).normalize();
                var near=r[min(i+1,n)].subtract(r[max(i-1,0)]).normalize();
                double ripple=pow(max(0,sin(s*PI)),.55);
                var top=q[5].add(Y.scale(tip?1.14:.83).subtract(near.scale(.67)).subtract(v.scale(.44))
                        .scale((.66+wind*.78)*ripple)).add(0,.07,0).subtract(near.scale(wind*.91*ripple));
                var line=q[2].add(v.scale(.067+.031*sin(s*11.3+seed)));var lip=v.scale(.051*ripple);
                if(i>0){
                    double start=u[i-1]/length;
                    for(int j=1;j<q.length;j++)patch(prev[j-1],q[j-1],q[j],prev[j],start,s,BEVEL[j-1],BEVEL[j],
                        3,seed,max(2.5,length*1.21),age0*.73,age*.73,(.91+.09*sin(PI*s))*peak,phase);
                    patch(prev[5],q[5],top,prevTop,start,s,-1,1,14,seed-3.416,max(2,length*1.13),age0*.83,age*.83,peak*.89,phase*1.22);
                    patch(prevLine.subtract(prevLip),line.subtract(lip),line.add(lip),prevLine.add(prevLip),
                        start,s,-1,1,12,43,.6,pull,pull,.63*peak,phase);
                }
                prev=q;age0=age;prevLine=line;prevLip=lip;prevTop=top;
            }
        }
        for(int i=0;i<(tip?80:48);i++){
            int id=seed*781+i;double f=a+(b-a)*(.022+.952*rng(id,0)),elapsed=t-f,q=elapsed/(win+1.4+2.05*rng(id,1));
            if(q<=0||q>=1)continue;
            double h=1-ratio*.68*rng(id,2);
            var pos=blade(f,h);var tangent=pos.subtract(blade(f-.0833,h)).normalize();
            var normal=tangent.cross(edge(f).subtract(blade(f,0))).normalize();
            var v=Y.scale(.42+.85*rng(id,3)).add(normal.scale(1.55*(rng(id,4)-.5))).subtract(tangent.scale(.27+.85*rng(id,5)));
            var spawn=pos.add(v.scale(.53).add(tangent).scale(elapsed*.046));double alpha=min(1,q*5)*(1-q*q);
            var end=spawn.add(v.scale((.15+.52*rng(id,6))*wind)).add(0,1.08*q,0);
            boolean smoke=i%4==0;
            jet(spawn,end,(.12+.28*rng(id,7))*(smoke?2.4:1),smoke?6:5,i,q,alpha*.74,elapsed*.16);
            var ember=spawn.add(v.scale(q));jet(ember,ember.add(tangent.scale(.17)),.018,7,id,q,alpha,0);
        }
    }
    private void split(Vec3 a,Vec3 b,double w,double age,double life,double seed){
        if(age<0||age>=life||a.distanceToSqr(b)<.0001)return;
        var dir=b.subtract(a);double length=dir.length(),p=age/life;
        var side=cross(a,b);quad(a,b,side.scale(w*1.22),0,seed,1.62*length,p,1,0);
        star(a,1.84*w,p/.19,.64,seed*.48);star(b,.86*w,p/.14,.62,seed);
        for(int sign:new int[]{1,-1}){
            Vec3 bank=a,tip=a;
            for(int i=1;i<=42;i++){
                double u=i/42.,bend=pow(max(0,sin(PI*u)),.66);
                var v=a.add(dir.scale(u)).add(side.scale(sign*w*bend*(.23+.1*step(.01,.3,p))));
                double size=w*(.19+.72*step(.01,.35,p))*step(.96,.35,p);
                var up=v.add(side.scale(sign*bend*size*(.56+.23*cos((u*4+p+seed)*2*PI))))
                        .add(Y.scale(.34).add(dir.normalize().scale(-.62-.33*sign)).scale(size*bend));
                patch(bank,v,up,tip,(i-1)/42.,u,-1,1,14,seed+.78*sign,length*1.42,p*.68,p*.68,
                        step(0,.25,p)*.86*step(.95,.68,p),p*2.41);
                bank=v;tip=up;
            }
        }
        for(int i=0;i<26;i++){
            var v=a.lerp(b,rng(i,24));var ember=v.add(side.scale((rng(i,9)-.5)*w*4*p)).add(0,p*.84,0);
            jet(ember,ember.add(dir.normalize().scale(.22)),.026,7,i,p,1-p,0);
        }
    }
    private void wave(Vec3 o,double a,int k,int j){
        double theta=OdachiSkills.angle(k,j),seed=2.12*j+31*k+19.2;
        var d=new Vec3(sin(theta),0,cos(theta));var side=Y.cross(d);
        double fade=step(22,17.5,a);
        double radius=OdachiSkills.radius(k,min(a,21)),h=OdachiSkills.height(k,a),w=OdachiSkills.breadth(k,a);
        if(fade>.001&&h>.01){
            var center=o.add(d.scale(radius));
            double face=eye.subtract(center).dot(side)>0?1:-1;
            double proj=abs(side.dot(view));
            for(int half=0;half<2;half++){
                Vec3[] prev=null;Vec3 prevLip=null;
                for(int i=0;i<=32;i++){
                    double u=i/32.,tip=sqrt(4*u*(1-u));
                    double bow=(sqrt(max(.00001,1-pow((2*u-1)*.970296,2)))-.241922)/.758078;
                    var mid=center.add(Y.scale(u*h)).add(d.scale(w*(.4-1.72*(1-bow)-.245*pow(max(0,bow),1.15))));
                    double breadth=tip*w*(1+.09*cos(u*12+.6*a+seed));
                    Vec3[] row=new Vec3[SWELLS.length];
                    for(int l=0;l<row.length;l++){
                        double s=SWELLS[l],bulge=s<-.635?.46*(.635+s):sin((s+.635)*PI*.72)*.25;
                        row[l]=mid.subtract(d.scale((s+.635)*breadth*.96))
                                .add(side.scale(breadth*bulge*face*(half==0?1:-1)));
                        if(i>0&&l>0)patch(prev[l-1],row[l-1],row[l],prev[l],(i-1)/32.,u,SWELLS[l-1],s,4,seed+.8*half,
                                6,.35+.22*(1-fade),.35+.22*(1-fade),fade*(half==0?1:.94-.59*proj),a*.24);
                    }
                    var end=row[5].subtract(d.scale((.4+1.84*tip)*min(1,a*.23))).add(0,.36+.42*tip,0)
                            .add(side.scale(.12*sin(u*12+a*.28+seed)));
                    if(half==0&&i>0)patch(prev[5],row[5],end,prevLip,(i-1)/32.,u,-1,1,14,seed,4.46,.31,.31,fade*.84,a*.24);
                    prev=row;prevLip=end;
                }
            }
        }
        if(a<1.1)return;
        for(int l=0;l<30;l++){
            int id=7535+k*175+j*31+l;
            double hit=rng(id,0)*18,dt=a-hit,p=dt/(5+6*rng(id,1));
            if(p<=0||p>=1)continue;
            var origin=o.add(d.scale(OdachiSkills.radius(k,hit)-.6*step(1,4,a)));
            var v=origin.add(0,dt*.085,0).add(side.scale((rng(id,3)-.52)*.093*dt));
            var b=v.add(0,.16+1.32*pow(rng(id,4),2),0).subtract(d.scale(.56+.86*rng(id,5)));
            if(l%3!=1)jet(v,b,.19+.17*rng(id,6),5,id,p,1-p,dt*.22);
            jet(b,b.add(d.scale(.17)).add(0,.08,0),.013,7,id,p,1-p,0);
        }
        if(a<28)quad(o,o.add(d.scale(radius)),side.scale(.072),10,seed,7,a/28,step(28,19,a)*.79,0);
    }
    private void eclipse(){
        Vec3 hub=new Vec3(-.23,.09,1.19);
        if(t<25){
            var tip=edge(t);
            star(tip,.92*step(13,21,t)*step(24,21,t),0,.95,.04+sin(t*.3)*.12);
            for(int j=0;j<145;j++){
                double u=(rng(j,1)+t*.053)%1,r=(4+4.2*rng(j,2))*pow(1-u,1.26),a=PI*2*rng(j,3)+u*.79;
                var p=new Vec3(r*cos(a),(.29+2.45*rng(j,4))*(1-u)+.03,r*sin(a)).add(tip.scale(u*u));
                jet(p,p.add(tip.subtract(p).normalize().scale(.21)),.015,7,j,u,step(0,13,t),0);
            }
            return;
        }
        double shock=t-25;
        if(shock<29){
            blast(hub,shock,1317,1.72);
            ring(hub,2+24*(1-exp(-shock*.228)),.6,shock/19,.95);
        }
        if(t>=29&&t<169)for(var c:ArenaBarrage.BY_TICK.get((int)t))rift(c);
        double glow=step(26,39,t)*step(173,156,t);
        for(int i=0;i<325;i++){
            double r=5+22*sqrt(rng(i,0));
            if(r>29*glow)continue;
            double a=2*PI*rng(i,1),p=((t-26)/(11+22*rng(i,2))+rng(i,3)+1)%1;
            var dir=new Vec3(cos(a),0,sin(a));var start=dir.scale(r).add(0,.026+.7*pow(p,1.35),0);
            var top=start.add(Y.scale(.91).subtract(dir.scale(.35)).add(dir.cross(Y).scale(.54)).normalize()
                    .scale((.6+3.4*pow(rng(i,4),1.7))*pow(sin(PI*p),.54)));
            boolean dust=i%2==1;
            jet(start,top.add(0,dust?1.8:0,0),dust?1.75:.64,dust?6:5,i,p,glow*sin(PI*p)*.87,t*.134);
        }
        if(t<150)return;
        double age=t-157;
        if(age<0){
            double u=step(-7,0,age);
            ring(hub,21*(1-u)+1.92,.62,.19,u);
            return;
        }
        double radius=2+28*(1-exp(-age*.21));
        ring(hub,radius,.67,age/17,1.96);if(age>1.2)ring(hub,.86*radius,.42,age/17,1.56);
        star(hub.add(0,2.3,0),8.2,age/5.4,.63,.035);
        rain(hub,age,2713,5.92,336);
        for(int j=0;j<670;j++){
            int id=j+7134;double r=3+19*sqrt(rng(id,1)),q=rng(id,2)*2*PI;
            double dt=age-r*.176-.63*rng(id,3),p=dt/(6+6*rng(id,4));
            if(p<=0||p>=1)continue;
            var dir=new Vec3(cos(q),0,sin(q));var side=dir.cross(Y);
            var start=dir.scale(r+p*1.65).add(0,.11,0);
            var top=start.add(Y.scale(.92).add(dir.scale(.76)).add(side.scale(.21)).normalize()
                    .scale((1.25+7.2*pow(rng(id,5),1.7))*pow(sin(PI*p),.42)));
            boolean coal=rng(id,6)>.56;
            jet(start,top.add(0,coal?1.71:0,0),coal?2.1:1.04,coal?6:5,j,p,pow(sin(PI*p),.48),t*.19);
            double lift=dt*(.28+1.66*rng(id,7)-.10*dt);
            if(lift>.1){
                var rock=start.add(dir.scale(dt*(.12+.62*rng(id,8)))).add(0,lift,0);
                double u=dt*1.38+q;var right=side.scale(cos(u)).add(Y.scale(sin(u)));
                quad(rock,rock.add(right.scale(.65)),right.cross(dir).scale(.47),13,j,1,p,.98,0);
            }
        }
    }
    private void rift(ArenaBarrage.Cut c){
        double age=t-c.start();if(age<0||age>=c.life())return;
        double l=c.left(age),r=c.right(age),open=c.opening(age),progress=age/c.life();
        if(r-l<.002||open<.001)return;
        // ArenaBarrage coordinates are fixed in the world. The blade and pressure effects use the cast heading.
        var a=c.point(l).yRot(angle);var b=c.point(r).yRot(angle);var axis=c.axis().yRot(angle);
        var center=c.center().yRot(angle);
        double pr=sat(.5+eye.subtract(center).dot(axis)/c.length());
        double coverage=step(3,10.6,center.add(axis.scale((pr-.5)*c.length())).distanceTo(eye));
        if(coverage<.001)return;
        var base=cross(a,b);var side=c.side().yRot(angle);
        var normal=base.add(side.scale(base.dot(side)>0?.44:-.44)).normalize();
        double width=4.95*c.width()*(.58+.42*open)*(.56+.44*coverage);
        double op=(c.main()?1:.88)*coverage*min(1,.32+open);
        double heat=(1-(1-open)*(1-open))*step(.06,.29,progress)*coverage;
        int sign=c.seed()<50?1:-1;
        Vec3 prev=a,v=Vec3.ZERO,bank=a,top=a;
        for(int i=1;i<=24;i++){
            double u=i/24.,start=(i-1)/24.;var p=a.lerp(b,u);
            double w=width*sqrt(max(0,1-pow(2*u-1,6)));var off=normal.scale(w);
            patch(prev.subtract(v),p.subtract(off),p.add(off),prev.add(v),start,u,-1,1,
                    c.main()?2:1,c.seed(),max(2,c.length()*.78),progress,progress,op,t*.12);
            if((c.main()||c.seed()<22)&&heat>.003){
                var foot=p.add(off.scale(.26*sign));
                var roof=foot.add(normal.scale(sign*(.96+.24*sin(u*33+c.seed()))).subtract(axis.scale(.71)).add(0,.39,0).scale(w));
                patch(bank,foot,roof,top,start,u,-1,1,14,c.seed(),c.length()*.85,progress*.73,progress*.73,heat*.8,t*.26);
                bank=foot;top=roof;
            }
            prev=p;v=off;
        }
    }
}

