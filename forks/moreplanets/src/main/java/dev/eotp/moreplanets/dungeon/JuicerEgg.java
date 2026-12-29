package dev.eotp.moreplanets.dungeon;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.*;
public final class JuicerEgg extends SlimeBlock implements EntityBlock {
 public JuicerEgg(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.SLIME_BLOCK).strength(.5F,0).friction(.8F).noOcclusion());}
 @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
 @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new Egg(pos,state);}
 @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return level.isClientSide||type!=DungeonContent.JUICER_EGG_ENTITY.get()?null:(l,p,s,e)->((Egg)e).tick();}
 @Override public BlockState playerWillDestroy(Level level,BlockPos pos,BlockState state,Player player){if(!level.isClientSide&&level.random.nextInt(5)==0)hatch(level,pos);return super.playerWillDestroy(level,pos,state,player);}
 @Override protected void onProjectileHit(Level level,BlockState state,BlockHitResult hit,Projectile projectile){if(!level.isClientSide&&projectile instanceof AbstractArrow){projectile.discard();level.destroyBlock(hit.getBlockPos(),false);if(level.random.nextInt(5)==0)hatch(level,hit.getBlockPos());}}
 static void hatch(Level level,BlockPos pos){var mob=BossContent.JUICER.get().create(level);if(mob!=null){mob.moveTo(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,0,0);level.addFreshEntity(mob);}}
 public static final class Egg extends BlockEntity {
  private boolean needPlayerNearby;
  public Egg(BlockPos pos,BlockState state){super(DungeonContent.JUICER_EGG_ENTITY.get(),pos,state);}
  public void setNeedPlayerNearby(){needPlayerNearby=true;setChanged();}
  void tick(){if(!needPlayerNearby||level==null)return;for(Player player:level.getEntitiesOfClass(Player.class,new AABB(worldPosition).inflate(5))){if(!player.isCreative()&&!player.isSpectator()&&level.random.nextInt(20)==0){level.destroyBlock(worldPosition,false);hatch(level,worldPosition);break;}}}
  @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);tag.putBoolean("NeedPlayerNearby",needPlayerNearby);}
  @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){super.loadAdditional(tag,registries);needPlayerNearby=tag.getBoolean("NeedPlayerNearby");}
 }
}
