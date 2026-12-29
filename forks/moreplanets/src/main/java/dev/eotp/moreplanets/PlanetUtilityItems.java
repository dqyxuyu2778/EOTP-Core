package dev.eotp.moreplanets;
import net.minecraft.core.*;import net.minecraft.core.registries.*;import net.minecraft.resources.*;import net.minecraft.tags.*;import net.minecraft.world.*;import net.minecraft.world.entity.*;import net.minecraft.world.entity.player.*;import net.minecraft.world.entity.animal.Sheep;import net.minecraft.world.entity.item.ItemEntity;import net.minecraft.world.entity.ai.attributes.*;import net.minecraft.world.item.*;import net.minecraft.world.item.crafting.Ingredient;import net.minecraft.world.level.block.Block;import net.neoforged.bus.api.IEventBus;import net.neoforged.fml.ModList;import net.neoforged.neoforge.common.*;import net.neoforged.neoforge.event.tick.*;import net.neoforged.neoforge.registries.*;
/** Native flight attribute and native tools, retaining original repair and rejuvenation rules. */
public final class PlanetUtilityItems {
 public static final DeferredItem<Item> AMULET=MorePlanets.ITEMS.registerSimpleItem("gravity_amulet",new Item.Properties().stacksTo(1));
 private static final ResourceLocation FLIGHT=ResourceLocation.fromNamespaceAndPath("moreplanets","gravity_amulet");
 private static final TagKey<Item> REJUVENATING=TagKey.create(Registries.ITEM,ResourceLocation.fromNamespaceAndPath("moreplanets","rejuvenating_tools"));
 public static void register(IEventBus bus){
  MorePlanets.ITEMS.register("creative_space_kit",CreativeSpaceKit::new);
  MorePlanets.ITEMS.register("alien_defender_reinforcement",()->new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));
  MorePlanets.ITEMS.register("blue_dye",()->new Item(new Item.Properties()){
   @Override public InteractionResult interactLivingEntity(ItemStack stack,Player player,LivingEntity target,InteractionHand hand){
    if(target instanceof Sheep sheep&&!sheep.isSheared()&&sheep.getColor()!=DyeColor.BLUE){if(!player.level().isClientSide){sheep.setColor(DyeColor.BLUE);stack.consume(1,player);}return InteractionResult.sidedSuccess(player.level().isClientSide);}
    if(target instanceof Shlime shlime&&!shlime.isSheared()&&shlime.getColor()!=DyeColor.BLUE){if(!player.level().isClientSide){shlime.setColor(DyeColor.BLUE);stack.consume(1,player);}return InteractionResult.sidedSuccess(player.level().isClientSide);}return InteractionResult.PASS;
   }
  });
  MorePlanets.ITEMS.registerSimpleItem("dark_energy_pearl",new Item.Properties());
  tools("cheese_spore_wood",Tiers.WOOD,"cheese_spore_planks");tools("infected_wood",Tiers.WOOD,"infected_oak_planks");tools("alien_berry_wood",Tiers.WOOD,"infected_oak_planks");tools("nibiru_stone",Tiers.STONE,"nibiru_cobblestone");
  NeoForge.EVENT_BUS.addListener(PlanetUtilityItems::playerTick);NeoForge.EVENT_BUS.addListener(PlanetUtilityItems::itemTick);
  bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e)->{if(ModList.get().isLoaded("curios"))e.enqueueWork(PlanetCurios::register);});
 }
 private static void tools(String prefix,Tier original,String repair){Tier tier=new Tier(){public int getUses(){return original.getUses();}public float getSpeed(){return original.getSpeed();}public float getAttackDamageBonus(){return original.getAttackDamageBonus();}public TagKey<Block> getIncorrectBlocksForDrops(){return original.getIncorrectBlocksForDrops();}public int getEnchantmentValue(){return original.getEnchantmentValue();}public Ingredient getRepairIngredient(){return Ingredient.of(MorePlanets.CONTENT.get(repair).get());}};
  MorePlanets.ITEMS.register(prefix+"_sword",()->new SwordItem(tier,new Item.Properties().attributes(SwordItem.createAttributes(tier,3,-2.4F))));MorePlanets.ITEMS.register(prefix+"_shovel",()->new ShovelItem(tier,new Item.Properties().attributes(ShovelItem.createAttributes(tier,1.5F,-3))));MorePlanets.ITEMS.register(prefix+"_pickaxe",()->new PickaxeItem(tier,new Item.Properties().attributes(PickaxeItem.createAttributes(tier,1,-2.8F))));MorePlanets.ITEMS.register(prefix+"_axe",()->new AxeItem(tier,new Item.Properties().attributes(AxeItem.createAttributes(tier,original==Tiers.WOOD?6:7,-3.2F))));MorePlanets.ITEMS.register(prefix+"_hoe",()->new HoeItem(tier,new Item.Properties().attributes(HoeItem.createAttributes(tier,-original.getAttackDamageBonus(),original==Tiers.WOOD?-3:-2))));
 }
 private static void repair(ItemStack stack){if(stack.is(REJUVENATING)&&stack.isDamaged()&&stack.getDamageValue()<stack.getMaxDamage())stack.setDamageValue(Math.max(0,stack.getDamageValue()-1));}
 private static void playerTick(PlayerTickEvent.Post event){if(!(event.getEntity() instanceof net.minecraft.server.level.ServerPlayer player))return;if(player.tickCount%600==0){for(int i=0;i<player.getInventory().getContainerSize();i++)repair(player.getInventory().getItem(i));}
  var flight=player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);if(flight==null)return;boolean inventoryFlight=!ModList.get().isLoaded("curios")&&player.getInventory().contains(new ItemStack(AMULET.get()));if(inventoryFlight&&!flight.hasModifier(FLIGHT))flight.addTransientModifier(new AttributeModifier(FLIGHT,1,AttributeModifier.Operation.ADD_VALUE));else if(!inventoryFlight)flight.removeModifier(FLIGHT);
 }
 private static void itemTick(EntityTickEvent.Post event){if(event.getEntity() instanceof ItemEntity item&&!item.level().isClientSide&&item.tickCount%600==0&&item.getItem().is(REJUVENATING)&&item.getItem().isDamaged()){var stack=item.getItem().copy();repair(stack);item.setItem(stack);item.level().levelEvent(2005,item.blockPosition(),0);}}
}
