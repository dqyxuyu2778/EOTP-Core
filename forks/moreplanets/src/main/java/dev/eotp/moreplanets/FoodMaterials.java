package dev.eotp.moreplanets;
import net.minecraft.world.item.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.effect.*;
import net.minecraft.core.component.DataComponents;
/** Original material identities and food values through native item components. */
public final class FoodMaterials {
 private FoodMaterials() {}
 public static void register() {
  MorePlanets.ITEMS.register("laser_bullet", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("infected_purlonite_laser_bullet", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
  MorePlanets.ITEMS.register("vein_floater_disc", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("upgrade_template", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("shield_damage_upgrade", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("shield_size_upgrade", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("shield_capacity_upgrade", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("machine_speed_upgrade", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("compressed_setrorium", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("alien_miner_part", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
  MorePlanets.ITEMS.register("glowing_iron_ingot", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
  MorePlanets.ITEMS.register("black_hole_fragments", () -> new Item(new Item.Properties().rarity(Rarity.EPIC)));
  MorePlanets.ITEMS.register("infected_purlonite_slimeball", () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
  MorePlanets.ITEMS.register("compressed_zyptorium", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("raw_cheese_beef", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.2F).build())));
  MorePlanets.ITEMS.register("cooked_cheese_beef", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build())));
  MorePlanets.ITEMS.register("cheese_spore_berry", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.4F).build())));
  MorePlanets.ITEMS.register("infected_coal", () -> new FuelItem(new Item.Properties()));
  MorePlanets.ITEMS.register("infected_charcoal", () -> new FuelItem(new Item.Properties()));
  MorePlanets.ITEMS.register("shlime_tail", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("infected_prismarine_shard", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("infected_prismarine_crystals", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("infected_apple", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.3F).build())));
  MorePlanets.ITEMS.register("infected_golden_apple", () -> new Item(new Item.Properties().rarity(Rarity.RARE).food(new FoodProperties.Builder().nutrition(4).saturationModifier(1.2F).alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.ABSORPTION,2400,0),1.0F).effect(() -> new MobEffectInstance(MobEffects.REGENERATION,120,1),1.0F).build())));
  MorePlanets.ITEMS.register("enchanted_infected_golden_apple", () -> new Item(new Item.Properties().rarity(Rarity.EPIC).food(new FoodProperties.Builder().nutrition(4).saturationModifier(1.5F).alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.ABSORPTION,2400,0),1.0F).effect(() -> new MobEffectInstance(MobEffects.REGENERATION,600,4),1.0F).effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE,6000,0),1.0F).effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE,6000,0),1.0F).build()).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE,true)));
  MorePlanets.ITEMS.register("infected_melon_slice", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.4F).build())));
  MorePlanets.ITEMS.register("alien_berry", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(1.0F).build())));
  MorePlanets.ITEMS.register("golden_alien_berry", () -> new Item(new Item.Properties().rarity(Rarity.RARE).food(new FoodProperties.Builder().nutrition(5).saturationModifier(1.25F).alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.ABSORPTION,3600,0),1.0F).effect(() -> new MobEffectInstance(MobEffects.REGENERATION,60,1),1.0F).build())));
  MorePlanets.ITEMS.register("raw_shlime_meat", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build())));
  MorePlanets.ITEMS.register("cooked_shlime_meat", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.8F).build())));
  MorePlanets.ITEMS.register("infected_wheat", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("infected_clay_ball", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("nibiru_dungeon_key_bow", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("nibiru_dungeon_key_blade", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("waste_rod_picker", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("nuclear_waste_rod", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("extrailonite_ingot", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("compressed_extrailonite", () -> new Item(new Item.Properties()));
  MorePlanets.ITEMS.register("strawberry", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.25F).build())));
  MorePlanets.ITEMS.register("giant_blueberry", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.45F).build())));
  MorePlanets.ITEMS.register("chocolate_bar", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.6F).build())));
  MorePlanets.ITEMS.register("jelly_beans", () -> new FastFood(new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.05F).build())));
  MorePlanets.ITEMS.register("marshmallow", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.15F).build())));
  MorePlanets.ITEMS.register("cooked_marshmallow", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.35F).build())));
  MorePlanets.ITEMS.register("blue_pear", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.025F).build())));
  MorePlanets.ITEMS.register("red_candy_cane_stick", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build())));
  MorePlanets.ITEMS.register("green_candy_cane_stick", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build())));
  MorePlanets.ITEMS.register("blue_candy_cane_stick", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build())));
  MorePlanets.ITEMS.register("orange_candy_cane_stick", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build())));
  MorePlanets.ITEMS.register("pink_candy_cane_stick", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build())));
  MorePlanets.ITEMS.register("yellow_candy_cane_stick", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build())));
  MorePlanets.ITEMS.register("purple_candy_cane_stick", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build())));
  MorePlanets.ITEMS.register("rainbow_candy_cane_stick", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.5F).build())));
  MorePlanets.ITEMS.register("grape_jelly", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.35F).build())));
  MorePlanets.ITEMS.register("raspberry_jelly", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.35F).build())));
  MorePlanets.ITEMS.register("strawberry_jelly", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.35F).build())));
  MorePlanets.ITEMS.register("berry_jelly", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.35F).build())));
  MorePlanets.ITEMS.register("lime_jelly", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.35F).build())));
  MorePlanets.ITEMS.register("orange_jelly", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.35F).build())));
  MorePlanets.ITEMS.register("green_jelly", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.35F).build())));
  MorePlanets.ITEMS.register("lemon_jelly", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.35F).build())));
 }
 private static final class FastFood extends Item {
  FastFood(Item.Properties properties){super(properties);}
  @Override public int getUseDuration(ItemStack stack,net.minecraft.world.entity.LivingEntity entity){return 8;}
 }
 private static final class FuelItem extends Item {
  FuelItem(Item.Properties properties){super(properties);}
  @Override public int getBurnTime(ItemStack stack,net.minecraft.world.item.crafting.RecipeType<?> type){return 1600;}
 }
}
