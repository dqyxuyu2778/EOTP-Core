package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

/** One native instant cast. Iron owns mana, scroll consumption and cooldown, including MMCR command casts. */
public final class NebulaFlareSpell extends AbstractSpell {
    public static final ResourceLocation ID = EOTPCore.id("nebula_flare");
    private final DefaultConfig defaults = new DefaultConfig().setSchoolResource(EOTPCore.id("void"))
            .setMinRarity(SpellRarity.RARE).setMaxLevel(5).setCooldownSeconds(2).build();

    public NebulaFlareSpell() {
        baseManaCost = 20;
        manaCostPerLevel = 5;
        baseSpellPower = 8;
        spellPowerPerLevel = 2;
        castTime = 0;
    }

    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public DefaultConfig getDefaultConfig() { return defaults; }
    @Override public CastType getCastType() { return CastType.INSTANT; }

    @Override public List<MutableComponent> getUniqueInfo(int rank, LivingEntity caster) {
        var power = getSpellPower(rank, caster);
        return List.of(Component.translatable("ui.eotp_core.nebula_flare.damage",
                Utils.stringTruncation(power, 1), Utils.stringTruncation(NebulaFlareFlight.power(power, 1), 1)));
    }

    @Override public boolean checkPreCastConditions(Level level, int rank, LivingEntity caster, MagicData magic) {
        if (!super.checkPreCastConditions(level, rank, caster, magic)) return false;
        // Optional, native, occlusion-aware lock. A clear shot into empty space is always valid.
        if (level instanceof ServerLevel server && magic != null
                && !Utils.preCastTargetHelper(server, caster, magic, this, 32, 1.25f, false,
                    victim -> NebulaFlareProjectile.validEnemy(caster, victim))
                && magic.getAdditionalCastData() instanceof TargetEntityCastData) magic.setAdditionalCastData(null);
        return true;
    }

    @Override public void onCast(Level level, int rank, LivingEntity caster, CastSource source, MagicData magic) {
        if (level instanceof ServerLevel server) {
            LivingEntity target = null;
            if (magic != null && magic.getAdditionalCastData() instanceof TargetEntityCastData chosen)
                target = chosen.getTarget(server);
            var projectile = new NebulaFlareProjectile(VoidContent.NEBULA_FLARE.get(), server);
            projectile.launch(server, caster, source, getSpellPower(rank, caster), target);
            server.addFreshEntity(projectile);
        }
        super.onCast(level, rank, caster, source, magic);
    }
}
