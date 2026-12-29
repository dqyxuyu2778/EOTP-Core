package dev.eotp.moreplanets;
import com.google.common.collect.*;import net.minecraft.core.Holder;import net.minecraft.resources.ResourceLocation;import net.minecraft.world.entity.ai.attributes.*;import net.minecraft.world.item.ItemStack;import net.neoforged.neoforge.common.NeoForgeMod;import top.theillusivec4.curios.api.*;import top.theillusivec4.curios.api.type.capability.ICurioItem;
/** Loaded only with Curios: reuse its slot and attribute lifecycle instead of toggling player abilities. */
public final class PlanetCurios {
 public static void register(){CuriosApi.registerCurio(PlanetUtilityItems.AMULET.get(),new ICurioItem(){
  @Override public Multimap<Holder<Attribute>,AttributeModifier> getAttributeModifiers(SlotContext context,ResourceLocation id,ItemStack stack){var modifiers=HashMultimap.<Holder<Attribute>,AttributeModifier>create();modifiers.put(NeoForgeMod.CREATIVE_FLIGHT,new AttributeModifier(id,1,AttributeModifier.Operation.ADD_VALUE));return modifiers;}
 });}
}
