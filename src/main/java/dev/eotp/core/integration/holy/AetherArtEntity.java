package dev.eotp.core.integration.holy;

import static dev.eotp.core.integration.holy.AetherArtSpell.Art;
import dev.eotp.core.integration.voidschool.FuriosoContent;
import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.entity.NoKnockbackProjectile;
import io.redspace.ironsspellbooks.api.util.RaycastBuilder;
import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.phys.*;
import java.util.*;

public final class AetherArtEntity extends Entity implements NoKnockbackProjectile {
    private static final EntityDataAccessor<Integer> KIND=integer(), RANK=integer(), RELEASE=integer();
    private static final List<EntityDataAccessor<Integer>> LOCKS=List.of(integer(),integer(),integer());
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(AetherArtEntity.class,EntityDataSerializers.LONG);
    private static EntityDataAccessor<Integer> integer(){return SynchedEntityData.defineId(AetherArtEntity.class,EntityDataSerializers.INT);}
    private LivingEntity owner;
    LivingEntity pursuitTarget;
    private float power;
    private int nextStrike,lastPaid=-100;
    private final int[] nextBurn=new int[3];

    public AetherArtEntity(EntityType<? extends AetherArtEntity> type,Level level){super(type,level);noPhysics=true;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        b.define(KIND,0).define(RANK,1).define(RELEASE,-1).define(START,0L);
        LOCKS.forEach(key->b.define(key,-1));
    }
    static AetherArtEntity spawn(ServerLevel level,LivingEntity owner,Art art,int rank,float power){
        var hit=RaycastBuilder.begin(level,owner).range(24).checkForBlocks(true).bbInflation(.45f)
                .filter(e->e instanceof LivingEntity v && eligible(owner,v)).build();
        Vec3 pos=hit instanceof EntityHitResult entity?entity.getEntity().position():hit.getLocation();
        if(hit.getType()==HitResult.Type.MISS) pos=owner.getEyePosition().add(owner.getLookAngle().scale(12));
        Vec3 above=pos.add(0,.15,0);
        var floor=level.clip(new ClipContext(above,above.add(0,-5,0),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,owner));
        if(floor.getType()!=HitResult.Type.MISS) pos=floor.getLocation();
        var e=new AetherArtEntity(FuriosoContent.AETHER_ART.get(),level);
        e.owner=owner;e.power=power;e.setPos(pos.add(0,.015,0));e.setYRot(owner.getYRot());
        e.entityData.set(KIND,art.ordinal());e.entityData.set(RANK,Math.max(1,rank));e.entityData.set(START,level.getGameTime());
        level.addFreshEntity(e);return e;
    }
    public Art art(){return Art.values()[entityData.get(KIND)];}
    public int rank(){return entityData.get(RANK);}
    public float age(float partial){return level().getGameTime()-entityData.get(START)+partial;}
    public int release(){return entityData.get(RELEASE);}
    public boolean released(){return release()>=0;}
    public Entity locked(int slot){return level().getEntity(entityData.get(LOCKS.get(slot)));}
    static boolean eligible(LivingEntity caster,LivingEntity target){
        return caster!=target && target.isAlive() && !target.isSpectator() && !target.isInvulnerable()
                && !caster.isAlliedTo(target) && !DamageSources.isFriendlyFireBetween(caster,target)
                && (!(caster instanceof Player p)||!(target instanceof Player q)||p.canHarmPlayer(q));
    }
    public static double sunHeight(double ticks){
        double f=Math.clamp((ticks/20-.38)/5.15,0,1);
        return 7.55-1.75*f*f*(3-2*f);
    }
    public double firstHit(){return art()==Art.NEPTUNE?24.4:33;}
    public double spacing(){return art()==Art.NEPTUNE?15.8:14;}
    boolean commandCast;
    void sustain(){lastPaid=(int)age(0);}
    void finish(){
        if(released()||isRemoved())return;
        if(lastPaid<0||owner==null||!owner.isAlive()||owner.level()!=level()){discard();return;}
        entityData.set(RELEASE,(int)age(0));
        for(var lock:LOCKS)entityData.set(lock,-1);
    }
    private boolean visible(Vec3 from,Vec3 to){
        return level().clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this)).getType()==HitResult.Type.MISS;
    }
    private void damage(LivingEntity target,float amount){
        var spell=switch(art()){
            case NEPTUNE->VoidContent.NEPTUNE.get();case VALKYRIE->VoidContent.VALKYRIE.get();case PHOENIX->VoidContent.PHOENIX.get();
        };
        DamageSources.applyDamage(target,amount,spell.getDamageSource(this,owner).setIFrames(0));
    }
    private void area(double range,float amount){
        Vec3 center=position().add(0,.65,0);
        for(var target:level().getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(range),v->eligible(owner,v))){
            if(target.getBoundingBox().distanceToSqr(center)<=range*range && visible(center,target.getBoundingBox().getCenter()))damage(target,amount);
        }
    }
    private void sound(SoundEvent sound,float pitch){
        level().playSound(null,getX(),getY(),getZ(),sound,SoundSource.PLAYERS,.8f,pitch);
    }
    private void channel(ServerLevel level,int t){
        if(t>20 && t-lastPaid>20){discard();return;}
        if(lastPaid<0)return;
        int count=t>=34?3:t>=28?2:t>=20?1:0;
        if(count==0)return;
        Vec3 sun=position().add(0,sunHeight(t),0);
        var seen=new HashSet<Integer>();
        for(int i=0;i<count;i++){
            var entity=locked(i);
            if(entity instanceof LivingEntity v && canLock(v,sun) && seen.add(v.getId()))continue;
            entityData.set(LOCKS.get(i),-1);
        }
        for(int i=0;i<count;i++){
            if(locked(i)==null){
                var replacement=level.getEntitiesOfClass(LivingEntity.class,new AABB(sun,sun).inflate(8),
                        v->!seen.contains(v.getId())&&canLock(v,sun)).stream().min(Comparator.comparingDouble(v->v.distanceToSqr(sun))).orElse(null);
                if(replacement==null)continue;
                seen.add(replacement.getId());entityData.set(LOCKS.get(i),replacement.getId());
            }
            if(t>=nextBurn[i] && locked(i) instanceof LivingEntity victim){damage(victim,power);nextBurn[i]=t+15;}
        }
    }
    private boolean canLock(LivingEntity v,Vec3 sun){Vec3 goal=v.getBoundingBox().getCenter();return eligible(owner,v)&&sun.distanceToSqr(goal)<=64&&visible(sun,goal);}
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel server))return;
        if(owner==null||!owner.isAlive()||owner.isRemoved()||owner.level()!=server||owner.isSpectator()){discard();return;}
        int t=(int)age(0);
        if(pursuitTarget!=null && t<=firstHit() && pursuitTarget.level()==server && eligible(owner,pursuitTarget))
            setPos(pursuitTarget.position().add(0,.015,0));
        if(art()==Art.PHOENIX){
            if(!released()){if(commandCast){sustain();if(t>=112)finish();}if(!released()){channel(server,t);return;}}
            int dt=t-release();
            if(dt>=4&&nextStrike==0){area(3.6,power);nextStrike++;sound(SoundEvents.BEACON_ACTIVATE,1.3f);}
            if(dt>=40&&nextStrike==1){area(3.6,power*2);nextStrike++;sound(SoundEvents.GENERIC_EXPLODE.value(),1.35f);}
            if(dt>=61)discard();
        }else{
            while(nextStrike<rank() && t>=Math.round(firstHit()+spacing()*nextStrike)){
                area(art()==Art.NEPTUNE?2.7:1.5,power);
                sound(art()==Art.NEPTUNE?SoundEvents.PLAYER_SPLASH_HIGH_SPEED:SoundEvents.AMETHYST_BLOCK_RESONATE,1.15f);
                nextStrike++;
            }
            if(t>firstHit()+spacing()*(rank()-1)+18)discard();
        }
    }
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(12);}
    @Override public boolean shouldRenderAtSqrDistance(double distance){return distance<96*96;}
    @Override public boolean shouldBeSaved(){return false;}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
}

