package dev.eotp.core.integration.fieryiron;

import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignis_Entity;
import com.github.L_Ender.cataclysm.entity.AnimationMonster.AI.AttackAnimationGoal1;
import com.github.L_Ender.cataclysm.init.ModSounds;
import com.github.L_Ender.lionfishapi.server.animation.Animation;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FieryIronIgnis extends Ignis_Entity {
    static final Animation FRACTURE = Animation.create(ArenaBarrage.DURATION);
    private static final EntityDataAccessor<CompoundTag> BARRAGE = SynchedEntityData.defineId(
            FieryIronIgnis.class, EntityDataSerializers.COMPOUND_TAG);

    private static final EntityDataAccessor<CompoundTag> ODACHI = SynchedEntityData.defineId(
            FieryIronIgnis.class, EntityDataSerializers.COMPOUND_TAG);
    private final OdachiSkills skills=new OdachiSkills();
    CompoundTag odachiCast(){return getEntityData().get(ODACHI);}
    void updateOdachi(CompoundTag tag){getEntityData().set(ODACHI,tag);}
    OdachiMotion.Move odachiMove(){
        int index=odachiCast().getInt("Move")-1;
        return index<0||index>=OdachiMotion.MOVES.size()?null:OdachiMotion.MOVES.get(index);
    }
    float odachiAge(float partial){return level().getGameTime()-odachiCast().getLong("Start")+partial;}

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(BARRAGE,new CompoundTag());
        builder.define(ODACHI,new CompoundTag());
    }

    @Override
    public Animation[] getAnimations() {
        Animation[] nativeAnimations=super.getAnimations();
        Animation[] animations=Arrays.copyOf(nativeAnimations,nativeAnimations.length+1+OdachiMotion.MOVES.size());
        animations[nativeAnimations.length]=FRACTURE;
        for(int i=0;i<OdachiMotion.MOVES.size();i++) animations[nativeAnimations.length+1+i]=OdachiMotion.MOVES.get(i).action();
        return animations;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        for(var move:OdachiMotion.MOVES) goalSelector.addGoal(1,new AttackAnimationGoal1<>(this,move.action(),0,true));
        goalSelector.addGoal(1,new AttackAnimationGoal1<>(this,FRACTURE,0,true));
    }

    @Override
    public void setAnimation(Animation next) {
        var move=OdachiMotion.find(next);
        Animation action=next==ULTIMATE_ATTACK ? FRACTURE : move!=null ? move.action() : next;
        if(!level().isClientSide && action!=getAnimation()) {
            if(move!=null){
                var cast=new CompoundTag();
                cast.putInt("Move",1+OdachiMotion.MOVES.indexOf(move));cast.putLong("Start",level().getGameTime());
                cast.putFloat("Yaw",yBodyRot);cast.putInt("Target",getTarget()==null?-1:getTarget().getId());
                updateOdachi(cast);skills.struck.clear();getNavigation().stop();
            } else if(!odachiCast().isEmpty()) updateOdachi(new CompoundTag());
            if(action==FRACTURE) {
                var cast=new CompoundTag();
                cast.putLong("Start",level().getGameTime());
                cast.putDouble("X",getX());
                cast.putDouble("Y",getY());
                cast.putDouble("Z",getZ());
                getEntityData().set(BARRAGE,cast);
                getNavigation().stop();
            } else if(getAnimation()==FRACTURE) {
                getEntityData().set(BARRAGE,new CompoundTag());
            }
        }
        super.setAnimation(action);
    }

    float barrageAge(float partial) {
        var cast=getEntityData().get(BARRAGE);
        if(cast.isEmpty() || !isAlive()) return -1;
        return (level().getGameTime()-cast.getLong("Start"))+partial;
    }

    Vec3 barrageOrigin() {
        var cast=getEntityData().get(BARRAGE);
        return new Vec3(cast.getDouble("X"),cast.getDouble("Y"),cast.getDouble("Z"));
    }

    @Override
    public boolean hurt(DamageSource source,float amount) {
        if(getAnimation()==FRACTURE && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) amount*=.5f;
        return super.hurt(source,amount);
    }

    @Override
    public void tick() {
        super.tick();
        var move=odachiMove();
        if(move!=null && isAlive()){
            yBodyRot=odachiCast().getFloat("Yaw");
            if(level().isClientSide) skills.particles(this,move,(int)odachiAge(0));
            else if(getAnimation()==move.action())skills.tick(this,move,(int)odachiAge(0));
        }
        if(level().isClientSide || getAnimation()!=FRACTURE || !isAlive()) return;
        int tick=(int)barrageAge(0);
        if(tick<0 || tick>ArenaBarrage.DURATION) return;
        if(tick==2) playSound(ModSounds.IGNIS_EARTHQUAKE.get(),.75f,.85f);
        if(tick==22) playSound(ModSounds.STRONGSWING.get(),1.3f,.9f);
        if(tick==26 || tick==154) playSound(ModSounds.IGNIS_IMPACT.get(),1.7f,.83f);
        if(tick==156) playSound(ModSounds.IGNIS_EARTHQUAKE.get(),1.25f,.78f);
        if(Arrays.binarySearch(ArenaBarrage.ACCENTS,tick)>=0)
            playSound(ModSounds.STRONGSWING.get(),1.25f,.85f+getRandom().nextFloat()*.35f);
        var cuts=ArenaBarrage.BY_TICK.get(tick);
        if(cuts.isEmpty()) return;
        Vec3 origin=barrageOrigin();
        AABB bounds=new AABB(origin.add(-32,-2,-32),origin.add(32,13,32));
        for(LivingEntity target:level().getEntitiesOfClass(LivingEntity.class,bounds,
                e->e.isAlive() && !(e instanceof Ignis_Entity) && !e.isSpectator() && !isAlliedTo(e))) {
            AABB box=target.getBoundingBox().move(-origin.x,-origin.y,-origin.z);
            for(var cut:cuts) {
                if(!cut.hits(box,tick)) continue;
                var damage=damageSources().mobAttack(this);
                float power=(float)getAttributeValue(Attributes.ATTACK_DAMAGE)*1.5f+target.getMaxHealth()*.15f;
                boolean blocked=target.isDamageSourceBlocked(damage);
                boolean hit=target.hurt(damage,power);
                if(blocked && target instanceof net.minecraft.world.entity.player.Player player)
                    com.github.L_Ender.cataclysm.util.EntityUtil.disableShield(player,150);
                if(hit) target.setDeltaMovement(target.getDeltaMovement().add(0,.18,0));
                break;
            }
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        // Older instances may have saved an intact shield. Use Cataclysm's native sword stance.
        setIsShieldBreak(true);
    }

    FieryIronIgnis(EntityType<? extends FieryIronIgnis> type, Level level) {
        super(type, level);
        setIsShieldBreak(true);
    }

}
