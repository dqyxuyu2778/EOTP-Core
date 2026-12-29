package dev.eotp.moreplanets;
import net.minecraft.world.item.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredItem;
/** Native food-use lifecycle, empty-container return and original protection durations. */
public final class ProtectionCapsules {
 public static final DeferredItem<Item> EMPTY=MorePlanets.ITEMS.registerSimpleItem("empty_capsule",new Item.Properties().stacksTo(16));
 public static void register(){for(boolean spore:new boolean[]{true,false})MorePlanets.ITEMS.register(spore?"infected_spore_protection_capsule":"dark_energy_protection_capsule",()->new Item(new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(0).saturationModifier(0).alwaysEdible().usingConvertsTo(EMPTY.get()).effect(()->new MobEffectInstance(spore?PlanetEffects.SPORE_PROTECTION:PlanetEffects.DARK_PROTECTION,spore?36020:15020,0,true,true),1).build())){
  @Override public ItemStack finishUsingItem(ItemStack stack,Level level,LivingEntity consumer){if(!level.isClientSide)consumer.removeEffect(spore?PlanetEffects.SPORE_PROTECTION:PlanetEffects.DARK_PROTECTION);return super.finishUsingItem(stack,level,consumer);}
 });}
}
