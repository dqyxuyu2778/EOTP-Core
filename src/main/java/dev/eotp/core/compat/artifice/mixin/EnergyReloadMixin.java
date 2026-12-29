package dev.eotp.core.compat.artifice.mixin;

import dev.eotp.core.compat.artifice.EnergyReload;
import io.redspace.irons_artifice.data.ReloadResult;
import io.redspace.irons_artifice.item.GunItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.redspace.irons_artifice.item.GunplayManager", remap = false)
public abstract class EnergyReloadMixin {
    @Shadow private static boolean requiresAmmo(LivingEntity living) { throw new AssertionError(); }
    @Inject(method = "attemptStartReload", at = @At("HEAD"), cancellable = true)
    private static void eotp$checkEnergy(LivingEntity living, ItemStack gun, CallbackInfoReturnable<ReloadResult> cir) {
        if (EnergyReload.installed(gun) && gun.getItem() instanceof GunItem item
                && GunItem.getMagazine(gun).missing(item.magazineCapacity()) > 0 && !EnergyReload.pay(gun, true))
            cir.setReturnValue(ReloadResult.NO_AMMO);
    }
    @Inject(method = "attemptFinishReload", at = @At("HEAD"), cancellable = true)
    private static void eotp$consumeEnergy(LivingEntity living, ItemStack gun, int rounds, CallbackInfoReturnable<ReloadResult> cir) {
        if (EnergyReload.installed(gun) && gun.getItem() instanceof GunItem item
                && GunItem.getMagazine(gun).missing(item.magazineCapacity()) > 0
                && !EnergyReload.pay(gun, living.level().isClientSide()))
            cir.setReturnValue(ReloadResult.NO_AMMO);
    }
    @Redirect(method = "attemptStartReload", at = @At(value = "INVOKE", target = "Lio/redspace/irons_artifice/item/GunplayManager;requiresAmmo(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private static boolean eotp$startAmmo(LivingEntity queried, LivingEntity living, ItemStack gun) {
        return !EnergyReload.installed(gun) && requiresAmmo(queried);
    }
    @Redirect(method = "attemptFinishReload", at = @At(value = "INVOKE", target = "Lio/redspace/irons_artifice/item/GunplayManager;requiresAmmo(Lnet/minecraft/world/entity/LivingEntity;)Z"))
    private static boolean eotp$finishAmmo(LivingEntity queried, LivingEntity living, ItemStack gun, int rounds) {
        return !EnergyReload.installed(gun) && requiresAmmo(queried);
    }
}
