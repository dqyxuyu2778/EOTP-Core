package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.CastSource;
import io.redspace.ironsspellbooks.api.spells.CastType;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.api.spells.SpellRarity;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.Optional;

public final class RuneTwinSpell extends AbstractSpell {
    public static final ResourceLocation ID = EOTPCore.id("void_rune_twin_blades");
    private final DefaultConfig config = new DefaultConfig().setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(EOTPCore.id("void")).setMaxLevel(1).setCooldownSeconds(18).build();

    public RuneTwinSpell() {
        baseManaCost = 60;
        manaCostPerLevel = 0;
        baseSpellPower = 4;
        spellPowerPerLevel = 0;
        castTime = 0;
    }

    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public SchoolType getSchoolType() { return VoidContent.SCHOOL.get(); }
    @Override public CastType getCastType() { return CastType.INSTANT; }

    @Override public Optional<SoundEvent> getCastStartSound() { return Optional.empty(); }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.empty(); }

    private LivingEntity target(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) return null;
        LivingEntity victim = VoidRingCasting.findTarget(player);
        if (victim == null || !FuriosoSequence.canStrike(player, victim) || victim.isPassenger()
                || player.distanceToSqr(victim) > 144 || !player.hasLineOfSight(victim)) return null;
        var area = player.getBoundingBox().inflate(30);
        var level = player.serverLevel();
        if (!level.getEntitiesOfClass(RuneTwinSequence.class, area, s ->
                s.caster() == player || s.target() == player || s.caster() == victim || s.target() == victim).isEmpty()) return null;
        if (!level.getEntitiesOfClass(FuriosoSequence.class, area, s ->
                s.caster() == player || s.target() == player || s.caster() == victim || s.target() == victim).isEmpty()) return null;
        return victim;
    }

    @Override public boolean checkPreCastConditions(Level level, int rank, LivingEntity caster, MagicData magic) {
        if (!(caster instanceof ServerPlayer player)) return level.isClientSide;
        if (target(player) != null) return true;
        player.displayClientMessage(Component.translatable("ui.eotp_core.void_rune_twin_target"), true);
        return false;
    }

    @Override public void onCast(Level level, int rank, LivingEntity caster, CastSource source, MagicData magic) {
        if (!(level instanceof ServerLevel server) || !(caster instanceof ServerPlayer player)) return;
        LivingEntity victim = target(player);
        if (victim == null) return;
        RuneTwinSequence sequence = new RuneTwinSequence(FuriosoContent.RUNE_TWIN_SEQUENCE.get(), server);
        sequence.begin(player, victim, getSpellPower(rank, player));
        if (server.addFreshEntity(sequence)) super.onCast(level, rank, caster, source, magic);
    }
}
