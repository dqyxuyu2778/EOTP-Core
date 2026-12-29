package dev.eotp.core.integration.holy;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.voidschool.FuriosoContent;
import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class TrinityConvergenceSpell extends AbstractSpell {
    public static final ResourceLocation ID = EOTPCore.id("trinity_convergence");
    static final int CHARGE_TICKS = 68;
    static final int EFFECT_TICKS = 204;
    private static final AnimationHolder POSE = new AnimationHolder(ID, true, true);
    private final DefaultConfig config = new DefaultConfig().setSchoolResource(VoidContent.AETHER_SCHOOL_ID)
            .setMinRarity(SpellRarity.LEGENDARY).setMaxLevel(5).setCooldownSeconds(45).build();
    private record Channel(TrinityConvergenceEntity effect) implements ICastData {
        @Override public void reset() { effect.cancelCharge(); }
    }

    public TrinityConvergenceSpell() {
        castTime = CHARGE_TICKS;
        baseManaCost = 6;
        manaCostPerLevel = 1;
        baseSpellPower = 9;
        spellPowerPerLevel = 2;
    }

    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public CastType getCastType() { return CastType.CONTINUOUS; }
    @Override public int getEffectiveCastTime(int rank, LivingEntity caster) { return CHARGE_TICKS; }
    @Override public AnimationHolder getCastStartAnimation() { return POSE; }
    @Override public AnimationHolder getCastFinishAnimation() { return AnimationHolder.none(); }

    private Channel start(ServerLevel server, int rank, LivingEntity caster, boolean autonomous) {
        var effect = new TrinityConvergenceEntity(FuriosoContent.CONVERGENCE.get(),server);
        effect.begin(caster,getSpellPower(rank,caster),autonomous);
        server.addFreshEntity(effect);
        return new Channel(effect);
    }

    @Override public void onServerPreCast(Level level,int rank,LivingEntity caster,MagicData data) {
        super.onServerPreCast(level,rank,caster,data);
        if (level instanceof ServerLevel server) data.setAdditionalCastData(start(server,rank,caster,false));
    }

    @Override public void onCast(Level level,int rank,LivingEntity caster,CastSource source,MagicData data) {
        if (source == CastSource.COMMAND && level instanceof ServerLevel server
                && !(data.getAdditionalCastData() instanceof Channel)) start(server,rank,caster,true);
        super.onCast(level,rank,caster,source,data);
    }

    @Override public void onServerCastComplete(Level level,int rank,LivingEntity caster,MagicData data,boolean cancelled) {
        if (data.getAdditionalCastData() instanceof Channel ch) {
            if (!cancelled && data.getCastDurationRemaining() <= 0) ch.effect().release();
            else ch.reset();
        }
        super.onServerCastComplete(level,rank,caster,data,cancelled);
    }
}
