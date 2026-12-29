package dev.eotp.moreplanets;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
/** Original 20 >> amplifier cadence, one damage, plus spore exhaustion. */
public final class InfectionEffect extends MobEffect {
    private final boolean spore;
    public InfectionEffect(boolean spore) { super(MobEffectCategory.HARMFUL,spore?0xCD5532:0x8861D1); this.spore=spore; }
    @Override public boolean shouldApplyEffectTickThisTick(int duration,int amplifier) { int interval=amplifier>=5?0:20>>amplifier; return interval==0||duration%interval==0; }
    @Override public boolean applyEffectTick(LivingEntity entity,int amplifier) {
        if (!entity.level().isClientSide && (!spore || !entity.hasEffect(PlanetEffects.SPORE_PROTECTION))) {
            var key=ResourceKey.create(Registries.DAMAGE_TYPE,ResourceLocation.fromNamespaceAndPath(MorePlanets.MOD_ID,spore?"infected_gas":"infected_purlonite"));
            entity.hurt(new DamageSource(entity.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(key)),1);
            if (spore&&entity instanceof Player player) player.causeFoodExhaustion(.025F*(amplifier+1));
        }
        return true;
    }
}
