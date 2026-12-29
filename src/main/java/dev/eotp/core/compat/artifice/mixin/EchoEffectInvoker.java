package dev.eotp.core.compat.artifice.mixin;
import io.redspace.ironsspellbooks.effect.EchoingStrikesEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(value = EchoingStrikesEffect.class, remap = false)
public interface EchoEffectInvoker {
    @Invoker("createEchoingSword")
    static void eotp$sword(LivingEntity owner, Level level, LivingEntity target, float damage) { throw new AssertionError(); }
    @Invoker("createEchoingArrow")
    static void eotp$arrow(LivingEntity owner, Level level, LivingEntity target, float damage) { throw new AssertionError(); }
}
