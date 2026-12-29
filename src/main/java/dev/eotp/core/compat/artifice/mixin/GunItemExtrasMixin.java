package dev.eotp.core.compat.artifice.mixin;
import dev.eotp.core.compat.artifice.*;
import net.minecraft.world.item.*;import net.minecraft.network.chat.Component;import java.util.List;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
@Pseudo @Mixin(targets="io.redspace.irons_artifice.item.GunItem",remap=false)
public abstract class GunItemExtrasMixin {
 @WrapMethod(method="appendHoverText") private void eotp$tooltip(ItemStack stack,Item.TooltipContext context,List<Component> lines,TooltipFlag flag,Operation<Void> original){CapacityContext.run(stack,()->original.call(stack,context,lines,flag));}
 @WrapMethod(method="getBarWidth") private int eotp$bar(ItemStack stack,Operation<Integer> original){return CapacityContext.with(stack,()->original.call(stack));}
 @Redirect(method="appendHoverText",at=@At(value="INVOKE",target="Lio/redspace/irons_artifice/gun/GunProfile;modifierSlots()I"))
 private int eotp$slots(io.redspace.irons_artifice.gun.GunProfile gun,ItemStack stack,Item.TooltipContext context,List<Component> lines,TooltipFlag flag){return gun.modifierSlots()+WeaponAccessories.extraSlots(stack);}
}
