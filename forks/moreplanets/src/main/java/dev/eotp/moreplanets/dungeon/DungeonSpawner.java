package dev.eotp.moreplanets.dungeon;

import java.util.UUID;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

/** Saved boss room lifecycle, independent of the Galacticraft tile implementation. */
public final class DungeonSpawner extends BlockEntity {
 private AABB room;private BlockPos chest=BlockPos.ZERO;private UUID boss;private boolean defeated;private int absentTicks;
 public DungeonSpawner(BlockPos pos,BlockState state) { super(DungeonContent.SPAWNER.get(),pos,state); }
 public void setRoom(Vec3 min,Vec3 size) { room=new AABB(min,min.add(size));setChanged(); }
 public void setChestPos(BlockPos pos) { chest=pos==null?BlockPos.ZERO:pos.immutable();setChanged(); }
 public void defeated(LivingEntity entity) { if(boss!=null&&!boss.equals(entity.getUUID()))return;defeated=true;boss=null;if(level.getBlockEntity(chest) instanceof TreasureChest treasure)treasure.prepareReward(level.random.nextLong());setChanged(); }
 public static void tick(Level level,BlockPos pos,BlockState state,DungeonSpawner spawner) {
  if(!(level instanceof ServerLevel server)||spawner.defeated||spawner.room==null)return;
  var players=server.getEntitiesOfClass(Player.class,spawner.room,p->!p.isSpectator());
  Entity active=spawner.boss==null?null:server.getEntity(spawner.boss);
  if(active!=null) {
   for(Player player:players)player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION,240,0,false,false));
   if(players.isEmpty()) { if(++spawner.absentTicks>=100) { active.discard();spawner.boss=null;spawner.absentTicks=0;spawner.setChanged(); } }else spawner.absentTicks=0;
   return;
  }
  // A saved boss may still be loading; do not duplicate it immediately across chunk boundaries.
  if(spawner.boss!=null&&++spawner.absentTicks<100)return;
  if(players.isEmpty())return;
  String planet=BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().split("_")[0];
  String id=switch(planet){case "diona"->"infected_purlonite_slime_boss";case "chalos"->"cheese_cube_eye_boss";default->"mini_vein_floater";};
  var type=BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath("moreplanets",id)).orElseThrow();
  Entity entity=type.create(server);if(!(entity instanceof Mob mob))return;
  mob.moveTo(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,server.random.nextFloat()*360,0);
  mob.setPersistenceRequired();mob.getPersistentData().putLong("DungeonSpawner",pos.asLong());
  mob.finalizeSpawn(server,server.getCurrentDifficultyAt(pos),MobSpawnType.STRUCTURE,null);
  if(server.addFreshEntity(mob)) { spawner.boss=mob.getUUID();spawner.absentTicks=0;spawner.setChanged();server.playSound(null,pos,SoundEvents.AMBIENT_CAVE.value(),SoundSource.AMBIENT,9,1.4F); }
 }
 @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries) {
  super.saveAdditional(tag,registries);tag.putBoolean("Defeated",defeated);tag.putLong("Chest",chest.asLong());if(boss!=null)tag.putUUID("Boss",boss);
  if(room!=null)tag.putIntArray("Room",new int[]{(int)room.minX,(int)room.minY,(int)room.minZ,(int)room.maxX,(int)room.maxY,(int)room.maxZ});
 }
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries) {
  super.loadAdditional(tag,registries);defeated=tag.getBoolean("Defeated");chest=BlockPos.of(tag.getLong("Chest"));boss=tag.hasUUID("Boss")?tag.getUUID("Boss"):null;
  int[] b=tag.getIntArray("Room");if(b.length==6)room=new AABB(b[0],b[1],b[2],b[3],b[4],b[5]);
 }
 public static final class Block extends BaseEntityBlock {
  public Block(Properties properties) { super(properties); }
  @Override protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(Block::new); }
  @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new DungeonSpawner(pos,state); }
  @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
  @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) { return level.isClientSide?null:createTickerHelper(type,DungeonContent.SPAWNER.get(),DungeonSpawner::tick); }
 }
}
