package dev.eotp.core.compat.artifice.mixin;
import dev.eotp.core.compat.artifice.CapacityContext;
import io.redspace.irons_artifice.gun.ShotProfile;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.*;
@Pseudo @Mixin(targets="io.redspace.irons_artifice.utils.RecoilHelper",remap=false)
public abstract class RecoilCapacityMixin {
 @WrapMethod(method="getBulletIndex")private static int eotp$index(ShotProfile p,Operation<Integer> original){return CapacityContext.with(p.itemStack(),()->original.call(p));}
}
