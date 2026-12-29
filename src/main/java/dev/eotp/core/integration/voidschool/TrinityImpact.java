package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.damage.DamageSources;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import org.joml.Vector3f;

public final class TrinityImpact extends Entity {
    public static final int MATERIAL=0,HIT=1,MISS=2;
    private static final EntityDataAccessor<Integer> KIND=integer(), THEME=integer(), TARGET=integer(), ROLL=integer();
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(TrinityImpact.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<ItemStack> WEAPON=SynchedEntityData.defineId(TrinityImpact.class,EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Vector3f> NORMAL=SynchedEntityData.defineId(TrinityImpact.class,EntityDataSerializers.VECTOR3);
    private static EntityDataAccessor<Integer> integer(){return SynchedEntityData.defineId(TrinityImpact.class,EntityDataSerializers.INT);}
    private LivingEntity owner,victim;
    private float damage;
    public TrinityImpact(EntityType<? extends TrinityImpact> type,Level level){super(type,level);noPhysics=true;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder data){
        data.define(KIND,0).define(THEME,0).define(TARGET,-1).define(ROLL,0).define(START,0L)
            .define(WEAPON,ItemStack.EMPTY).define(NORMAL,new Vector3f(0,1,0));
    }
    public static boolean canHit(LivingEntity owner,LivingEntity target){
        return owner!=target && target.isAlive() && !target.isSpectator() && !target.isInvulnerable()
            && !owner.isAlliedTo(target) && !DamageSources.isFriendlyFireBetween(owner,target)
            && (!(owner instanceof Player p) || !(target instanceof Player q) || p.canHarmPlayer(q));
    }
    public static void spawn(ServerLevel server,int kind,int theme,Vec3 pos,LivingEntity victim,LivingEntity owner,ItemStack weapon,float damage,Vec3 normal){
        spawn(server,kind,theme,pos,victim,owner,weapon,damage,normal,null);
    }
    private FrontalSalvo salvo;
    static void spawn(ServerLevel server,int kind,int theme,Vec3 pos,LivingEntity victim,LivingEntity owner,
                      ItemStack weapon,float damage,Vec3 normal,FrontalSalvo salvo){
        var fx=new TrinityImpact(VoidArsenalContent.IMPACT.get(),server);
        fx.salvo=salvo;
        fx.setPos(pos);fx.owner=owner;fx.victim=victim;fx.damage=damage;
        fx.entityData.set(KIND,kind);fx.entityData.set(THEME,theme);fx.entityData.set(START,server.getGameTime());
        fx.entityData.set(TARGET,victim==null?-1:victim.getId());fx.entityData.set(WEAPON,weapon.copy());
        fx.entityData.set(ROLL,kind==MATERIAL?server.random.nextInt(21)-10:server.random.nextInt(360));
        fx.entityData.set(NORMAL,normal.lengthSqr()<.001?new Vector3f(0,1,0):normal.normalize().toVector3f());
        server.addFreshEntity(fx);
    }
    public int kind(){return entityData.get(KIND);}
    public int theme(){return entityData.get(THEME);}
    public int roll(){return entityData.get(ROLL);}
    public Entity target(){return level().getEntity(entityData.get(TARGET));}
    public Vec3 normal(){return new Vec3(entityData.get(NORMAL));}
    public ItemStack weapon(){return entityData.get(WEAPON);}
    public float age(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel level))return;
        if(kind()==MATERIAL && victim!=null && victim.level()==level && !victim.isRemoved())setPos(victim.getBoundingBox().getCenter());
        if(kind()!=MATERIAL && tickCount==2 && owner!=null && owner.level()==level){
            var normal=normal();
            var center=position().add(normal.scale(.12));
            double r=FrontBarrage.RADIUS;
            var spell=VoidContent.ARSENAL_SPELL.get();
            for(var mob:level.getEntitiesOfClass(LivingEntity.class,new AABB(center,center).inflate(r),v->canHit(owner,v))){
                var box=mob.getBoundingBox();
                if(box.distanceToSqr(center)>r*r || box.getCenter().subtract(center).dot(normal)<-.25)continue;
                if(salvo!=null&&!salvo.inside(box.getCenter()))continue;
                if(level.clip(new net.minecraft.world.level.ClipContext(center,box.getCenter(),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,this)).getType()!=HitResult.Type.MISS)continue;
                // Claim at most one hit in this volley, even when several hemispheres intersect.
                if(salvo!=null&&!salvo.mark(mob.getId()))continue;
                DamageSources.applyDamage(mob,mob==victim?damage:damage*.5f,spell.getDamageSource(this,owner).setIFrames(0));
            }
        }else if(kind()==MATERIAL && tickCount==1 && owner!=null && victim!=null && victim.level()==level && canHit(owner,victim)){
            DamageSources.applyDamage(victim,damage,VoidContent.TRINITY_MATERIAL.get().getDamageSource(this,owner).setIFrames(0));
        }
        if(tickCount>(kind()==MATERIAL?6:8))discard();
    }
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(3);}
    @Override public boolean shouldBeSaved(){return false;}
    @Override protected void readAdditionalSaveData(CompoundTag tag){}
    @Override protected void addAdditionalSaveData(CompoundTag tag){}
}
