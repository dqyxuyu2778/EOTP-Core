package dev.eotp.core.compat.artifice.mixin;
import io.redspace.irons_artifice.entity.Bullet;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(value=Bullet.class,remap=false)
public interface BulletHitInvoker { @Invoker("onHit")void eotp$hit(HitResult hit); }
