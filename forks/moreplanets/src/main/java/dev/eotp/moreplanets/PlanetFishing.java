package dev.eotp.moreplanets;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.storage.loot.*;
import net.neoforged.neoforge.registries.DeferredItem;
/** Original planetary catches with native fishing physics, luck, lure, durability and events. */
public final class PlanetFishing {
 public static final DeferredItem<FishingRodItem> ROD=MorePlanets.ITEMS.register("space_fishing_rod",()->new FishingRodItem(new Item.Properties().durability(127).rarity(Rarity.RARE)){
  @Override public boolean isValidRepairItem(ItemStack stack,ItemStack material){return material.is(TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("c","ingots/desh")))||super.isValidRepairItem(stack,material);}
 });
 public static void register(){for(String name:new String[]{"zelius_fish","glowing_alien_fish","cheese_fish"})MorePlanets.ITEMS.registerSimpleItem(name,new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(.1F).build()));}
 public static ResourceKey<LootTable> loot(FishingHook hook,ResourceKey<LootTable> original){
  var owner=hook.getPlayerOwner();if(owner==null||(!owner.getMainHandItem().is(ROD.get())&&!owner.getOffhandItem().is(ROD.get())))return original;
  var fluid=hook.level().getFluidState(hook.blockPosition()).getType();String id=BuiltInRegistries.FLUID.getKey(fluid).toString(),table=null;
  if(id.equals("moreplanets:cheese_milk_fluid")||id.equals("moreplanets:flowing_cheese_milk_fluid"))table="cheese_milk_fishing";
  else if(id.equals("moreplanets:infected_purlonite_water_fluid")||id.equals("moreplanets:flowing_infected_purlonite_water_fluid"))table="infected_purlonite_water_fishing";
  else if(id.startsWith("moreplanets:")||hook.level().dimension().location().getNamespace().equals("moreplanets"))table="space_fishing";
  return table==null?original:ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","gameplay/"+table));
 }
}
