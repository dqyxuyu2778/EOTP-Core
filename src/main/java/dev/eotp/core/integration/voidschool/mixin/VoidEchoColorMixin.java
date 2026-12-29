package dev.eotp.core.integration.voidschool.mixin;

import dev.eotp.core.integration.voidschool.VoidArsenalContent;
import dev.eotp.core.integration.voidschool.VoidArsenalEcho;
import io.redspace.ironsspellbooks.entity.spells.EchoingStrikeEntity;
import io.redspace.ironsspellbooks.particle.BlastwaveParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Colors only our subclass. Native old Echo damage, delay and ordinary Iron effects are unchanged. */
@Mixin(value=EchoingStrikeEntity.class,remap=false)
public abstract class VoidEchoColorMixin {
    @ModifyArg(method="tick",at=@At(value="INVOKE",target="Lio/redspace/ironsspellbooks/capabilities/magic/MagicManager;spawnParticles(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDDZ)V"),index=1)
    private ParticleOptions eotp$serverColor(ParticleOptions original){
        if((Object)this instanceof VoidArsenalEcho echo){
            if(original instanceof BlastwaveParticleOptions){int rgb=VoidArsenalContent.color(echo.colorIndex());return new BlastwaveParticleOptions(new Vector3f(((rgb>>16)&255)/255f,((rgb>>8)&255)/255f,(rgb&255)/255f),echo.getRadius()*.9f);}
            return VoidArsenalContent.particle(echo.colorIndex());
        }
        return original;
    }
    @ModifyArg(method="tick",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"),index=0)
    private ParticleOptions eotp$clientColor(ParticleOptions original){return (Object)this instanceof VoidArsenalEcho echo?VoidArsenalContent.particle(echo.colorIndex()):original;}
}
