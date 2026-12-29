package dev.eotp.core.integration.aoaspells;

import dev.eotp.core.integration.AoAStaffSpells.StaffSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.damage.DamageSources;
import io.redspace.ironsspellbooks.registries.MobEffectRegistry;
import java.util.*;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import static dev.eotp.core.integration.aoaspells.ScrollStyle.*;

/** The same server-side resolver for scrolls, books, the ring, split shots and timed pulses. */
public final class ScrollCombat {
    private ScrollCombat() {}
    public static boolean eligible(LivingEntity caster, LivingEntity victim) {
        return caster!=victim && caster.level()==victim.level() && victim.isAlive() && !victim.isSpectator()
                && !victim.isInvulnerable() && !(victim instanceof Player p && p.isCreative())
                && !caster.isAlliedTo(victim) && !victim.isAlliedTo(caster)
                && !DamageSources.isFriendlyFireBetween(caster,victim);
    }
    private static boolean visible(ServerLevel level,LivingEntity caster,Vec3 from,LivingEntity to) {
        return level.clip(new ClipContext(from,to.getBoundingBox().getCenter(),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,caster)).getType()==HitResult.Type.MISS;
    }
    static List<LivingEntity> nearby(ServerLevel world,LivingEntity caster,Vec3 p,double r) {
        var list=world.getEntitiesOfClass(LivingEntity.class,new AABB(p,p).inflate(r),e->
                eligible(caster,e)&&e.getBoundingBox().distanceToSqr(p)<=r*r);
        list.sort(Comparator.comparingDouble(e->e.distanceToSqr(p)));
        return list;
    }
    static void status(LivingEntity target,Holder<MobEffect> effect,int ticks,int amplifier,LivingEntity source) {
        if(target.isAlive())target.addEffect(new MobEffectInstance(effect,ticks,amplifier,false,true,true),source);
    }
    /** A new typed source per victim is important. Never edit global hurt timers or shared damage objects. */
    private static boolean deal(StaffSpell spell,LivingEntity caster,AoAScrollMissile shot,LivingEntity victim,
                                float amount,boolean pulse,int rank){
        if(!(amount>0)||!Float.isFinite(amount)||!eligible(caster,victim))return false;
        var style=spell.style();
        boolean child=shot!=null&&shot.fragment();
        var damage=shot==null?spell.getDamageSource(caster):spell.getDamageSource(shot,caster);
        if(ScrollRules.multi(style,shot!=null&&shot.gate()>=0,child,pulse))damage.setIFrames(0);
        int fire=ScrollRules.fireTicks(style,child,pulse);
        if(fire>0)damage.setFireTicks(fire);
        float leech=ScrollRules.leech(style,pulse);
        if(leech>0)damage.setLifestealPercent(leech);
        if(!DamageSources.applyDamage(victim,amount,damage))return false;
        // All status, movement and follow-up effects require a successful hit.
        if(!victim.isAlive())return true;
        if(pulse){
            if(style==ROSIDIAN)status(victim,MobEffects.MOVEMENT_SLOWDOWN,25,1,caster);
            return true;
        }
        int bonus=2*Math.clamp(rank-1,0,15);
        switch(style){
            case WATER -> status(victim,MobEffectRegistry.CHILLED,60+bonus,0,caster);
            case WIND -> shove(victim,victim.position().subtract(caster.position()),1.15,.23);
            case BARON -> {
                if(caster.getRandom().nextFloat()<.2f)status(victim,MobEffectRegistry.BLIGHT,100+bonus,3,caster);
            }
            case POWER -> status(victim,MobEffects.WEAKNESS,100+bonus,0,caster);
            case MECHA -> status(victim,MobEffectRegistry.REND,80+bonus,ScrollRules.GEAR_REND,caster);
            case POISON -> status(victim,MobEffects.POISON,80+bonus,1,caster);
            case NOXIOUS -> status(victim,MobEffects.POISON,60+bonus,0,caster);
            case WITHER -> status(victim,MobEffects.WITHER,80+bonus,0,caster);
            case PRIMORDIAL -> {
                status(victim,MobEffects.WITHER,60+bonus,0,caster);
                status(victim,MobEffectRegistry.SOUL_BURN,100+bonus,3,caster);
            }
            case UNDERWORLD -> {
                if(!victim.onGround())shove(victim,Vec3.ZERO,0,-1.34);
                status(victim,MobEffectRegistry.SLOWED,35+bonus,0,caster);
            }
            case NIGHTMARE -> {
                status(victim,MobEffects.POISON,60+bonus,0,caster);
                status(victim,MobEffectRegistry.BLIGHT,60+bonus,1,caster);
            }
            case TANGLE -> status(victim,MobEffects.MOVEMENT_SLOWDOWN,38+bonus,5,caster);
            case LUNAR -> status(victim,MobEffects.GLOWING,200+bonus,0,caster);
            case MOONLIGHT, ATLANTIC -> status(victim,MobEffectRegistry.SLOWED,80+bonus,1,caster);
            case CANDY -> shove(victim,caster.position().subtract(victim.position()),.92,.13);
            case JOKER -> status(victim,MobEffects.LEVITATION,32+bonus,1,caster);
            case CONCUSSION -> {
                shove(victim,victim.position().subtract(caster.position()),1.17,.27);
                status(victim,MobEffectRegistry.SLOWED,26+bonus,3,caster);
            }
            case ULTIMATUM -> {
                if(victim.distanceToSqr(caster)>4.)shove(victim,caster.position().subtract(victim.position()),.84,.05);
                status(victim,MobEffectRegistry.BLIGHT,70+bonus,1,caster);
            }
            default -> {}
        }
        return true;
    }
    private static void shove(LivingEntity e,Vec3 direction,double h,double v) {
        double response=Math.clamp(1.-e.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE),0.,1.);
        if(response<=0)return;
        Vec3 n=new Vec3(direction.x,0,direction.z).normalize();
        e.push(n.x*h*response,v*response,n.z*h*response);
        e.hurtMarked=true;
    }

    private static boolean contact(StaffSpell spell,LivingEntity owner,AoAScrollMissile shot,LivingEntity victim){
        var style=spell.style();
        float ratio=victim.getHealth()/Math.max(1.f,victim.getMaxHealth());
        float f=ScrollRules.contact(style,shot.fragment(),victim.isInWaterOrRain(),!victim.onGround(),ratio,
                style==GHOUL?owner.getRandom().nextFloat():0);
        return deal(spell,owner,shot,victim,shot.getDamage()*f,false,shot.rank());
    }
    static boolean impact(ServerLevel level,AoAScrollMissile shot,StaffSpell spell,LivingEntity owner,Vec3 at,LivingEntity target){
        var s=spell.style();
        if(target!=null && !contact(spell,owner,shot,target))return false;
        if(s==FIREFLY && !shot.fragment() && target!=null)ScrollSpecial.split(level,shot,owner,target,at);
        if(s==SHYRE)ScrollSpecial.warp(level,spell,owner,at,shot.getDeltaMovement());
        if(ScrollRules.radius(s)>0)burst(level,shot,spell,owner,at,target);
        return true;
    }
    /** The directly struck entity is never counted a second time by its own splash. */
    static void burst(ServerLevel world,AoAScrollMissile shot,StaffSpell spell,LivingEntity owner,Vec3 at,LivingEntity direct){
        double r=ScrollRules.radius(spell.style());
        if(r>0)radial(world,shot,spell,owner,at,direct,r,ScrollRules.fraction(spell.style()),false);
    }
    static void pulse(ServerLevel world,AoAScrollMissile shot,StaffSpell spell,LivingEntity owner,float fraction){
        double r=switch(spell.style()){case SUN->3.1;case ROSIDIAN->1.55;default->1.32;};
        radial(world,shot,spell,owner,shot.position(),null,r,fraction,true);
        if(spell.style()==HAUNTERS)
            ScrollCue.send(world,spell.style(),ScrollCue.PULSE,owner,null,shot.gate(),shot.position());
    }
    private static void radial(ServerLevel world,AoAScrollMissile shot,StaffSpell spell,LivingEntity owner,Vec3 at,
                               LivingEntity skip,double radius,float f,boolean pulse){
        int left=ScrollRules.MAX_TARGETS;
        for(var victim:nearby(world,owner,at,radius)){
            if(victim==skip||!visible(world,owner,at,victim))continue;
            double d=Math.sqrt(victim.getBoundingBox().distanceToSqr(at));
            float coeff=ScrollRules.areaFactor(d,radius);
            if(deal(spell,owner,shot,victim,shot.getDamage()*f*coeff,pulse,shot.rank()) && --left==0)break;
        }
    }

    static void field(ServerLevel world,StaffSpell spell,LivingEntity caster,Vec3 at,float power,int rank){
        var s=spell.style();
        int growth=4*Math.clamp(rank-1,0,15);
        List<ScrollCue.Mark> marks=new ArrayList<>();
        switch(s){
            case STRIKER,LIGHTNING -> thunder(world,spell,caster,at,power,rank,marks);
            case AMBER -> status(caster,MobEffects.ABSORPTION,600+growth,1,caster);
            case WIZARDS -> {
                status(caster,MobEffects.MOVEMENT_SPEED,200+growth,0,caster);
                status(caster,MobEffects.DAMAGE_BOOST,200+growth,0,caster);
                status(caster,MobEffects.DAMAGE_RESISTANCE,200+growth,0,caster);
                status(caster,MobEffects.JUMP,200+growth,0,caster);
            }
            case SURGE -> status(caster,MobEffects.MOVEMENT_SPEED,160+growth,2,caster);
            case REJUVENATION -> {
                status(caster,MobEffects.REGENERATION,500+growth,0,caster);
                var friends=world.getEntitiesOfClass(LivingEntity.class,caster.getBoundingBox().inflate(10),
                        e->e!=caster&&e.isAlive()&&!e.isSpectator()&&caster.distanceToSqr(e)<=100
                            &&Utils.shouldHealEntity((Entity)caster,(Entity)e)&&caster.hasLineOfSight(e));
                for(var ally:friends){
                    if(!ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION,500+growth,0),caster))continue;
                    marks.add(new ScrollCue.Mark(ally.getId(),ally.position()));
                    if(marks.size()>=ScrollCue.MAX_MARKS)break;
                }
            }
            case CANDY,JOKER,CONCUSSION,ATLANTIC,SHOW,LIGHTSHINE -> {
                double radius=s==SHOW?18:s==LIGHTSHINE?8:6.5;
                for(var target:nearby(world,caster,at,radius)){
                    if(s==SHOW){
                        if(!target.addEffect(new MobEffectInstance(MobEffects.GLOWING,200+growth,0),caster))continue;
                    } else {
                        if(!caster.hasLineOfSight(target)||!deal(spell,caster,null,target,
                                power*ScrollRules.fraction(s),false,rank))continue;
                    }
                    marks.add(new ScrollCue.Mark(target.getId(),target.position()));
                    if(marks.size()>=ScrollCue.MAX_MARKS)break;
                }
            }
            default -> {return;}
        }
        ScrollCue.send(world,s,ScrollCue.CAST,caster,null,-1,at,marks);
    }
    private static void thunder(ServerLevel level,StaffSpell spell,LivingEntity caster,Vec3 at,float power,int rank,
                                List<ScrollCue.Mark> marks){
        boolean annular=spell.style()==LIGHTNING;
        int count=annular?ScrollRules.ARC_COUNT:1;
        for(int i=0;i<count;i++){
            double a=i*Math.PI*2./count;
            Vec3 q=annular?at.add(Math.cos(a)*ScrollRules.ARC_RADIUS,0,Math.sin(a)*ScrollRules.ARC_RADIUS):at;
            if(level.hasChunkAt(net.minecraft.core.BlockPos.containing(q)))
                marks.add(new ScrollCue.Mark(0,q));
        }
        // The whole ring is one Iron hit. No 20 overlapping vanilla bolts, ignited terrain or duplicate drops.
        double radius=annular?6.5:ScrollRules.radius(STRIKER);
        int left=ScrollRules.MAX_TARGETS;
        for(var target:nearby(level,caster,at,radius)){
            Vec3 delta=target.position().subtract(at);
            if(annular&&!ScrollRules.inAnnulus(delta.horizontalDistance(),delta.y))continue;
            if(!visible(level,caster,at.add(0,.5,0),target))continue;
            if(deal(spell,caster,null,target,power*ScrollRules.fraction(spell.style()),false,rank)&& --left==0)break;
        }
    }
}
