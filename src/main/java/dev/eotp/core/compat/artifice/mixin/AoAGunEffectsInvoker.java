package dev.eotp.core.compat.artifice.mixin;
import net.tslat.aoa3.content.item.weapon.gun.AoAGun;
import net.tslat.aoa3.content.entity.projectile.base.WeaponProjectile;
import net.tslat.tme.api.object.RayTrace;
import net.minecraft.world.level.Level;import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(value=AoAGun.class,remap=false)
public interface AoAGunEffectsInvoker {
 @Invoker("onDamageEntity") void eotp$nativeHit(Level level,WeaponProjectile projectile,RayTrace<?> hit,Entity target,float damage);
}
