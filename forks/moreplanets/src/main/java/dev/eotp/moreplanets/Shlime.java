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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.IShearable;
/** Original rabbit-style hopping and sheep-style wool, implemented with native Rabbit movement and NeoForge shearing. */
public final class Shlime extends Rabbit implements IShearable {
 private static final EntityDataAccessor<Byte> WOOL=SynchedEntityData.defineId(Shlime.class,EntityDataSerializers.BYTE);
 private int eatingTicks;private boolean previousGround;private float squishAmount;public float squish,oldSquish;
 public Shlime(EntityType<? extends Rabbit> type,Level level){super(type,level);}
 @Override protected void registerGoals(){goalSelector.addGoal(1,new FloatGoal(this));goalSelector.addGoal(1,new PanicGoal(this,2.2));goalSelector.addGoal(2,new BreedGoal(this,.8));goalSelector.addGoal(3,new TemptGoal(this,.6,Ingredient.of(item("infected_wheat"),item("terraberry")),false));goalSelector.addGoal(5,new Graze());goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.6));goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,10));goalSelector.addGoal(8,new RandomLookAroundGoal(this));goalSelector.addGoal(8,new PlanetAnimals.StormShelter(this,2.2));}
 private static Item item(String name){return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets",name));}
 private static Block block(String name){return MorePlanets.CONTENT.get(name).get();}
 @Override protected void defineSynchedData(SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(WOOL,(byte)0);}
 public DyeColor getColor(){return DyeColor.byId(entityData.get(WOOL)&15);}
 public void setColor(DyeColor color){entityData.set(WOOL,(byte)(entityData.get(WOOL)&240|color.getId()&15));}
 public boolean isSheared(){return (entityData.get(WOOL)&16)!=0;}
 public void setSheared(boolean value){entityData.set(WOOL,(byte)(value?entityData.get(WOOL)|16:entityData.get(WOOL)&-17));}
 @Override public boolean isFood(ItemStack stack){return stack.is(item("infected_wheat"))||stack.is(item("terraberry"));}
 @Override public boolean canBeAffected(MobEffectInstance effect){return !effect.is(ExpansionContent.SPORE)&&super.canBeAffected(effect);}
 @Override public boolean causeFallDamage(float distance,float multiplier,DamageSource source){return false;}
 @Override protected float getJumpPower(){if(horizontalCollision||moveControl.hasWanted()&&moveControl.getWantedY()>getY()+.5)return .7F;var path=navigation.getPath();if(path!=null&&!path.isDone()&&path.getNextEntityPos(this).y>getY()+.5)return .7F;return moveControl.getSpeedModifier()<=.6?.4F:.7F;}
 @Override protected SoundEvent getAmbientSound(){return null;}
 @Override protected SoundEvent getJumpSound(){return SoundEvents.SLIME_HURT_SMALL;}
 @Override protected SoundEvent getHurtSound(DamageSource source){return ExtraNibiruMobs.SHLIME_HURT.get();}
 @Override protected SoundEvent getDeathSound(){return ExtraNibiruMobs.SHLIME_DEATH.get();}
 @Override public void tick(){oldSquish=squish;squish+=(squishAmount-squish)*.5F;super.tick();if(onGround()&&!previousGround)squishAmount=-.5F;else if(!onGround()&&previousGround)squishAmount=1;previousGround=onGround();squishAmount*=.6F;if(level().isClientSide&&eatingTicks>0)eatingTicks--;}
 @Override public void handleEntityEvent(byte id){if(id==10)eatingTicks=40;else super.handleEntityEvent(id);}
 public float tailAngle(float partial){return eatingTicks>4&&eatingTicks<=36?-(float)Math.PI/5+(float)Math.PI*7/50*net.minecraft.util.Mth.sin((eatingTicks-4-partial)/16*28.7F):eatingTicks>0?(float)Math.PI/5:-(240F/(float)Math.PI);}
 @Override public void ate(){super.ate();setSheared(false);if(isBaby())ageUp(60);}
 @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,MobSpawnType reason,SpawnGroupData data){setColor(Sheep.getRandomSheepColor(level.getRandom()));return super.finalizeSpawn(level,difficulty,reason,data);}
 @Override public Shlime getBreedOffspring(ServerLevel level,AgeableMob partner){Shlime child=ExtraNibiruMobs.SHLIME.get().create(level);if(child!=null&&partner instanceof Shlime other){var input=CraftingInput.of(2,1,List.of(new ItemStack(DyeItem.byColor(getColor())),new ItemStack(DyeItem.byColor(other.getColor()))));child.setColor(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,level).map(r->r.value().assemble(input,level.registryAccess()).getItem()).filter(DyeItem.class::isInstance).map(DyeItem.class::cast).map(DyeItem::getDyeColor).orElseGet(()->random.nextBoolean()?getColor():other.getColor()));}return child;}
 @Override public boolean isShearable(Player player,ItemStack item,Level level,BlockPos pos){return isAlive()&&!isBaby()&&!isSheared();}
 @Override public List<ItemStack> onSheared(Player player,ItemStack item,Level level,BlockPos pos){if(level.isClientSide)return List.of();setSheared(true);playSound(SoundEvents.SHEEP_SHEAR,1,1);List<ItemStack> drops=new ArrayList<>();int count=1+random.nextInt(3);for(int i=0;i<count;i++)drops.add(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(getColor().getName()+"_wool"))));return drops;}
 @Override public InteractionResult mobInteract(Player player,InteractionHand hand){ItemStack stack=player.getItemInHand(hand);if(stack.getItem() instanceof DyeItem dye&&!isSheared()&&getColor()!=dye.getDyeColor()){if(!level().isClientSide){setColor(dye.getDyeColor());stack.consume(1,player);playSound(SoundEvents.DYE_USE,1,1);}return InteractionResult.sidedSuccess(level().isClientSide);}return super.mobInteract(player,hand);}
 @Override public void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putBoolean("Sheared",isSheared());tag.putByte("Color",(byte)getColor().getId());}
 @Override public void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);setSheared(tag.getBoolean("Sheared"));setColor(DyeColor.byId(tag.getByte("Color")));}
 private boolean grass(BlockState state){return state.is(block("infected_grass"))||state.is(block("green_vein_grass"));}
 private boolean turf(BlockState state){return state.is(block("infected_grass_block"))||state.is(block("green_vein_grass_block"));}
 private final class Graze extends Goal{
  Graze(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.JUMP));}
  @Override public boolean canUse(){return random.nextInt(isBaby()?50:1000)==0&&(grass(level().getBlockState(blockPosition()))||turf(level().getBlockState(blockPosition().below())));}
  @Override public void start(){eatingTicks=40;level().broadcastEntityEvent(Shlime.this,(byte)10);navigation.stop();}
  @Override public void stop(){eatingTicks=0;}
  @Override public boolean canContinueToUse(){return eatingTicks>0;}
  @Override public boolean requiresUpdateEveryTick(){return true;}
  @Override public void tick(){if(--eatingTicks!=4)return;BlockPos pos=blockPosition();boolean grief=net.neoforged.neoforge.event.EventHooks.canEntityGrief(level(),Shlime.this);if(grass(level().getBlockState(pos))){if(grief)level().destroyBlock(pos,false);ate();}else if(turf(level().getBlockState(pos.below()))){if(grief){level().levelEvent(2001,pos.below(),Block.getId(level().getBlockState(pos.below())));level().setBlock(pos.below(),block("infected_dirt").defaultBlockState(),2);}ate();}}
 }
}
