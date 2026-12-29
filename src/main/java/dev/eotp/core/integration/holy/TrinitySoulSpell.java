package dev.eotp.core.integration.holy;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.voidschool.FuriosoContent;
import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

public final class TrinitySoulSpell extends AbstractSpell {
    private final DefaultConfig config = new DefaultConfig().setSchoolResource(VoidContent.AETHER_SCHOOL_ID)
            .setMinRarity(SpellRarity.RARE).setMaxLevel(5).setCooldownSeconds(6).build();

    public TrinitySoulSpell() {
        baseManaCost = 5;
        manaCostPerLevel = 1;
        baseSpellPower = 3;
        spellPowerPerLevel = 1;
        castTime = 40;
    }

    @Override public ResourceLocation getSpellResource() { return EOTPCore.id("trinity_soul"); }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public CastType getCastType() { return CastType.CONTINUOUS; }
    @Override public int getEffectiveCastTime(int level, LivingEntity caster) { return 40 * level; }

    @Override public void onServerCastTick(Level level, int rank, LivingEntity caster, MagicData magic) {
        if (!(level instanceof ServerLevel server)) return;
        // Iron decrements remaining time immediately before invoking this hook.
        int elapsed = magic.getCastDuration() - magic.getCastDurationRemaining() - 1;
        if (elapsed < 0 || elapsed >= magic.getCastDuration()) return;
        int rate = GreatTrinity.equipped(caster) ? 6 : 3;
        int shot = elapsed * rate / 20;
        if (elapsed != Math.ceilDiv(shot * 20, rate)) return;
        var orb = new SoulOrb(FuriosoContent.SOUL_ORB.get(), server);
        orb.launch(caster, getSpellPower(rank, caster), (shot & 1) != 0);
        if (rate == 6) orb.seek(GreatTrinity.target(caster));
        server.addFreshEntity(orb);
    }
}
