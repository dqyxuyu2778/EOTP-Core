package dev.eotp.core.compat.artifice.mixin;
import dev.eotp.core.compat.artifice.CapacityContext;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.*;
@Pseudo @Mixin(targets="io.redspace.irons_artifice.item.CowboyHatItem",remap=false)
public abstract class CowboyCapacityMixin {
 @WrapMethod(method="onBulletKill")private static void eotp$capacity(LivingDeathEvent event,Operation<Void> original){if(event.getSource().getEntity() instanceof LivingEntity owner)CapacityContext.run(owner.getMainHandItem(),()->original.call(event));else original.call(event);}
}
