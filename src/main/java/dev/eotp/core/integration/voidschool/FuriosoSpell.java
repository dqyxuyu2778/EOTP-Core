package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.capabilities.magic.RecastInstance;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;

public final class FuriosoSpell extends AbstractSpell {
    public static final ResourceLocation ID = EOTPCore.id("furioso_replica");
    private static final int RECAST_WINDOW = 20 * 30;
    private final DefaultConfig config = new DefaultConfig().setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(EOTPCore.id("void")).setMaxLevel(1).setCooldownSeconds(20).build();

    public FuriosoSpell() {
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
    @Override public int getRecastCount(int level, LivingEntity caster) { return 9; }
    @Override public boolean allowCrafting() { return false; }
    @Override public boolean allowLooting() { return false; }
    @Override public Optional<SoundEvent> getCastFinishSound() { return Optional.empty(); }
    @Override public ICastDataSerializable getEmptyCastData() { return new Round(); }

    /** Thunder Step stores its per-caster state on the Iron recast instance as well. */
    private static final class Round implements ICastDataSerializable {
        private int permutation;
        private UUID target = new UUID(0, 0);

        private Round() {}
        private Round(ServerPlayer player, LivingEntity target) {
            this.permutation = player.getRandom().nextInt(FuriosoStages.PERMUTATIONS);
            this.target = target.getUUID();
        }

        @Override public void reset() {}
        @Override public void writeToBuffer(FriendlyByteBuf buf) { buf.writeVarInt(permutation); buf.writeUUID(target); }
        @Override public void readFromBuffer(FriendlyByteBuf buf) { permutation = buf.readVarInt(); target = buf.readUUID(); }
        @Override public CompoundTag serializeNBT(HolderLookup.Provider provider) {
            var tag = new CompoundTag();
            tag.putInt("Order", permutation);
            tag.putUUID("Target", target);
            return tag;
        }
        @Override public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
            permutation = tag.getInt("Order");
            if (tag.hasUUID("Target")) target = tag.getUUID("Target");
        }
    }

    private boolean eligible(ServerPlayer player, LivingEntity target) {
        return target != null && !target.isPassenger() && FuriosoSequence.canStrike(player, target)
                && player.distanceToSqr(target) <= 144 && player.hasLineOfSight(target);
    }
    private LivingEntity target(ServerPlayer player, RecastInstance recast) {
        if (!player.isAlive() || player.isSpectator() || player.isPassenger()) return null;
        LivingEntity victim = null;
        if (recast != null && recast.getCastData() instanceof Round round
                && player.serverLevel().getEntity(round.target) instanceof LivingEntity locked && eligible(player, locked)) {
            victim = locked;
        }
        if (victim == null) victim = VoidRingCasting.findTarget(player);
        if (!eligible(player, victim)) return null;
        var selected = victim;
        var busy = player.level().getEntitiesOfClass(FuriosoSequence.class, player.getBoundingBox().inflate(28),
                s -> s.caster() == player || s.target() == player || s.target() == selected || s.caster() == selected);
        return busy.isEmpty() ? selected : null;
    }
    private RecastInstance active(MagicData magic) {
        var recasts = magic.getPlayerRecasts();
        return recasts.hasRecastForSpell(this) ? recasts.getRecastInstance(getSpellId()) : null;
    }
    @Override public boolean checkPreCastConditions(Level level, int spellLevel, LivingEntity caster, MagicData magic) {
        if (!(caster instanceof ServerPlayer player)) return level.isClientSide;
        if (target(player, active(magic)) != null) return true;
        player.displayClientMessage(Component.translatable("ui.eotp_core.furioso_target"), true);
        return false;
    }
    @Override public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magic) {
        if (!(level instanceof ServerLevel server) || !(caster instanceof ServerPlayer player)) return;
        var recast = active(magic);
        var victim = target(player, recast);
        if (victim == null) return;
        Round round;
        int step;
        if (recast == null) {
            round = new Round(player, victim);
            step = 0;
        } else {
            if (!(recast.getCastData() instanceof Round saved)) return;
            round = saved;
            step = 9 - recast.getRemainingRecasts();
        }
        int stage = FuriosoStages.weapon(round.permutation, step);
        var sequence = new FuriosoSequence(FuriosoContent.SEQUENCE.get(), server);
        sequence.begin(player, victim, getSpellPower(spellLevel, player), stage);
        if (!server.addFreshEntity(sequence)) return;
        round.target = victim.getUUID();
        if (recast == null) {
            magic.getPlayerRecasts().addRecast(new RecastInstance(getSpellId(), spellLevel, 9,
                    RECAST_WINDOW, source, round), magic);
        }
        server.playSound(null, sequence, FuriosoContent.STAGES.get(stage).get(), SoundSource.PLAYERS, 1, 1);
        super.onCast(level, spellLevel, caster, source, magic);
    }
}
