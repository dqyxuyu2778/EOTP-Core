package dev.eotp.moreplanets.mixin;
import net.minecraft.core.registries.BuiltInRegistries;import net.minecraft.world.entity.*;import net.minecraft.world.item.Item;import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
/** The native spacesuit check still checks the chest/legs and consumes its native oxygen tank. */
@Mixin(value=com.st0x0ef.stellaris.common.utils.Utils.class,remap=false)
public abstract class StellarisEquipmentMixin {
 @Inject(method="isLivingInArmor",at=@At("HEAD"),cancellable=true)
 private static void moreplanets$wearable(LivingEntity entity,EquipmentSlot slot,Item expected,CallbackInfoReturnable<Boolean> cir){var actual=BuiltInRegistries.ITEM.getKey(entity.getItemBySlot(slot).getItem());var required=BuiltInRegistries.ITEM.getKey(expected);if(!actual.getNamespace().equals("moreplanets")||!required.getNamespace().equals("stellaris"))return;
  if(slot==EquipmentSlot.HEAD&&required.getPath().equals("space_suit_helmet")&&java.util.Set.of("breathable_illenium_helmet","breathable_diremsium_helmet","breathable_multalic_crystal_helmet").contains(actual.getPath()))cir.setReturnValue(true);
  if(slot==EquipmentSlot.FEET&&required.getPath().equals("space_suit_boots")&&actual.getPath().equals("gravity_boots"))cir.setReturnValue(true);
 }
}
