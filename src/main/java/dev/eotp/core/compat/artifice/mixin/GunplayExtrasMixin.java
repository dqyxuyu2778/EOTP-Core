package dev.eotp.core.compat.artifice.mixin;
import dev.eotp.core.compat.artifice.*;
import io.redspace.irons_artifice.data.ReloadResult;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
@Pseudo @Mixin(targets="io.redspace.irons_artifice.item.GunplayManager",remap=false)
public abstract class GunplayExtrasMixin {
 @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="tryFire", at=@At(value="INVOKE", target="Lio/redspace/irons_artifice/gun/ShotProfile;fireDelayTicks()I"))
 private static int eotp$gatlingInterval(ShotProfile shot, Operation<Integer> original, @Local(argsOnly=true) LivingEntity shooter) {
     if (shot.itemStack().is(MagicBulletGun.GATLING.get())) return GatlingCadence.afterShot(shooter, shot);
     return original.call(shot);
 }
 @WrapMethod(method="attemptStartReload") private static ReloadResult eotp$start(LivingEntity who,ItemStack stack,Operation<ReloadResult> original){WeaponAccessories.normalize(stack);return CapacityContext.with(stack,()->original.call(who,stack));}
 @WrapMethod(method="attemptFinishReload") private static ReloadResult eotp$finish(LivingEntity who,ItemStack stack,int rounds,Operation<ReloadResult> original){return CapacityContext.with(stack,()->original.call(who,stack,rounds));}
 @WrapMethod(method="fireShot") private static void eotp$shot(ServerLevel level,LivingEntity who,Vec3 pos,Vec3 dir,ShotProfile profile,Operation<Void> original){CapacityContext.run(profile.itemStack(),()->original.call(level,who,pos,dir,profile));}
 @WrapMethod(method="compose") private static ShotProfile eotp$composeCapacity(LivingEntity who,GunProfile gun,ItemStack stack,Operation<ShotProfile> original){return CapacityContext.with(stack,()->original.call(who,gun,stack));}
 @Inject(method="compose",at=@At("RETURN"),cancellable=true) private static void eotp$compose(LivingEntity who,GunProfile gun,ItemStack stack,CallbackInfoReturnable<ShotProfile> cir){cir.setReturnValue(WeaponAccessories.finishCompose(cir.getReturnValue()));}
 @Redirect(method="fireShot",at=@At(value="INVOKE",target="Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
 private static boolean eotp$bullet(ServerLevel level,net.minecraft.world.entity.Entity entity,@Local(name="i") int index){
  if(entity instanceof Bullet bullet){WeaponAccessories.perBullet(bullet,index);MagicBulletGun.fired(level,bullet,index);if(WeaponAccessories.has(bullet.getProfile(),AccessoryKind.EMBER_RAY))return NativeWeaponEffects.fireEmber(level,bullet);}
  return level.addFreshEntity(entity);
 }
}

