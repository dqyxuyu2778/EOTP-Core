package dev.eotp.core.compat.artifice.mixin;
import dev.eotp.core.compat.artifice.WeaponAccessories;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.*;
@Pseudo @Mixin(targets="io.redspace.irons_artifice.menu.GunContainer",remap=false)
public abstract class GunContainerMixin {
 @Shadow public abstract ItemStack getGunStack();
 @Inject(method="sizeFromStack",at=@At("RETURN"),cancellable=true)
 private static void eotp$slots(ItemStack stack,CallbackInfoReturnable<Integer> cir){if(cir.getReturnValue()>0)cir.setReturnValue(cir.getReturnValue()+WeaponAccessories.extraSlots(stack));}
 @Inject(method="setChanged",at=@At("TAIL")) private void eotp$clamp(CallbackInfo ci){WeaponAccessories.normalize(getGunStack());}
}
