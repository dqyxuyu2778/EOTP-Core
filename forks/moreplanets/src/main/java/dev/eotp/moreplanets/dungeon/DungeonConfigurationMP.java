package dev.eotp.moreplanets.dungeon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** The original 30/8/16/7/7 dungeon configuration, stored by stable planet id. */
public final class DungeonConfigurationMP {
 private String planet="diona";
 public DungeonConfigurationMP() {}
 public DungeonConfigurationMP(String planet) { this.planet=planet; }
 public void writeToNBT(CompoundTag tag) { tag.putString("Planet",planet); }
 public void readFromNBT(CompoundTag tag) { String value=tag.getString("Planet"); if(!java.util.Set.of("diona","chalos","nibiru").contains(value))throw new IllegalArgumentException("Unknown dungeon planet "+value); planet=value; }
 public BlockState getBrickBlock() { return DungeonContent.block(planet+"_dungeon_brick").defaultBlockState(); }
 public BlockState getGlowstoneBlock() { return DungeonContent.block("dungeon_glowstone").defaultBlockState(); }
 public BlockState getWebBlock() { return (planet.equals("diona")?DungeonContent.block("infected_purlonite_cobweb"):Blocks.COBWEB).defaultBlockState(); }
 public BlockState getTorchBlock() { return (planet.equals("chalos")?Blocks.WALL_TORCH:DungeonContent.block(planet.equals("diona")?"infected_purlonite_wall_torch":"infected_wall_torch")).defaultBlockState(); }
 public BlockState getAncientChestBlock() { return DungeonContent.block(planet+"_ancient_chest").defaultBlockState(); }
 public int getYPosition() { return 30; }
 public int getHallwayLengthMin() { return 8; }
 public int getHallwayLengthMax() { return 16; }
 public int getHallwayHeight() { return 7; }
 public int getRoomHeight() { return 7; }
 public Class<? extends LegacyDungeonPiece> getBossRoom() { return switch(planet){case "chalos"->RoomBossChalos.class;case "nibiru"->RoomBossNibiru.class;default->RoomBossDiona.class;}; }
 public Class<? extends LegacyDungeonPiece> getTreasureRoom() { return switch(planet){case "chalos"->RoomTreasureChalos.class;case "nibiru"->RoomTreasureNibiru.class;default->RoomTreasureDiona.class;}; }
 public Class<? extends LegacyDungeonPiece> getSpawnerRoom() { return switch(planet){case "chalos"->RoomSpawnerChalos.class;case "nibiru"->RoomSpawnerNibiru.class;default->RoomSpawnerDiona.class;}; }
 public Class<? extends LegacyDungeonPiece> getChestRoom() { return planet.equals("nibiru")?RoomChestNibiru.class:RoomChestMP.class; }
}
