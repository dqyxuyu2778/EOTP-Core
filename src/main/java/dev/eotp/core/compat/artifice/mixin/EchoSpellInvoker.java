package dev.eotp.core.compat.artifice.mixin;
import io.redspace.ironsspellbooks.spells.ender.EchoingStrikesSpell;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(value = EchoingStrikesSpell.class, remap = false)
public interface EchoSpellInvoker {
    @Invoker("getAmplifierForLevel") int eotp$amplifier(int level, LivingEntity caster);
}
