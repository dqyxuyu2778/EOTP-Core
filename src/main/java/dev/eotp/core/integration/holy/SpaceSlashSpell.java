package dev.eotp.core.integration.holy;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.voidschool.FuriosoContent;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.spells.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import io.redspace.ironsspellbooks.api.util.AnimationHolder;
import io.redspace.ironsspellbooks.network.casting.CancelCastPacket;
import net.minecraft.server.level.ServerPlayer;
import java.util.Optional;

public final class SpaceSlashSpell extends AbstractSpell {
    public static final ResourceLocation ID = EOTPCore.id("space_slash");
    static final int DURATION = Math.ceilDiv(SpaceSlashTrack.FRAMES, 3);
    private static final AnimationHolder POSE = new AnimationHolder(ID, true, true);
    private record Channel(SpaceSlashEntity slash) implements ICastData {
        @Override public void reset() { slash.discard(); }
    }
    private final DefaultConfig config = new DefaultConfig().setSchoolResource(VoidContent.AETHER_SCHOOL_ID)
            .setMinRarity(SpellRarity.EPIC).setMaxLevel(5).setCooldownSeconds(24).build();

    public SpaceSlashSpell() {
        baseManaCost = 50;
        manaCostPerLevel = 5;
        baseSpellPower = 5;
        spellPowerPerLevel = 1;
        castTime = DURATION;
    }

    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public CastType getCastType() { return CastType.CONTINUOUS; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.empty(); }
    @Override public boolean checkPreCastConditions(Level level, int rank, LivingEntity caster, MagicData data) {
        return !caster.isPassenger() && level.getEntitiesOfClass(SpaceSlashEntity.class,
                caster.getBoundingBox().inflate(14), e -> e.caster() == caster).isEmpty();
    }
    @Override public int getEffectiveCastTime(int rank, LivingEntity caster) { return DURATION; }
    @Override public int getManaCost(int rank) {
        // Iron charges continuous spells once per ten ticks. Spread the old cost over the clip.
        return Math.max(1, Math.round(super.getManaCost(rank) / (float)Math.ceilDiv(DURATION, 10)));
    }
    @Override public AnimationHolder getCastStartAnimation() { return POSE; }
    @Override public AnimationHolder getCastFinishAnimation() { return AnimationHolder.none(); }

    private SpaceSlashEntity spawn(ServerLevel world, int rank, LivingEntity caster) {
        var slash = new SpaceSlashEntity(FuriosoContent.SPACE_SLASH.get(), world);
        slash.begin(caster, getSpellPower(rank, caster));
        world.addFreshEntity(slash);
        return slash;
    }
    @Override public void onServerPreCast(Level level, int rank, LivingEntity caster, MagicData data) {
        super.onServerPreCast(level, rank, caster, data);
        if (level instanceof ServerLevel server) data.setAdditionalCastData(new Channel(spawn(server, rank, caster)));
    }
    @Override public void onCast(Level level, int rank, LivingEntity caster, CastSource source, MagicData data) {
        // Direct command casts can bypass pre-cast. Ordinary channel pulses share the original entity.
        if (source == CastSource.COMMAND && level instanceof ServerLevel server
                && !(data.getAdditionalCastData() instanceof Channel) && checkPreCastConditions(level, rank, caster, data)) {
            spawn(server, rank, caster);
        }
        super.onCast(level, rank, caster, source, data);
    }
    @Override public void onServerCastTick(Level level, int rank, LivingEntity caster, MagicData data) {
        if (data.getAdditionalCastData() instanceof Channel channel && channel.slash().isRemoved()
                && data.getCastDurationRemaining() > 0 && caster instanceof ServerPlayer player) {
            CancelCastPacket.cancelCast(player, true);
        }
    }
    @Override public void onServerCastComplete(Level level, int rank, LivingEntity caster, MagicData data, boolean cancelled) {
        if (data.getAdditionalCastData() instanceof Channel channel) channel.reset();
        super.onServerCastComplete(level, rank, caster, data, cancelled);
    }
}
