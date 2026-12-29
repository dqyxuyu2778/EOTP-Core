package dev.eotp.core.integration.behemoth;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.holy.HymnVolleys;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;
import org.joml.Vector3f;

public final class HymnBehemoth extends Monster {
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,EOTPCore.MOD_ID);
    static final DeferredHolder<EntityType<?>,EntityType<HymnBehemoth>> TYPE=TYPES.register("hymn_behemoth",
        ()->EntityType.Builder.of(HymnBehemoth::new,MobCategory.MONSTER).sized(4.2f,6.1f).clientTrackingRange(12).updateInterval(1).build("eotp_core:hymn_behemoth"));
    static final DeferredHolder<EntityType<?>,EntityType<EclipseField>> FIELD=TYPES.register("three_phase_eclipse",
        ()->EntityType.Builder.<EclipseField>of(EclipseField::new,MobCategory.MISC).sized(1,1).clientTrackingRange(12).updateInterval(1).build("eotp_core:three_phase_eclipse"));
    static final DeferredItem<DeferredSpawnEggItem> EGG=EOTPCore.ITEMS.register("hymn_behemoth_spawn_egg",
        ()->new DeferredSpawnEggItem(TYPE,0xE9E8DF,0xA1DCD7,new Item.Properties()));
    public static void register(IEventBus bus){
        HymnDungeonStone.bootstrap();
        SmallDungeon.register(bus);
        TYPES.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
                event.accept(HymnDungeonStone.BRICK_ITEM.get());
                event.accept(HymnDungeonStone.SLAB_ITEM.get());
            } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(HymnDungeonStone.STONE.get());
            }
        });
        bus.addListener((EntityAttributeCreationEvent e)->e.put(TYPE.get(),Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH,480).add(Attributes.ARMOR,12).add(Attributes.ATTACK_DAMAGE,12)
            .add(Attributes.FOLLOW_RANGE,40).add(Attributes.MOVEMENT_SPEED,.27).add(Attributes.KNOCKBACK_RESISTANCE,1).build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey()==CreativeModeTabs.SPAWN_EGGS)e.accept(EGG.get());});
    }
    public enum Move {
        IDLE(0),SLAM(68),ROTARY(133),SWORD(150),SPIN(69),FUSION(130),CHARGE(41),LASERS(88),ECLIPSE(38);
        final int duration;
        Move(int ticks){duration=ticks;}
    }
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(HymnBehemoth.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(HymnBehemoth.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> FACING=SynchedEntityData.defineId(HymnBehemoth.class,EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> AIM=SynchedEntityData.defineId(HymnBehemoth.class,EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Integer> IMPACT=SynchedEntityData.defineId(HymnBehemoth.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> CONTACT_POINT=SynchedEntityData.defineId(HymnBehemoth.class,EntityDataSerializers.VECTOR3);
    static final int DEATH_TICKS=100;
    private static final EntityDataAccessor<Long> DEATH_START=SynchedEntityData.defineId(HymnBehemoth.class,EntityDataSerializers.LONG);
    float deathAge(float partial){
        long start=entityData.get(DEATH_START);
        return Math.clamp((start<0?deathTime:level().getGameTime()-start)+partial,0,DEATH_TICKS);
    }
    @Override protected void tickDeath(){
        if(!level().isClientSide() && entityData.get(DEATH_START)<0)entityData.set(DEATH_START,level().getGameTime()-deathTime);
        if(deathTime<DEATH_TICKS-1)deathTime++;
        else super.tickDeath();
        if(deathTime==62 && !level().isClientSide())playSound(SoundEvents.GENERIC_EXPLODE.value(),1.6f,.82f);
    }
    Vec3 impactPoint(){return new Vec3(entityData.get(CONTACT_POINT));}
    private final ArrayDeque<Move> deck=new ArrayDeque<>();
    private int pause=14;
    private Vec3 eclipseAnchor;
    private long eclipseStart;
    private float eclipseYaw;
    private EclipseField eclipseField;

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (eclipseAnchor == null) return;
        CompoundTag phase = new CompoundTag();
        phase.putLong("Start", eclipseStart);
        phase.putDouble("X", eclipseAnchor.x);
        phase.putDouble("Y", eclipseAnchor.y);
        phase.putDouble("Z", eclipseAnchor.z);
        phase.putFloat("Yaw", eclipseYaw);
        tag.put("ThreePhaseEclipse", phase);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        eclipseAnchor = null;
        if (tag.contains("ThreePhaseEclipse", net.minecraft.nbt.Tag.TAG_COMPOUND)) {
            var phase = tag.getCompound("ThreePhaseEclipse");
            eclipseStart = phase.getLong("Start");
            eclipseAnchor = new Vec3(phase.getDouble("X"), phase.getDouble("Y"), phase.getDouble("Z"));
            eclipseYaw = phase.getFloat("Yaw");
        }
    }

    private void startMove(Move move, LivingEntity target, long now) {
        getNavigation().stop();
        entityData.set(FACING, target == null ? getYRot() : yawTo(target));
        entityData.set(IMPACT, -1);
        entityData.set(START, now);
        entityData.set(ACTION, move.ordinal());
        entityData.set(AIM, target == null ? new Vector3f() :
                target.getBoundingBox().getCenter().subtract(position()).toVector3f());
    }

    private void updateEclipse(ServerLevel world, LivingEntity target) {
        if (eclipseAnchor == null) {
            if (!isAlive() || getHealth() > getMaxHealth() * .5f) return;
            eclipseAnchor = position();
            eclipseStart = world.getGameTime();
            startMove(Move.ECLIPSE, target, eclipseStart);
            eclipseYaw = facing();
        }
        // The boss owns the persistent phase. Its transient field is recreated on chunk reload.
        if ((eclipseField == null || eclipseField.isRemoved()) && world.hasChunkAt(BlockPos.containing(eclipseAnchor))) {
            EclipseField field = new EclipseField(FIELD.get(), world);
            field.begin(this, eclipseAnchor, eclipseYaw, eclipseStart);
            if (world.addFreshEntity(field)) eclipseField = field;
        }
    }

    boolean ownsEclipse(EclipseField field) { return eclipseField == field && eclipseAnchor != null; }
    public HymnBehemoth(EntityType<? extends HymnBehemoth> type,Level level){super(type,level);xpReward=100;}
    @Override protected void defineSynchedData(SynchedEntityData.Builder b){
        super.defineSynchedData(b);b.define(DEATH_START,-1L);b.define(ACTION,0).define(START,0L).define(FACING,0f).define(AIM,new Vector3f(0,0,1)).define(IMPACT,-1).define(CONTACT_POINT,new Vector3f());
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    public Move move(){return Move.values()[entityData.get(ACTION)];}
    public float moveTime(float partial){return Math.max(0,level().getGameTime()-entityData.get(START)+partial);}
    public float facing(){return entityData.get(FACING);}
    Vec3 aim(){return new Vec3(entityData.get(AIM)).add(position());}
    int impactTick(){return entityData.get(IMPACT);}
    Vec3 local(Vec3 v){return position().add(v.yRot((float)Math.toRadians(180-facing())));}
    Vec3 palm(float age){return local(HymnBeams.palm(move().ordinal(),age));}
    @Override public AABB getBoundingBoxForCulling(){return getBoundingBox().inflate(37);}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        if(!(level() instanceof ServerLevel world))return;
        var target=getTarget();
        updateEclipse(world, target);
        if(move()==Move.IDLE){
            if(target==null||!target.isAlive())return;
            if(distanceToSqr(target)>20*20){getNavigation().moveTo(target,1);return;}
            if(--pause>0)return;
            if(deck.isEmpty()){
                var moves=new ArrayList<>(java.util.List.of(Move.values()));moves.remove(Move.IDLE);
                moves.remove(Move.ECLIPSE);
                Collections.shuffle(moves,new java.util.Random(random.nextLong()));deck.addAll(moves);
            }
            startMove(deck.removeFirst(), target, world.getGameTime());
        }
        int t=(int)moveTime(0);Move attack=move();
        if(t>=attack.duration){entityData.set(ACTION,0);pause=12;return;}
        if(target!=null && target.isAlive() && (attack==Move.LASERS||attack==Move.ROTARY)){
            entityData.set(FACING,Mth.approachDegrees(facing(),yawTo(target),9));
            entityData.set(AIM,target.getBoundingBox().getCenter().subtract(position()).toVector3f());
        }
        setYRot(facing());setYBodyRot(facing());setYHeadRot(facing());
        switch(attack){
            case SLAM -> {
                for(int wave=0;wave<7;wave++)if(t==Math.round(20*(1.265+wave*.23))){
                    for(int lane=0;lane<3;lane++){
                        double a=Math.toRadians(new int[]{-48,0,44}[lane]),d=(13+72*wave)/16.;
                        Vec3 p=local(new Vec3((lane-1)*42/16.+Math.sin(a)*d,0,-.5-Math.cos(a)*d));
                        damageArea(world,new AABB(p.add(-1.125,0,-1.125),p.add(1.125,30,1.125)),12);
                    }
                    playSound(SoundEvents.GENERIC_EXPLODE.value(),1,.76f);
                }
            }
            case ROTARY -> {
                if(t==21 || (t>21 && t<101 && (t-21)*12/20!=(t-22)*12/20))
                    HymnVolleys.soul(world,this,target,palm(t),aim(),t);
            }
            case SPIN -> {
                for(int i=0;i<16;i++)if(t==14+2*i){
                    Vec3 origin=palm(t),dir=origin.subtract(position()).multiply(1,0,1).normalize();
                    HymnVolleys.spirit(world,this,origin,dir,8);
                }
            }
            case SWORD -> sword(world,t);
            case FUSION -> {
                double[] xs={-60,-18,34},zs={-149,-218,-278};
                for(int i=0;i<3;i++){
                    int start=(int)Math.round((.4+1.28*i+1.47)*20);int age=t-start;
                    if(age>=0 && age<=28 && age%5==0){
                        Vec3 p=local(new Vec3(xs[i]/16,1./16,zs[i]/16));
                        blast(world,p,2.5f,13);
                        if(age==0)world.playSound(null,p.x,p.y,p.z,SoundEvents.GENERIC_EXPLODE.value(),getSoundSource(),1,.72f);
                    }
                }
            }
            case CHARGE -> charge(world,t);
            case LASERS -> {
                if(t>=16&&t<=73)for(int i=0;i<3;i++){
                    HymnBeams.Ray ray=HymnBeams.ray(this,t,i);
                    if(t%4==0)lineDamage(world,ray.start(),ray.end(),.16,6);
                    if(ray.hit())HymnBeams.sparks(world,ray.end(),ray.normal(),i,3);
                }
            }
            default -> {}
        }
    }
    private float yawTo(LivingEntity t){return (float)Math.toDegrees(Math.atan2(getX()-t.getX(),t.getZ()-getZ()));}
    private void sword(ServerLevel world,int t){
        Vec3 p=local(new Vec3(104./16,1.25,-89./16));
        if(t==25){blast(world,p,3,14);playSound(SoundEvents.ANVIL_LAND,.9f,.72f);}
        for(int wave=0;wave<5;wave++){
            int age=t-Math.round((1.54f+.91f*wave)*20);
            if(age<0||age>16)continue;
            for(int k=0;k<4;k++){
                Vec3 dir=new Vec3(Math.sin(k*Math.PI/2),0,Math.cos(k*Math.PI/2)).yRot((float)Math.toRadians(180-facing()));
                Vec3 center=p.add(dir.scale(18*age/16.));Vec3 tangent=dir.yRot((float)Math.PI/2).scale(3.8);
                lineDamage(world,center.subtract(tangent),center.add(tangent),1.4,11);
            }
        }
    }
    private void charge(ServerLevel world,int t){
        if(impactTick()>=0||t<8||t>23)return;
        Vec3 dir=Vec3.directionFromRotation(0,facing());Vec3 start=position();
        double speed=t<=16?1.1:.25;
        move(MoverType.SELF,dir.scale(speed));
        var victims=world.getEntitiesOfClass(LivingEntity.class,getBoundingBox().inflate(.22),this::enemy);
        if(!horizontalCollision && victims.isEmpty())return;
        entityData.set(IMPACT,t);
        Vec3 hit=position().add(dir.scale(2)).add(0,2.2,0);
        for(var v:victims){hit=v.getBoundingBox().getCenter();v.hurt(damageSources().mobAttack(this),16);v.push(dir.x*1.2,.38,dir.z*1.2);}
        entityData.set(CONTACT_POINT,hit.subtract(position()).toVector3f());
        for(int i=0;i<3;i++)HymnBeams.sparks(world,hit,dir.reverse(),i,20);
        world.playSound(null,hit.x,hit.y,hit.z,SoundEvents.IRON_GOLEM_ATTACK,getSoundSource(),1.5f,.65f);
        if(horizontalCollision)move(MoverType.SELF,start.subtract(position()).scale(.3));
    }
    boolean enemy(LivingEntity e){return e!=this&&e.isAlive()&&!e.isSpectator()&&!isAlliedTo(e)&&!(e instanceof Player p&&p.isCreative());}
    void damageArea(ServerLevel world,AABB box,float damage){
        for(var e:world.getEntitiesOfClass(LivingEntity.class,box,this::enemy))e.hurt(damageSources().mobAttack(this),damage);
    }
    void blast(ServerLevel world,Vec3 p,double radius,float damage){
        for(var e:world.getEntitiesOfClass(LivingEntity.class,new AABB(p,p).inflate(radius),this::enemy))
            if(e.getBoundingBox().distanceToSqr(p)<=radius*radius)e.hurt(damageSources().mobAttack(this),damage);
    }
    void lineDamage(ServerLevel world,Vec3 a,Vec3 b,double width,float damage){
        for(var e:world.getEntitiesOfClass(LivingEntity.class,new AABB(a,b).inflate(width),this::enemy)){
            var box=e.getBoundingBox().inflate(width);
            if(box.contains(a)||box.clip(a,b).isPresent())e.hurt(damageSources().mobAttack(this),damage);
        }
    }
}
