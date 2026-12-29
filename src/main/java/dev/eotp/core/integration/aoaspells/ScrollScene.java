package dev.eotp.core.integration.aoaspells;

import java.util.*;
import static dev.eotp.core.integration.aoaspells.ScrollArt.*;
import static dev.eotp.core.integration.aoaspells.ScrollStyle.*;
import static java.lang.Math.*;

/** A short, bounded visual history. It has no gameplay dependencies and never affects the native hit count. */
final class ScrollScene {
    record Mount(V center,V right,V vertical,V back){}
    record Actor(V foot,V look,double yaw,boolean self,boolean hidden,double scale,boolean crouch,Mount mount) {
        Actor(V foot,V look,double yaw,boolean self,boolean hidden) {
            this(foot,look,yaw,self,hidden,1.,false,null);
        }
        V right(){return new V(cos(yaw),0,sin(yaw));}
        V back(){return new V(sin(yaw),0,-cos(yaw));}
        V portal(int node,double seconds){
            if(mount!=null)return mount.center.go(mount.right,ScrollOrbit.right(node,seconds))
                    .go(mount.vertical,ScrollOrbit.up(node,seconds)).go(mount.back,.044*ScrollOrbit.UNIT);
            var offset=ScrollOrbit.offset(node,seconds,scale,crouch);
            return foot.up(offset.y()).go(back(),offset.back()).go(right(),offset.x());
        }
    }
    record Pin(int id,V point){}
    interface Actors { Actor find(int id); }
    private record Cue(ScrollStyle s,int kind,int owner,int target,int gate,V p,Pin[] marks,long start,int seed) {
        double life(){
            if(kind==CAST&&gate>=0)return 4.4;
            if(kind==CAST&&s.route==Route.BOLT)return 6.5;
            if(kind==PULSE)return 4.5;
            return s.holdTicks(gate>=0);
        }
    }
    static final Pin[] NONE=new Pin[0];
    static final int MAX_EVENTS=128;
    final ArrayDeque<Cue> recent=new ArrayDeque<>();
    private int index;
    int size(){return recent.size();}
    void reset(){index=0;recent.clear();}
    void add(ScrollStyle s,int kind,int owner,int target,int gate,V at,Pin[] marks,long tick){
        if(s==null || (gate>=0&&!s.ring) || gate>=ScrollOrbit.GATES)return;
        if(gate>=0 && kind!=CAST){
            double radius=s==NOXIOUS?.89:kind==BURST?1.1:.61;
            for(var iter=recent.descendingIterator();iter.hasNext();){
                Cue old=iter.next();
                if(tick-old.start>2)break;
                if(old.s!=s||old.kind!=kind||old.owner!=owner||old.gate<0)continue;
                if(old.target!=target&&kind==ENTITY)continue;
                if(old.p.sub(at).sq()<radius*radius)return;
            }
        }
        if(recent.size()>=MAX_EVENTS)recent.removeFirst();
        recent.add(new Cue(s,kind,owner,target,gate,at,marks,tick,++index*147+73*s.ordinal()));
    }
    void expire(long tick){
        recent.removeIf(q->tick<q.start||tick-q.start>q.life()+1);
    }
    void draw(ScrollArt g,long tick,float partial,Actors viewers){
        double sec=ScrollOrbit.seconds(tick,partial);
        for(var it=recent.descendingIterator();it.hasNext()&&g.count<MAX_QUADS;){
            var fx=it.next();
            double age=tick-fx.start+partial;
            if(age<0||age>=fx.life()||g.eye.sub(fx.p).sq()>96.*96.)continue;
            Actor caster=viewers.find(fx.owner);
            boolean ring=fx.gate>=0;
            boolean fp=caster!=null&&caster.self;
            V to=caster==null?fx.p:caster.foot.up(1.12);
            if(ring&&caster!=null&&to.sub(fx.p).sq()<64*64)
                to=caster.portal(fx.gate,sec);
            if(fx.kind==CAST){
                if(ring){
                    if(caster==null||fp||caster.hidden||to.sub(fx.p).sq()>9.)continue;
                    V across=caster.mount!=null?caster.mount.right.unit(caster.right()):caster.right();
                    V above=caster.mount!=null?caster.mount.vertical.unit(Y):turn(Y,caster.back(),caster.crouch?-.5:0.);
                    g.gate(fx.s,to.go(g.toward,.015),across,above,age);
                    continue;
                }
                if(fx.s.route==Route.BOLT&&(fp||caster==null||caster.hidden))continue;
                V owner=caster!=null?caster.foot:fx.p;
                V dir=caster!=null?caster.look:X;
                V[] points=fx.marks.length==0?EMPTY:new V[fx.marks.length];
                int n=0;
                for(Pin mark:fx.marks){
                    Actor mob=mark.id==0?null:viewers.find(mark.id);
                    V at=mob!=null&&mob.foot.sub(mark.point).sq()<20*20?mob.foot:mark.point;
                    if(at.sub(fx.p).sq()<=96*96)points[n++]=at;
                }
                if(n!=points.length)points=Arrays.copyOf(points,n);
                ScrollFields.cast(g,fx.s,fx.p,owner,dir,points,age,fx.seed,fp&&fx.s.route==Route.FIELD?.71:1.);
            }else{
                Actor target=fx.target==0?null:viewers.find(fx.target);
                V foot=target!=null?target.foot.up(.021):fx.p.up(.022);
                if(foot.sub(fx.p).sq()>25*25)foot=fx.p;
                if(fx.s==SHYRE&&caster!=null)foot=caster.foot.up(.021);
                double cameraFade=.2+.8*ease((fx.p.sub(g.eye).length()-.23)/.87);
                if(fp&&fx.s==ROSIDIAN)to=caster.foot.up(1.15).go(caster.look,.42);
                ScrollImpacts.hit(g,fx.s,fx.kind,fx.p,foot,to,age,ring,fx.seed,cameraFade);
            }
        }
    }
    private static final V[] EMPTY=new V[0];

    /** One representative per overlapping resting cluster and caster, only for the current frame. */
    static final class Groups {
        static final int LIMIT=96;
        final V[] where=new V[LIMIT];
        final ScrollStyle[] kind=new ScrollStyle[LIMIT];
        final int[] from=new int[LIMIT];
        int count;
        void begin(){count=0;}
        boolean accept(ScrollStyle style,int owner,V p,boolean ring,boolean stationary){
            if(!ring||!stationary||!(style==SUN||style==DESTRUCTION||style==ROSIDIAN))return true;
            double r=style==SUN?1.19:style==DESTRUCTION?.94:1.;
            for(int i=0;i<count;i++)
                if(kind[i]==style&&from[i]==owner&&where[i].sub(p).sq()<=r*r)return false;
            if(count==LIMIT)return false;
            where[count]=p;kind[count]=style;from[count++]=owner;
            return true;
        }
    }
}
