package dev.eotp.core.integration.fieryiron.mixin;

import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignis_Entity;
import dev.eotp.core.integration.fieryiron.FieryIronIgnis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value=Ignis_Entity.class,remap=false)
abstract class IgnisFlamesMixin {
    @Redirect(method={"Flameswing","StrikeParticle","Sphereparticle","PatternParticle"},
            at=@At(value="FIELD",target="Lnet/minecraft/core/particles/ParticleTypes;SOUL_FIRE_FLAME:Lnet/minecraft/core/particles/SimpleParticleType;"),
            require=4)
    private SimpleParticleType eotp$fieryIronFlame(){
        return (Object)this instanceof FieryIronIgnis ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME;
    }
}
