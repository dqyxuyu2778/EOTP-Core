package dev.eotp.core.compat.artifice;
import io.redspace.irons_artifice.modifier.*;
import io.redspace.irons_artifice.data.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import java.util.*;
public class AccessoryItem extends ModifierItem {
 public final AccessoryKind kind;
 public AccessoryItem(AccessoryKind kind){super(new Item.Properties().stacksTo(1),new GunModifier(){
  public void apply(ShotComponentMap map){
   map.set(WeaponAccessories.flags.get(kind),true);
   if(kind==AccessoryKind.COLOUR_CANNON){map.modifyValue(ShotComponents.PROJECTILE_COUNT,new ValueModifier(6,ValueModifier.Operation.ADD));map.modifyValue(ShotComponents.SPREAD,new ValueModifier(5,ValueModifier.Operation.ADD));}
   if(kind!=AccessoryKind.POTION_BULLET) WeaponAccessories.addTrail(map,kind.color);
  }
  public void getDescriptionText(java.util.function.Consumer<Component> out){out.accept(Component.translatable("tooltip.eotp_core."+kind.id()));}
 });this.kind=kind;}
 @Override public Component getName(ItemStack stack){return kind==AccessoryKind.POTION_BULLET&&PotionBullet.full(stack)?Component.translatable("item.eotp_core.filled_potion_bullet"):super.getName(stack);}
 @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,List<Component> lines,TooltipFlag flag){super.appendHoverText(stack,context,lines,flag);if(kind==AccessoryKind.POTION_BULLET)PotionBullet.tooltip(stack,lines);}
}
