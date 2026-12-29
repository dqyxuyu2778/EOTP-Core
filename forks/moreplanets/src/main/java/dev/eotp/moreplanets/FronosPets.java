package dev.eotp.moreplanets;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.*;

/** Original tameable Fronos fruit animals; native ownership, breeding and navigation. */
public final class FronosPets {
    private FronosPets() {}
    private static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,MorePlanets.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,MorePlanets.MOD_ID);
    public static final DeferredHolder<EntityType<?>,EntityType<Pet>> BEARRY=pet("bearry",.7F,1.2F);
    public static final DeferredHolder<EntityType<?>,EntityType<Pet>> BLUEBERRY=pet("giant_blueberry",.7F,1F);
    public static final DeferredHolder<EntityType<?>,EntityType<Pet>> MARSHMALLOW=pet("marshmallow",.5F,.4F);
    private static final DeferredHolder<SoundEvent,SoundEvent> STEP=sound("fronos_mob_step"),AMBIENT=sound("fronos_mob_ambient"),HURT=sound("fronos_mob_hurt"),DEATH=sound("fronos_mob_death");
    private static DeferredHolder<EntityType<?>,EntityType<Pet>> pet(String name,float width,float height) {
        return ENTITIES.register(name,()->EntityType.Builder.of(Pet::new,MobCategory.CREATURE).sized(width,height).clientTrackingRange(10).build("moreplanets:"+name));
    }
    private static DeferredHolder<SoundEvent,SoundEvent> sound(String name) { return SOUNDS.register(name,()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("moreplanets",name))); }
    public static void register(IEventBus bus) {
        ENTITIES.register(bus);SOUNDS.register(bus);bus.addListener(FronosPets::attributes);bus.addListener(FronosPets::spawns);
        egg("bearry",BEARRY,0xB32F2F,0x008F00);egg("giant_blueberry",BLUEBERRY,0x45589C,0x4F64B1);egg("marshmallow",MARSHMALLOW,0xE1D7CE,0x808080);
    }
    private static void egg(String name,DeferredHolder<EntityType<?>,EntityType<Pet>> type,int base,int spots) { MorePlanets.ITEMS.register(name+"_spawn_egg",()->new DeferredSpawnEggItem(type,base,spots,new Item.Properties())); }
    private static void attributes(EntityAttributeCreationEvent event) {
        for(var type:List.of(BEARRY,BLUEBERRY,MARSHMALLOW))event.put(type.get(),Animal.createLivingAttributes().add(Attributes.MAX_HEALTH,8).add(Attributes.MOVEMENT_SPEED,type==MARSHMALLOW?.15:.2).build());
    }
    private static void spawns(RegisterSpawnPlacementsEvent event) {
        for(var type:List.of(BEARRY,BLUEBERRY,MARSHMALLOW))event.register(type.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (entityType,level,reason,pos,random)->level.getBlockState(pos.below()).is(MorePlanets.CONTENT.get("fronos_grass_block").get()),RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
    public static final class Pet extends TamableAnimal {
        private static final EntityDataAccessor<Integer> FACE=SynchedEntityData.defineId(Pet.class,EntityDataSerializers.INT);
        private int layTime,blinkTicks,panicTicks;
        private boolean tempted;
        public Pet(EntityType<? extends TamableAnimal> type,Level level) { super(type,level);layTime=random.nextInt(6000)+(isMarshmallow()?6000:2000); }
        public boolean isMarshmallow(){return getType()==MARSHMALLOW.get();}
        public String kind(){return BuiltInRegistries.ENTITY_TYPE.getKey(getType()).getPath();}
        public String faceSuffix(){return switch(entityData.get(FACE)){case 1->"_close_eye";case 2->"_hungry";case 3->"_panic";default->"";};}
        @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(FACE,0);}
        private static Item pear(){return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets","blue_pear"));}
        @Override protected void registerGoals(){
            goalSelector.addGoal(1,new FloatGoal(this));
            goalSelector.addGoal(1,new PanicGoal(this,isMarshmallow()?2.5:1.75){
                @Override public void start(){super.start();panicTicks=30;}
                @Override public boolean canContinueToUse(){return panicTicks>0&&super.canContinueToUse();}
                @Override public void stop(){super.stop();panicTicks=0;}
            });
            goalSelector.addGoal(2,new SitWhenOrderedToGoal(this));
            goalSelector.addGoal(3,new LeapAtTargetGoal(this,.4F));
            goalSelector.addGoal(4,new FollowOwnerGoal(this,1D,getType()==BEARRY.get()?8F:10F,2F));
            goalSelector.addGoal(5,new TemptGoal(this,1.4D,stack->stack.is(pear()),false){
                @Override public void start(){super.start();tempted=true;}
                @Override public void stop(){super.stop();tempted=false;}
            });
            goalSelector.addGoal(getType()==BEARRY.get()?9:6,new Goal(){
                {setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.JUMP));}
                @Override public boolean canUse(){return random.nextInt(isBaby()?5:25)==0;}
                @Override public void start(){blinkTicks=20;getNavigation().stop();}
                @Override public boolean canContinueToUse(){return blinkTicks>0;}
                @Override public void stop(){blinkTicks=0;}
            });
            goalSelector.addGoal(7,new BreedGoal(this,1D));
            goalSelector.addGoal(8,new WaterAvoidingRandomStrollGoal(this,1D));
            goalSelector.addGoal(9,new LookAtPlayerGoal(this,Player.class,8F));
            goalSelector.addGoal(9,new RandomLookAroundGoal(this));
        }
        @Override public void tick(){
            super.tick();
            if(!level().isClientSide){
                if(blinkTicks>0)blinkTicks--;if(panicTicks>0)panicTicks--;
                entityData.set(FACE,panicTicks>0?3:blinkTicks>0?1:tempted?2:0);
                if(isMarshmallow()&&isBaby()&&getVehicle() instanceof Pet)setAge(-24000);
                if(!isMarshmallow()&&!isBaby()&&--layTime<=0){
                    playSound(SoundEvents.CHICKEN_EGG,1F,(random.nextFloat()-random.nextFloat())*.2F+1F);
                    String item=getType()==BEARRY.get()?"strawberry":"giant_blueberry";
                    spawnAtLocation(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets",item))),1F);
                    layTime=random.nextInt(6000)+2000;
                }
            }
        }
        @Override public void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putInt("ItemLayTime",layTime);}
        @Override public void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);if(tag.contains("ItemLayTime"))layTime=tag.getInt("ItemLayTime");applyTamingSideEffects();}
        @Override protected void applyTamingSideEffects(){getAttribute(Attributes.MAX_HEALTH).setBaseValue(isTame()?20D:8D);}
        @Override public boolean isFood(ItemStack stack){return stack.is(pear());}
        @Override public boolean canMate(Animal other){return other!=this&&other instanceof Pet p&&p.getType()==getType()&&isTame()&&p.isTame()&&!isInSittingPose()&&!p.isInSittingPose()&&isInLove()&&p.isInLove();}
        @Override public Pet getBreedOffspring(ServerLevel level,AgeableMob other){
            Pet child=(Pet)getType().create(level);
            if(child!=null&&getOwnerUUID()!=null){child.setOwnerUUID(getOwnerUUID());child.setTame(true,true);}return child;
        }
        @Override public boolean wantsToAttack(LivingEntity target,LivingEntity owner){return false;}
        private void toggleSit(){setOrderedToSit(!isOrderedToSit());setJumping(false);getNavigation().stop();if(isMarshmallow())playSound(SoundEvents.WOOL_PLACE,.5F,1F);}
        @Override public InteractionResult mobInteract(Player player,InteractionHand hand){
            ItemStack stack=player.getItemInHand(hand);
            if(stack.is(Items.WHEAT)){
                if(!level().isClientSide){
                    stack.consume(1,player);
                    if(isTame()){heal(5F);toggleSit();}
                    else if(random.nextInt(3)==0&&!net.neoforged.neoforge.event.EventHooks.onAnimalTame(this,player)){
                        tame(player);applyTamingSideEffects();setHealth(20F);getNavigation().stop();level().broadcastEntityEvent(this,(byte)7);
                    }else level().broadcastEntityEvent(this,(byte)6);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            // Native breeding interaction must receive the original blue pear without a conflicting sit toggle.
            if(isFood(stack))return super.mobInteract(player,hand);
            var result=super.mobInteract(player,hand);
            if(!result.consumesAction()&&isTame()&&isOwnedBy(player)){
                if(!level().isClientSide)toggleSit();return InteractionResult.sidedSuccess(level().isClientSide);
            }
            return result;
        }
        @Override public boolean hurt(DamageSource source,float amount){
            if(isInvulnerableTo(source))return false;
            setOrderedToSit(false);
            Entity attacker=source.getEntity();
            if(attacker!=null&&!(attacker instanceof Player)&&!(attacker instanceof AbstractArrow))amount=(amount+1F)/2F;
            return super.hurt(source,amount);
        }
        @Override public boolean checkSpawnRules(LevelAccessor level,MobSpawnType reason){return level.getBlockState(blockPosition().below()).is(MorePlanets.CONTENT.get("fronos_grass_block").get());}
        @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,MobSpawnType reason,SpawnGroupData group){
            if(random.nextInt(10)==0){
                Pet baby=MARSHMALLOW.get().create(level.getLevel());
                if(baby!=null){baby.moveTo(getX(),getY(),getZ(),getYRot(),0);
                    if(!isMarshmallow())baby.finalizeSpawn(level,difficulty,reason,null);
                    baby.setAge(-24000);level.addFreshEntity(baby);baby.startRiding(this,true);
                }
            }
            return super.finalizeSpawn(level,difficulty,reason,group);
        }
        @Override protected EntityDimensions getDefaultDimensions(Pose pose){
            var dimensions=super.getDefaultDimensions(pose);
            float offset=isMarshmallow()?(isBaby()?.05F:.125F):getType()==BEARRY.get()?(isBaby()?.25F:.5F):(isBaby()?.15F:.3F);
            return dimensions.withEyeHeight(dimensions.height()-offset);
        }
        @Override protected Vec3 getPassengerAttachmentPoint(Entity passenger,EntityDimensions dimensions,float scale){
            double height=dimensions.height();
            double y=isMarshmallow()?(isBaby()?height-(isInSittingPose()?.195D:.155D):isInSittingPose()?.15D:height*.575D)
                    :getType()==BLUEBERRY.get()?(isBaby()?height*(isInSittingPose()?.415D:.7D):height*(isInSittingPose()?.605D:.85D))
                    :isBaby()?height*(isInSittingPose()?.6D:.8D):height*(isInSittingPose()?.715D:.925D);
            return new Vec3(0,y,0);
        }
        @Override protected int getBaseExperienceReward(){return 1+random.nextInt(4);}
        @Override protected SoundEvent getAmbientSound(){return AMBIENT.get();}
        @Override protected SoundEvent getHurtSound(DamageSource source){return HURT.get();}
        @Override protected SoundEvent getDeathSound(){return DEATH.get();}
        @Override protected void playStepSound(BlockPos pos,BlockState state){playSound(STEP.get(),.15F,1F);}
    }
}
