package dev.eotp.moreplanets.dungeon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import net.minecraft.world.effect.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

/** Original 12-frame eye ritual and surface boss, with native eye navigation and block entities. */
public final class VeinPortal extends BlockEntity {
 private int age,delay;private boolean center,spawned;
 public VeinPortal(BlockPos pos,BlockState state) { super(DungeonContent.PORTAL_ENTITY.get(),pos,state); }
 public static void tick(Level level,BlockPos pos,BlockState state,VeinPortal portal) {
  if(!(level instanceof ServerLevel server))return;
  if(portal.age++<5&&!portal.spawned) {
   boolean square=true;for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)square&=level.getBlockState(pos.offset(x,0,z)).is(state.getBlock());
   if(square) {
    portal.center=true;var boss=BossContent.VEIN.get().create(level);
    if(boss!=null) { boss.moveTo(pos.getX()+.5,server.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,pos.getX(),pos.getZ()),pos.getZ()+.5,0,0);server.addFreshEntity(boss);portal.spawned=true;portal.delay=120;portal.setChanged(); }
   }
  }
  if(portal.center&&portal.delay>0&&--portal.delay==1) {
   Player nearest=server.getNearestPlayer(pos.getX(),pos.getY(),pos.getZ(),64,false);
   if(nearest instanceof ServerPlayer player) { int x=player.getBlockX()+server.random.nextInt(64),z=player.getBlockZ()+server.random.nextInt(64),y=server.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);player.stopRiding();player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,120,10));player.teleportTo(x+.5,y,z+.5); }
  }
 }
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries) { super.loadAdditional(tag,registries);age=tag.getInt("Age");delay=tag.getInt("Delay");center=tag.getBoolean("Center");spawned=tag.getBoolean("Spawned"); }
 @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries) { super.saveAdditional(tag,registries);tag.putInt("Age",age);tag.putInt("Delay",delay);tag.putBoolean("Center",center);tag.putBoolean("Spawned",spawned); }
 public static final class PortalBlock extends BaseEntityBlock {
  public PortalBlock(Properties properties){super(properties);}
  @Override protected MapCodec<? extends BaseEntityBlock> codec(){return simpleCodec(PortalBlock::new);}
  @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new VeinPortal(pos,state);}
  @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
  @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return box(0,0,0,16,12,16);}
  @Override protected void entityInside(BlockState state,Level level,BlockPos pos,Entity entity){if(entity instanceof LivingEntity living)living.addEffect(new MobEffectInstance(MobEffects.CONFUSION,120,0,false,false));}
  @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide?null:createTickerHelper(type,DungeonContent.PORTAL_ENTITY.get(),VeinPortal::tick);}
 }
 public static final class FrameBlock extends EndPortalFrameBlock {
  public FrameBlock(Properties properties){super(properties);}
  @Override public MapCodec<EndPortalFrameBlock> codec(){return EndPortalFrameBlock.CODEC;}
 }
 public static final class EyeItem extends Item {
  public EyeItem(Properties properties){super(properties);}
  @Override public InteractionResult useOn(UseOnContext context) {
   Level level=context.getLevel();BlockPos pos=context.getClickedPos();BlockState state=level.getBlockState(pos);
   if(!state.is(DungeonContent.block("vein_frame"))||state.getValue(EndPortalFrameBlock.HAS_EYE))return InteractionResult.PASS;
   if(!level.isClientSide) {
    level.setBlock(pos,state.setValue(EndPortalFrameBlock.HAS_EYE,true),3);context.getItemInHand().shrink(1);level.levelEvent(1503,pos,0);
    for(int cx=-2;cx<=2;cx++)for(int cz=-2;cz<=2;cz++) {
     BlockPos center=pos.offset(cx,0,cz);boolean valid=true;
     for(Direction direction:Direction.Plane.HORIZONTAL)for(int offset=-1;offset<=1;offset++) {
      BlockPos frame=center.relative(direction,2).relative(direction.getClockWise(),offset);BlockState fs=level.getBlockState(frame);
      valid&=fs.is(DungeonContent.block("vein_frame"))&&fs.getValue(EndPortalFrameBlock.HAS_EYE)&&fs.getValue(EndPortalFrameBlock.FACING)==direction.getOpposite();
     }
     if(valid) { for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)level.setBlock(center.offset(x,0,z),DungeonContent.block("vein_portal").defaultBlockState(),3);return InteractionResult.CONSUME; }
    }
   }return InteractionResult.sidedSuccess(level.isClientSide);
  }
  @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand) {
   ItemStack stack=player.getItemInHand(hand);
   if(level instanceof ServerLevel server) {
    BlockPos target=server.findNearestMapStructure(TagKey.create(Registries.STRUCTURE,ResourceLocation.fromNamespaceAndPath("moreplanets","eye_of_vein_located")),player.blockPosition(),100,false);
    if(target==null)return InteractionResultHolder.fail(stack);
    EyeOfEnder eye=new EyeOfEnder(level,player.getX(),player.getY()+player.getBbHeight()/2,player.getZ());eye.setItem(stack.copyWithCount(1));eye.signalTo(target);server.addFreshEntity(eye);if(!player.isCreative())stack.shrink(1);player.awardStat(net.minecraft.stats.Stats.ITEM_USED.get(this));
   }return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
  }
 }
}
