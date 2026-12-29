package dev.eotp.moreplanets;
import java.util.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Original material stats using native equipment, attributes, durability, repair and enchanting. */
public final class PlanetEquipment {
 private static final DeferredRegister<ArmorMaterial> MATERIALS=DeferredRegister.create(Registries.ARMOR_MATERIAL,"moreplanets");
 private static final Tier MULTALIC=new Tier(){
  public int getUses(){return 1951;}public float getSpeed(){return 10;}public float getAttackDamageBonus(){return 5.25F;}public int getEnchantmentValue(){return 12;}
  public TagKey<Block> getIncorrectBlocksForDrops(){return BlockTags.INCORRECT_FOR_DIAMOND_TOOL;}
  public Ingredient getRepairIngredient(){return repair("multalic_crystal_pieces");}
 };
 private static Ingredient repair(String name){return Ingredient.of(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets",name)));}
 public static void register(IEventBus bus){
  armor("illenium","compressed_illenium",40,new int[]{5,10,8,5},.25F);
  armor("diremsium","compressed_diremsium",48,new int[]{7,12,10,7},.5F);
  armor("multalic_crystal","multalic_crystal_pieces",40,new int[]{8,13,11,8},2);
  Tier t=MULTALIC;
  MorePlanets.ITEMS.register("multalic_crystal_sword",()->new SwordItem(t,new Item.Properties().attributes(SwordItem.createAttributes(t,3,-2.4F))));
  MorePlanets.ITEMS.register("multalic_crystal_pickaxe",()->new PickaxeItem(t,new Item.Properties().attributes(PickaxeItem.createAttributes(t,1,-2.8F))));
  MorePlanets.ITEMS.register("multalic_crystal_shovel",()->new ShovelItem(t,new Item.Properties().attributes(ShovelItem.createAttributes(t,1.5F,-3F))));
  MorePlanets.ITEMS.register("multalic_crystal_axe",()->new AxeItem(t,new Item.Properties().attributes(AxeItem.createAttributes(t,0,-3F))));
  MorePlanets.ITEMS.register("multalic_crystal_hoe",()->new HoeItem(t,new Item.Properties().attributes(HoeItem.createAttributes(t,-t.getAttackDamageBonus(),0))));
  var gravity=MATERIALS.register("gravity_boots",()->new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS,0),0,SoundEvents.ARMOR_EQUIP_IRON,()->Ingredient.EMPTY,List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath("moreplanets","gravity_boots"))),0,0));
  MorePlanets.ITEMS.register("gravity_boots",()->new ArmorItem(gravity,ArmorItem.Type.BOOTS,new Item.Properties().stacksTo(1)));
  net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(PlanetEquipment::gravityTick);
  MATERIALS.register(bus);
 }
 private static void armor(String name,String repair,int durability,int[] protection,float toughness){
  var material=MATERIALS.register(name,()->new ArmorMaterial(Map.of(ArmorItem.Type.BOOTS,protection[0],ArmorItem.Type.LEGGINGS,protection[1],ArmorItem.Type.CHESTPLATE,protection[2],ArmorItem.Type.HELMET,protection[3]),12,name.equals("multalic_crystal")?SoundEvents.ARMOR_EQUIP_DIAMOND:SoundEvents.ARMOR_EQUIP_IRON,()->repair(repair),List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath("moreplanets",name))),toughness,0));
  var breathable=MATERIALS.register("breathable_"+name,()->new ArmorMaterial(Map.of(ArmorItem.Type.HELMET,protection[3]),12,SoundEvents.ARMOR_EQUIP_IRON,()->repair(repair),List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath("moreplanets","breathable_"+name))),toughness,0));
  MorePlanets.ITEMS.register("breathable_"+name+"_helmet",()->new ArmorItem(breathable,ArmorItem.Type.HELMET,new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(durability))));
  for(var type:List.of(ArmorItem.Type.HELMET,ArmorItem.Type.CHESTPLATE,ArmorItem.Type.LEGGINGS,ArmorItem.Type.BOOTS))MorePlanets.ITEMS.register(name+"_"+type.getName(),()->new ArmorItem(material,type,new Item.Properties().durability(type.getDurability(durability))));
 }

 private static final ResourceLocation GRAVITY_BOOTS=ResourceLocation.fromNamespaceAndPath("moreplanets","gravity_boots");
 private static void gravityTick(net.neoforged.neoforge.event.tick.PlayerTickEvent.Post event){var player=event.getEntity();if(player.level().isClientSide)return;var attribute=player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY);if(attribute==null)return;
  boolean equipped=BuiltInRegistries.ITEM.getKey(player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.FEET).getItem()).equals(GRAVITY_BOOTS);double base=attribute.getBaseValue(),normal=net.minecraft.world.entity.ai.attributes.Attributes.GRAVITY.value().getDefaultValue();double amount=equipped?(normal-base)*(base<normal?.5:.75):0;var old=attribute.getModifier(GRAVITY_BOOTS);
  if(old!=null&&Math.abs(old.amount()-amount)>1e-9){attribute.removeModifier(GRAVITY_BOOTS);old=null;}if(old==null&&Math.abs(amount)>1e-9)attribute.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(GRAVITY_BOOTS,amount,net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
 }
}
