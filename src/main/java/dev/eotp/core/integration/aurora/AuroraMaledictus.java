package dev.eotp.core.integration.aurora;

import com.github.L_Ender.cataclysm.init.ModSounds;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

import static dev.eotp.core.integration.aurora.AuroraMotion.*;

/** Separate mob with its own cast clock. Neither the existing mob nor its attacks are patched. */
public final class AuroraMaledictus extends Monster {
    private static final EntityDataAccessor<CompoundTag> CAST =
            SynchedEntityData.defineId(AuroraMaledictus.class, EntityDataSerializers.COMPOUND_TAG);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(),
            BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);
    private int delay=20, nextMove=FANG;
    private boolean awakened, pendingAscension;
    private final Vec3[] columns=new Vec3[AuroraClips.BEAMS];
    private Set<Integer> touched = new HashSet<>();
    private final boolean[] stopped = new boolean[LANES];
    private int lastWave=-1;

    public AuroraMaledictus(EntityType<? extends AuroraMaledictus> type, Level level) {
        super(type,level);
        xpReward=350;
        setPersistenceRequired();
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(CAST,new CompoundTag());
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }

    // Both the vanilla nearest-player goal and HurtByTargetGoal consult this check.
    // Incidental damage from a mob must not steal aggro from a player.
    @Override public boolean canAttack(LivingEntity candidate) {
        return candidate instanceof Player player && !(player instanceof FakePlayer)
                && player.level()==level() && !player.isRemoved() && canHit(player)
                && super.canAttack(player);
    }
    private Player combatTarget() {
        LivingEntity candidate=getTarget();
        if(candidate instanceof Player player && canAttack(player))return player;
        // A target can also be assigned by another mod or change game mode mid-cast.
        if(candidate!=null)setTarget(null);
        return null;
    }
    @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);bar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bar.removePlayer(p);}
    @Override protected SoundEvent getAmbientSound(){return ModSounds.MALEDICTUS_IDLE.get();}
    @Override protected SoundEvent getHurtSound(DamageSource d){return ModSounds.MALEDICTUS_HURT.get();}
    @Override protected SoundEvent getDeathSound(){return ModSounds.MALEDICTUS_DEATH.get();}
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        tag.putInt("NextAurora",nextMove);
        tag.putBoolean("AuroraAwakened",awakened);
        tag.putBoolean("AuroraPending",pendingAscension);
        if(current()==ASCEND){
            tag.putInt("AuroraInterlude",Math.clamp(level().getGameTime()-cast().getLong("start"),0,DURATION[ASCEND]));
            tag.putFloat("AuroraHeading",angle());
        }
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        awakened=tag.getBoolean("AuroraAwakened");
        pendingAscension=!awakened&&tag.getBoolean("AuroraPending");
        nextMove=AuroraCycle.restore(tag.getInt("NextAurora"),awakened);
        if(!awakened && tag.contains("AuroraInterlude") && isAlive() && !level().isClientSide){
            // Resume the presentation only. Reconstruct its base from the saved feet, even when
            // it is reloaded much later, never replay the phase change or a damaging cast.
            int age=Mth.clamp(tag.getInt("AuroraInterlude"),0,DURATION[ASCEND]);
            float heading=tag.getFloat("AuroraHeading");
            CompoundTag state=new CompoundTag();
            state.putInt("move",ASCEND);
            state.putLong("start",level().getGameTime()-age);
            state.putFloat("yaw",heading);
            put(state,"base",position().subtract(world(physical(ASCEND,age*3),heading)));
            pendingAscension=false;
            entityData.set(CAST,state);
        }
        // No outstanding damage, pulls or loops survive removal/unload.
        delay=20;
    }
    @Override public void die(DamageSource source) {
        if(!level().isClientSide)end();
        super.die(source);
    }
    @Override public boolean isPushable(){return current()==0&&super.isPushable();}
    @Override public void travel(Vec3 input) {
        if(current()==0||!isAlive())super.travel(input);
        else {setDeltaMovement(Vec3.ZERO);fallDistance=0;}
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setName(getDisplayName());
        bar.setProgress(Math.clamp(getHealth()/getMaxHealth(),0.F,1.F));
        int move=current();
        if(AuroraCycle.crossesHalf(awakened,pendingAscension,move,getHealth(),getMaxHealth())){
            // Interrupt the old hit windows once. An airborne caster must land before taking off again.
            pendingAscension=true;
            if(move!=0)end();
        }
        if(pendingAscension){
            getNavigation().stop();
            if(!onGround()&&!isInWater())return;
            pendingAscension=false;
            begin(ASCEND,null,getYRot());
            return;
        }
        if(move>0){
            int age=(int)(level().getGameTime()-cast().getLong("start"));
            if(age<0||age>=DURATION[move]){
                if(move==ASCEND){
                    awakened=true;
                    nextMove=SKYFALL;
                }
                end();
                return;
            }
            face(angle());
            Vec3 wanted=origin().add(world(physical(move,age*3),angle()));
            Vec3 displacement=wanted.subtract(position());
            if(displacement.lengthSqr()>9.){
                if(move!=ASCEND){end();return;}
                // A teleport during the interlude must not rewind the health trigger.
                displacement=Vec3.ZERO;
            }
            if(displacement.lengthSqr()>.000001)move(MoverType.SELF,displacement);
            if(wanted.distanceToSqr(position())>.0169){
                if(move==SKYFALL && age<AuroraClips.LIFT+25){end();return;}
                // A real obstacle limits the root. Keep the visual hand and swept volume with it.
                Vec3 base=position().subtract(world(physical(move,age*3),angle()));
                CompoundTag state=cast().copy();
                put(state,"base",base);
                put(state,"floor",local(origin().add(world(ground(),angle())).subtract(base),angle()));
                entityData.set(CAST,state);
            }
            attack(move,age);
            return;
        }
        Player target=combatTarget();
        if(target==null){getNavigation().stop();return;}
        double d=distanceToSqr(target);
        float yaw=aim(target.position().subtract(position()));
        face(yaw);
        if(delay>0)delay--;
        if(!hasLineOfSight(target)||d>26.*26.||(delay>0&&d>5.*5.)){
            if(tickCount%6==0)getNavigation().moveTo(target,1.);
            return;
        }
        if(delay>0||!onGround())return;
        int chosen=nextMove;
        if(chosen==FANG&&d>4.35*4.35)chosen=d>11.*11.?RAIN:SPIN;
        else if(chosen==SPIN&&d>11.*11.)chosen=RAIN;
        if(chosen==HORIZON&&level().clip(ray(getEyePosition(),getEyePosition().add(0,5.8,0))).getType()!=HitResult.Type.MISS)
            chosen=d>5*5?RAIN:FANG;
        if(chosen==SKYFALL){
            Vec3 start=physical(SKYFALL,0);
            float heading=yaw-aim(start.scale(-1));
            if(awakened && enoughRoom(heading,start)){
                begin(SKYFALL,target,heading);
                return;
            }
            // Keep fighting in small rooms. Retry after the next horizon, never clip a ceiling.
            chosen=d>5.*5.?RAIN:FANG;
        }
        begin(chosen,target,yaw);
    }
    static Vec3 physical(int move,float f) {
        if(move==ASCEND || move==SKYFALL)return AuroraClips.of(move).position(f);
        Vec3 p=at(move).offset(f);
        return new Vec3(p.x,Math.max(0.,p.y),p.z);
    }
    // The swept volumes may still hit bystanders. They never choose an aim point.
    private boolean canHit(LivingEntity p) {
        return p!=null&&p!=this&&p.isAlive()&&!p.isSpectator()&&!isAlliedTo(p)
                &&!(p instanceof AuroraMaledictus)&&(!(p instanceof Player u)||!u.isCreative());
    }
    static float aim(Vec3 d) {return (float)(Mth.atan2(-d.x,d.z)*Mth.RAD_TO_DEG);}
    private void face(float deg){setYRot(deg); setYHeadRot(deg);setYBodyRot(deg);}
    private ClipContext ray(Vec3 a,Vec3 b){return new ClipContext(a,b,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,this);}
    private Vec3 lock(Player target,Vec3 base,float angle) {
        Vec3 pt=target.position();
        final Vec3 top=pt.add(0,.84,0);
        HitResult r=level().clip(ray(top,pt.add(0,-10,0)));
        return local((r.getType()==HitResult.Type.MISS?pt:r.getLocation()).subtract(base),angle);
    }
    private void begin(int move, Player target,float angle){
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        CompoundTag state=new CompoundTag();
        state.putInt("move",move);state.putLong("start",level().getGameTime());state.putFloat("yaw",angle);
        Vec3 base=position();
        if(move==SKYFALL){
            base=base.subtract(world(physical(SKYFALL,0),angle));
            state.putInt("layout",random.nextInt(2));
            state.putFloat("fieldTurn",random.nextFloat()*360.F);
            java.util.Arrays.fill(columns,null);
        }
        put(state,"base",base);
        put(state,"floor",target!=null&&move!=SKYFALL?lock(target,base,angle):Vec3.ZERO);
        java.util.Arrays.fill(stopped,false);victims.clear();touched.clear();lastWave=-1;
        entityData.set(CAST,state);
        if(move==ASCEND)return;
        nextMove=AuroraCycle.next(move,awakened);
        if(move==SKYFALL)return;
        playSound(move==RAIN?ModSounds.MALEDICTUS_BOW_PULL.get():move==HORIZON?
                ModSounds.MALEDICTUS_BATTLE_CRY.get():ModSounds.MALEDICTUS_SHORT_ROAR.get(),1.42F,1.07F);
    }
    private void end(){
        entityData.set(CAST,new CompoundTag());
        setDeltaMovement(Vec3.ZERO);fallDistance=0;delay=18;
        touched.clear();victims.clear();
    }
    private static void put(CompoundTag d,String k,Vec3 v){
        d.putDouble(k+"X",v.x);d.putDouble(k+"Y",v.y);d.putDouble(k+"Z",v.z);
    }
    private Vec3 read(String k){CompoundTag d=cast();return new Vec3(d.getDouble(k+"X"),d.getDouble(k+"Y"),d.getDouble(k+"Z"));}
    CompoundTag cast(){return entityData.get(CAST);}
    int current(){return cast().getInt("move");}
    float angle(){return cast().getFloat("yaw");}
    Vec3 origin(){return read("base");}
    Vec3 ground(){return read("floor");}
    float frame(float partial){return 3F*((level().getGameTime()-cast().getLong("start"))+partial);}
    private Vec3 absolute(Vec3 rel){return origin().add(world(rel,angle()));}

    private void wave(int wave){
        if(lastWave!=wave){touched.clear();lastWave=wave;}
    }
    private void hit(LivingEntity p,float damage,Vec3 force) {
        if(!touched.add(p.getId()))return;
        if(p.hurt(damageSources().mobAttack(this),damage)){
            p.push(force.x,force.y,force.z);
            p.hurtMarked=true;
        }
    }
    /** Capsule against the target boxes. Ray clip both the sweep and the final push near walls. */
    private void slice(Vec3 start,Vec3 end,double r,float amount,double knockback,boolean melee){
        var clip=level().clip(ray(start,end));
        Vec3 dest=clip.getType()==HitResult.Type.MISS?end:clip.getLocation();
        for(LivingEntity p:level().getEntitiesOfClass(LivingEntity.class,new AABB(start,dest).inflate(r),this::canHit)){
            if(touched.contains(p.getId())||(melee&&!hasLineOfSight(p)))continue;
            AABB b=p.getBoundingBox().inflate(r);
            if(b.contains(start)||b.contains(dest)||b.clip(start,dest).isPresent()) {
                Vec3 outward=p.position().subtract(melee?position():start).multiply(1,0,1).normalize();
                hit(p,amount,outward.scale(knockback).add(0,.12+knockback*.27,0));
            }
        }
    }
    private void attack(int move,int t){
        if((move==RAIN&&t==45)||(move==HORIZON&&t==126)){
            Player target=combatTarget();
            if(target!=null&&hasLineOfSight(target)&&distanceToSqr(target)<32.*32.){
                CompoundTag state=cast().copy();
                put(state,"floor",lock(target,origin(),angle()));
                entityData.set(CAST,state);
            }
        }
        switch(move){
            case RAIN -> rain(t);
            case SPIN -> twins(t);
            case FANG -> sword(t);
            case HORIZON -> horizon(t);
            case SKYFALL -> skyfall(t-AuroraClips.LIFT);
            case ASCEND -> { /* Purely visual, including the flash and implosion. */ }
        }
    }

    private boolean enoughRoom(float heading,Vec3 start){
        Vec3 base=position().subtract(world(start,heading));
        AABB box=getBoundingBox().move(position().scale(-1));
        Vec3 previous=position();
        for(int i=1;i<=AuroraClips.LIFT+28;i++){
            Vec3 pos=base.add(world(physical(SKYFALL,3*i),heading));
            if(!level().hasChunkAt(net.minecraft.core.BlockPos.containing(pos))
                    || pos.y+getBbHeight()>level().getMaxBuildHeight())return false;
            AABB swept=box.move(previous).minmax(box.move(pos)).deflate(.001);
            if(level().getBlockCollisions(this,swept).iterator().hasNext())return false;
            previous=pos;
        }
        return level().clip(ray(previous.add(0,.45,0),previous.add(0,-.24,0))).getType()!=HitResult.Type.MISS;
    }
    private void anchorColumns(AuroraClips.Beam[] beams){
        int[] heights=new int[beams.length];
        float turn=angle()+cast().getFloat("fieldTurn");
        Vec3 o=origin();
        for(int i=0;i<beams.length;i++){
            AuroraClips.Beam beam=beams[i];
            Vec3 foot=o.add(world(new Vec3(beam.x(),0,beam.z()),turn));
            heights[i]=-1024; // Missing floor or unloaded chunk, no warning, column or collision.
            if(!level().hasChunkAt(net.minecraft.core.BlockPos.containing(foot)))continue;
            HitResult surface=level().clip(ray(foot.add(0,2.5,0),foot.add(0,-3.5,0)));
            if(surface.getType()==HitResult.Type.MISS)continue;
            heights[i]=Mth.floor((surface.getLocation().y-foot.y)*16+.5);
            columns[i]=foot.add(0,heights[i]/16.,0);
        }
        CompoundTag state=cast().copy();
        state.putIntArray("heights",heights);
        entityData.set(CAST,state);
    }
    private void skyfall(int tick){
        if(tick<25)return;
        AuroraClips.Beam[] beams=AuroraClips.beams(cast().getInt("layout"));
        if(tick==25){
            anchorColumns(beams);
            beginRibbon(-1);
            Vec3 impact=origin();
            slice(impact.add(0,.05,0),impact.add(0,2,0),2.35,16,.43,true);
        }
        if(tick<53||tick>170)return;
        float time=tick/20F;
        Vec3 o=origin();
        var nearby=level().getEntitiesOfClass(LivingEntity.class,
                new AABB(o.add(-34,-4,-34),o.add(34,100,34)),this::canHit);
        if(nearby.isEmpty())return;
        for(int i=0;i<beams.length;i++){
            Vec3 foot=columns[i];
            AuroraClips.Beam beam=beams[i];
            if(foot==null||!beam.live(time))continue;
            float radius=beam.radius(),height=beam.height(time);
            if(height<=0)continue;
            beginRibbon(i);
            for(LivingEntity p:nearby){
                if(touched.contains(p.getId()))continue;
                AABB bounds=p.getBoundingBox();
                if(bounds.minY>foot.y+height+.039||bounds.maxY<=foot.y+.039)continue;
                double dx=Mth.clamp(foot.x,bounds.minX,bounds.maxX)-foot.x;
                double dz=Mth.clamp(foot.z,bounds.minZ,bounds.maxZ)-foot.z;
                if(dx*dx+dz*dz>radius*radius)continue;
                if(level().clip(ray(foot.add(0,.05,0),p.getBoundingBox().getCenter())).getType()!=HitResult.Type.MISS)continue;
                hit(p,beam.large()?14.F:11.F,new Vec3(0,beam.large()?.46:.28,0));
            }
        }
    }

    private void rain(int t) {
        if(t==28)playSound(SoundEvents.ARROW_SHOOT,2.F,.82F);
        if(t==48)playSound(SoundEvents.TRIDENT_THUNDER.value(),.61F,1.54F);
        if(t<58)return;
        final Track clip=at(RAIN);
        for(int lane=0;lane<LANES;lane++){
            if(stopped[lane]) continue;
            final int launch=(int)clip.value(8,lane,0),age=t-launch;
            if(age<0||age>12)continue;
            if(age==0&&lane%11==0) playSound(SoundEvents.ARROW_SHOOT,.72F,.93F+.04F*(lane/11));
            Vec3 tail=absolute(fall(ground(),lane,age-1)),nose=absolute(fall(ground(),lane,age));
            var impact=level().clip(ray(tail,nose));
            Vec3 visible=impact.getType()==HitResult.Type.MISS?nose:impact.getLocation();
            // No entity or particle spray is spawned on the server. Sweep the exact segments of each lane.
            beginRibbon(lane/11);
            slice(tail,visible,.27,7.5F,.08D,false);
            if(impact.getType()!=HitResult.Type.MISS||age==12)stopped[lane]=true;
        }
    }
    private void twins(int t){
        final Track clip=at(SPIN);
        if(t<16||t>79)return;
        for(int f=t*3-2;f<=t*3;f++){
            int turn=Math.max(0,(int)clip.value(5,f,0));
            if(turn!=lastWave)playSound(ModSounds.MALEDICTUS_MACE_SWING.get(),1.F,1.13F+.07F*(turn%3));
            wave(turn);
            for(int arm=0;arm<2;arm++){
                Vec3 p=absolute(clip.sample(arm,f));
                slice(absolute(clip.sample(arm,f-1)),p,.74D,11.F,.23,true);
                slice(absolute(clip.sample(arm+2,f)),p,.47D,10.F,.18,true);
            }
        }
    }
    private void sword(int t){
        Track clip=at(FANG);
        if(t==13)playSound(SoundEvents.AMETHYST_BLOCK_RESONATE,1.2F,.82F);
        if(t<31||t>130)return;
        for(int f=t*3-2;f<=t*3;f++){
            for(int j=0;j<STROKES;j++){
                int from=(int)clip.value(9,j,0),beat=(int)clip.value(9,j,2);
                if(f<from||f>(j==6?291:beat+5))continue;
                int turn=(j==6?f>=280?3:f>=267?2:f>=254?1:0:0);
                int wave=4*j+turn;
                if(f==from||j==6&&(f==254||f==267||f==280)){
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP,1.54F,.81F+.17F*((turn+j)%4));
                }
                if(f==beat||j==6&&(f==272||f==285))
                    playSound(SoundEvents.TRIDENT_HIT,1.11F,1.52F);
                float a0=clip.value(FRONT+j,f-1,2)*CURVE_SAMPLES;
                float a1=clip.value(FRONT+j,f,2)*CURVE_SAMPLES;
                Edge initial=edge(clip,j,a0/CURVE_SAMPLES,f-1);
                Vec3 prev=absolute(initial.rim());
                int n=Mth.clamp((int)Math.ceil(Math.abs(a1-a0)/7.),1,20);
                // Only the travelling edge and steel collide. The backing plate and its afterimage do not.
                float damage=j==13?22.F:j>=8?14.F:11.F;
                double push=j==13?.77:.08;
                beginRibbon(wave);
                for(int k=1;k<=n;k++){
                    float dt=(float)k/n;
                    float u=Mth.lerp(dt,a0,a1)/CURVE_SAMPLES;
                    Edge cut=edge(clip,j,u,f-1+dt);
                    Vec3 mid=absolute(cut.rim());
                    slice(prev,mid,.43,damage,push,true);
                    slice(mid,mid.add(world(cut.inset(),angle()).scale(.94)),.37,damage,push,true);
                    prev=mid;
                }
                // Test the moving blade only in this stroke's grip window. Never count a
                // subsequent cut against the older afterimage's hit set.
                if(f<=clip.value(8,128+j,1)){
                    Vec3 palm0=absolute(clip.sample(0,f-1)),palm1=absolute(clip.sample(0,f));
                    Vec3 tip0=absolute(clip.sample(6,f-1)),tip1=absolute(clip.sample(6,f));
                    int pieces=Mth.clamp((int)Math.ceil(tip0.distanceTo(tip1)/.67),1,6);
                    for(int k=1;k<=pieces;k++){
                        double u=(double)k/pieces;
                        slice(palm0.lerp(palm1,u),tip0.lerp(tip1,u),.39,damage,push,true);
                    }
                }
            }
        }
    }
    // Returning cuts overlap the next one for several ticks. Each edge must keep its own hit list.
    private final java.util.Map<Integer, Set<Integer>> victims=new java.util.HashMap<>();
    private void beginRibbon(int id){
        touched=victims.computeIfAbsent(id,k->new HashSet<>());
    }
    private void horizon(int t) {
        final float f=3*t;
        Vec3 g=ground();
        Vec3 floor=absolute(g);
        if(t==130)playSound(ModSounds.PHANTOM_SPEAR.get(),1.67F,.82F);
        if(t>=131&&t<=136){
            wave(0);
            Vec3 old=absolute(lance(f-3,g).add(direction(f-3,g).scale(4.25)));
            Vec3 tip=absolute(lance(f,g).add(direction(f,g).scale(4.25)));
            slice(old,tip,.72,16,.32,true);
        }
        if(t==136) {
            wave(1);
            level().playSound(null,floor.x,floor.y,floor.z,SoundEvents.GENERIC_EXPLODE.value(),
                    getSoundSource(),3.1F,.57F);
            slice(floor.add(0,.06,0),floor.add(0,2,0),3.22,19,.57,true);
        }
        if(t==143||t==145||t==147)playSound(SoundEvents.AMETHYST_CLUSTER_BREAK,1.65F,t==143?.65F:t==145?.86F:1.28F);
        if(t<150)return;
        final Vec3 hole=absolute(center(f,g));
        double R=at(HORIZON).value(7,(int)f,0);
        double radius=2.7+2.87*R;
        double surge=14.8*Math.sqrt(Math.max(0.,(t-150)/20.+.03));
        final boolean blast=t>=263;
        if(t==150||t==264)
            level().playSound(null,hole.x,hole.y,hole.z,SoundEvents.WARDEN_SONIC_BOOM,getSoundSource(),2.43F,t==150?.62F:1.34F);
        for(LivingEntity p:level().getEntitiesOfClass(LivingEntity.class,
                new AABB(hole,hole).inflate(Math.max(11,radius),19,Math.max(11,radius)),this::canHit)){
            Vec3 body=p.getBoundingBox().getCenter(), to=hole.subtract(body);
            if(level().clip(ray(hole,body)).getType()!=HitResult.Type.MISS)continue;
            double d=to.length(), horizontal=to.horizontalDistance();
            if(!blast&&d<radius&&d>.28){
                p.push(to.normalize().scale((.023+.155*Math.pow(1-d/radius,2))*Mth.clamp(R/.86,.0,1.)));
                p.hurtMarked=true;
            }
            if(t<165&&Math.abs(surge-d)<2.1){
                wave(2);
                hit(p,11.F,to.normalize().scale(-.34).add(0,.2,0));
            } else if(!blast&&t%11==0&&(d<=R+.48||horizontal<.51&&Math.abs(to.y)<16.)){
                wave(t);
                hit(p,7.F,to.normalize().scale(.163));
            }else if(t==264&&d<6.){
                wave(300);
                hit(p,20.F,to.normalize().scale(-1.19).add(0,.42,0));
            }
        }
    }
}
