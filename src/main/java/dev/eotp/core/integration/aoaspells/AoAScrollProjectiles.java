package dev.eotp.core.integration.aoaspells;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.AoAStaffSpells.StaffSpell;
import io.redspace.ironsspellbooks.api.util.RaycastBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.registries.*;
import net.neoforged.bus.api.IEventBus;
import java.util.*;
import static dev.eotp.core.integration.aoaspells.ScrollStyle.*;

/** Iron launches the actual spell directly. No global projectile listener or replica staff stack. */
public final class AoAScrollProjectiles {
    private AoAScrollProjectiles() {}
    private record Origin(Vec3 point,Vec3 aim,LivingEntity target,int node,StaffSpell spell,LivingEntity caster) {}
    private static final ThreadLocal<Origin> RING_ORIGIN=new ThreadLocal<>();
    private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,EOTPCore.MOD_ID);
    public static final DeferredHolder<EntityType<?>,EntityType<AoAScrollMissile>> MISSILE=type("aoa_scroll_missile");
    static final DeferredHolder<EntityType<?>,EntityType<AoAScrollMissile>> SUN_TYPE=type("scroll_sun");
    static final DeferredHolder<EntityType<?>,EntityType<AoAScrollMissile>> BOMB=type("scroll_destruction");
    static final DeferredHolder<EntityType<?>,EntityType<AoAScrollMissile>> GHOST=type("scroll_haunter");
    static final DeferredHolder<EntityType<?>,EntityType<AoAScrollMissile>> ROOT=type("scroll_briar");
    private static DeferredHolder<EntityType<?>,EntityType<AoAScrollMissile>> type(String name) {
        return ENTITIES.register(name,()->EntityType.Builder.<AoAScrollMissile>of(AoAScrollMissile::new,MobCategory.MISC)
                .sized(.25f,.25f).clientTrackingRange(8).updateInterval(1).build("eotp_core:"+name));
    }
    public static void register(IEventBus bus){ENTITIES.register(bus);bus.addListener(ScrollCue::register);}

    public static void castFrom(StaffSpell spell,LivingEntity owner,Vec3 point,Vec3 aim,LivingEntity target,int node,Runnable action){
        Origin previous=RING_ORIGIN.get();
        RING_ORIGIN.set(new Origin(point,aim,target,node,spell,owner));
        try{action.run();}finally{if(previous==null)RING_ORIGIN.remove();else RING_ORIGIN.set(previous);}
    }
    private static boolean aimed(ScrollStyle style){return style.route==Route.FALL||style.route==Route.MARK;}
    private static Vec3 aim(LivingEntity owner){
        var hit=RaycastBuilder.begin(owner.level(),owner).range(70).checkForBlocks(true).bbInflation(1)
                .filter(e->e instanceof LivingEntity living && ScrollCombat.eligible(owner,living)).build();
        if(hit.getType()==HitResult.Type.MISS)return null;
        return hit instanceof EntityHitResult e?e.getEntity().position():hit.getLocation();
    }
    public static boolean canCast(ScrollStyle style,LivingEntity caster){
        return caster.isAlive()&&!caster.isSpectator()&&(!aimed(style)||aim(caster)!=null);
    }
    /** Native terrain interactions have no projectile or damage callbacks. */
    public static void interaction(ServerLevel level,ScrollStyle style,LivingEntity caster,Object result) {
        if(!ScrollRules.interaction(style))return;
        var pins=new ArrayList<ScrollCue.Mark>();
        Iterable<?> values=result instanceof Map<?,?> map?map.keySet():result instanceof Iterable<?> list?list:null;
        if(values!=null)for(Object entry:values){
            if(entry instanceof BlockPos pos)pins.add(new ScrollCue.Mark(0,Vec3.atBottomCenterOf(pos)));
            if(pins.size()>=ScrollCue.MAX_MARKS)break;
        }
        ScrollCue.send(level,style,ScrollCue.CAST,caster,null,-1,caster.position(),pins);
    }

    public static void cast(StaffSpell spell,ServerLevel level,LivingEntity caster,int rank){
        var style=spell.style();
        if(ScrollRules.interaction(style))return;
        Origin origin=RING_ORIGIN.get();
        if(origin!=null&&origin.spell==spell&&origin.caster==caster&&style.ring)RING_ORIGIN.remove();
        else origin=null;
        Vec3 at=aimed(style)?aim(caster):caster.position();
        if(at==null)return;
        float power=spell.damageUnit(rank,caster);
        if(style.route==Route.FIELD||style.route==Route.MARK){
            ScrollCombat.field(level,spell,caster,at,power,rank);
            return;
        }
        boolean falling=style.route==Route.FALL;
        int node=origin==null?-1:origin.node;
        Vec3 p=origin==null?caster.getEyePosition().add(0,-.125,0):origin.point;
        // A portal may clip a wall or floor while crouching. Pull the launch point onto the caster's side.
        if(origin!=null){
            Vec3 eye=caster.getEyePosition();
            var obstruction=level.clip(new ClipContext(eye,p,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster));
            if(obstruction.getType()!=HitResult.Type.MISS)
                p=obstruction.getLocation().add(eye.subtract(obstruction.getLocation()).normalize().scale(.16));
        }
        Vec3 dir=origin==null?caster.getLookAngle():origin.aim.subtract(p).normalize();
        if(dir.lengthSqr()<1e-6)dir=caster.getLookAngle();
        LivingEntity home=origin==null?null:origin.target;
        int count=ScrollRules.count(style);
        boolean emitted=false;
        for(int j=0;j<count;j++){
            Vec3 pos=p,heading=dir;
            if(falling){
                Vec3 goal=at;
                if(j>0){
                    double a=j*2.399963229728653, r=.57+.24*j;
                    goal=at.add(Math.cos(a)*r,0,Math.sin(a)*r);
                }
                // Cast only in loaded space. A roof lowers the point of origin, never slips a bolt through it.
                Vec3 floor=goal.add(0,.08,0);
                if(!level.hasChunkAt(BlockPos.containing(floor)))continue;
                Vec3 sky=floor.add(0,6.4+j*1.1,0);
                var cap=level.clip(new ClipContext(floor,sky,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster));
                double h=Math.min(cap.getLocation().y-.19,level.getMaxBuildHeight()-.25);
                if(h<=floor.y+.02)continue;
                pos=new Vec3(goal.x,h,goal.z);
                heading=new Vec3(0,-1,0);
            }else if(style==NOXIOUS){
                Vec3 right=dir.cross(Math.abs(dir.y)>.99?new Vec3(0,0,1):new Vec3(0,1,0)).normalize();
                heading=dir.add(right.scale(ScrollOrbit.spread(j))).add(right.cross(dir).scale(ScrollOrbit.rise(j))).normalize();
            }
            emitted|=launch(level,caster,style,rank,power,node,pos,heading,home,null,false);
        }
        if(emitted)ScrollCue.send(level,style,ScrollCue.CAST,caster,null,node,falling?at:origin==null?caster.position():p);
    }

    static boolean launch(ServerLevel level,LivingEntity caster,ScrollStyle style,int rank,float power,int gate,
                          Vec3 pos,Vec3 direction,LivingEntity target,UUID excluded,boolean planted){
        EntityType<AoAScrollMissile> type=planted?ROOT.get():switch(style){
            case SUN->SUN_TYPE.get();
            case DESTRUCTION->BOMB.get();
            case HAUNTERS->GHOST.get();
            default->MISSILE.get();
        };
        if(!Double.isFinite(pos.lengthSqr()+direction.lengthSqr())||!level.hasChunkAt(BlockPos.containing(pos)))return false;
        var missile=new AoAScrollMissile(type,level);
        missile.configure(caster,style,rank,power,gate,pos,direction,target,excluded,planted);
        return level.addFreshEntity(missile);
    }
}
