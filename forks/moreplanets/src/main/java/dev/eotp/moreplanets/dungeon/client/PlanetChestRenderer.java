package dev.eotp.moreplanets.dungeon.client;
import dev.eotp.moreplanets.dungeon.TreasureChest;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.resources.model.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.properties.ChestType;
/** Native chest opening/interpolation and paired geometry; original planetary chest texture atlas. */
public final class PlanetChestRenderer extends ChestRenderer<TreasureChest> {
 public PlanetChestRenderer(BlockEntityRendererProvider.Context context){super(context);}
 @Override protected Material getMaterial(TreasureChest chest,ChestType type){String name=BuiltInRegistries.BLOCK.getKey(chest.getBlockState().getBlock()).getPath();return new Material(Sheets.CHEST_SHEET,ResourceLocation.fromNamespaceAndPath("moreplanets","entity/chest/"+name+(type==ChestType.SINGLE?"":type==ChestType.LEFT?"_left":"_right")));}
}
