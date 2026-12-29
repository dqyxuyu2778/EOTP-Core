package dev.eotp.moreplanets.dungeon;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.ItemStack;

/** Native chest inventory, menu and lid animation; original planetary key gating. */
public final class TreasureChest extends ChestBlockEntity {
 private boolean unlocked;
 public TreasureChest(BlockPos pos,BlockState state) { super(DungeonContent.CHEST.get(),pos,state); }
 public boolean isTreasure() { return BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).getPath().endsWith("_treasure_chest"); }
 public String planet() { return BuiltInRegistries.BLOCK.getKey(getBlockState().getBlock()).getPath().split("_")[0]; }
 public boolean isLocked() { return isTreasure()&&!unlocked; }
 @Override public boolean canOpen(Player player) {
  if(!isLocked())return super.canOpen(player);
  var key=BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets",planet()+"_dungeon_key"));
  for(var hand:net.minecraft.world.InteractionHand.values()) {
   ItemStack held=player.getItemInHand(hand);
   if(held.is(key)) { if(!player.getAbilities().instabuild)held.shrink(1);unlocked=true;setChanged();
    if (!player.level().isClientSide) player.level().playSound(null,worldPosition,dev.eotp.moreplanets.PlanetSounds.UNLOCK.get(),net.minecraft.sounds.SoundSource.BLOCKS,1,1);
    return super.canOpen(player); }
  }
  player.displayClientMessage(Component.translatable("message.moreplanets.dungeon_key_required",key.getDescription()),true);return false;
 }
 @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries) { super.loadAdditional(tag,registries);unlocked=tag.getBoolean("Unlocked"); }
 @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries) { super.saveAdditional(tag,registries);tag.putBoolean("Unlocked",unlocked); }
 public void prepareReward(long seed) { unlocked=false;setLootTable(DungeonContent.COMMON_LOOT,seed);setChanged(); }
 @Override public ItemStack getItem(int slot){return isLocked()?ItemStack.EMPTY:super.getItem(slot);}
 @Override public ItemStack removeItem(int slot,int count){return isLocked()?ItemStack.EMPTY:super.removeItem(slot,count);}
 @Override public ItemStack removeItemNoUpdate(int slot){return isLocked()?ItemStack.EMPTY:super.removeItemNoUpdate(slot);}
 @Override public boolean canPlaceItem(int slot,ItemStack stack) { return !isLocked()&&super.canPlaceItem(slot,stack); }
 @Override public boolean canTakeItem(net.minecraft.world.Container destination,int slot,ItemStack stack) { return !isLocked()&&super.canTakeItem(destination,slot,stack); }
 public static final class Block extends ChestBlock {
  public Block(Properties properties) { super(properties,DungeonContent.CHEST::get); }
  @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new TreasureChest(pos,state); }
 }
}
