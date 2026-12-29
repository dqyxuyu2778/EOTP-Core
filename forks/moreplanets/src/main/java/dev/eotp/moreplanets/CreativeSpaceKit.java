package dev.eotp.moreplanets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
/** Original convenience kit adapted to the installed native Stellaris spacesuit inventory. */
public final class CreativeSpaceKit extends Item {
 public CreativeSpaceKit(){super(new Properties().stacksTo(1).rarity(Rarity.EPIC));}
 @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){if(!level.isClientSide){for(var slot:java.util.List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET)){
  String part=switch(slot){case HEAD->"helmet";case CHEST->"chestplate";case LEGS->"leggings";default->"boots";};ItemStack stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("stellaris","jet_suit_"+part)));
  if(slot==EquipmentSlot.CHEST){var tank=stack.getCapability(Capabilities.FluidHandler.ITEM);if(tank!=null)tank.fill(new FluidStack(BuiltInRegistries.FLUID.get(ResourceLocation.fromNamespaceAndPath("stellaris","oxygen")),6000),IFluidHandler.FluidAction.EXECUTE);}
  ItemStack old=player.getItemBySlot(slot);player.setItemSlot(slot,stack);if(!old.isEmpty()&&!player.getInventory().add(old))player.drop(old,false);
 }}return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide);}
 @Override public void appendHoverText(ItemStack stack,TooltipContext context,java.util.List<Component> text,TooltipFlag flag){text.add(Component.translatable("tooltip.moreplanets.creative_space_kit").withStyle(ChatFormatting.RED));}
}
