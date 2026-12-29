package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.api.util.Utils;
import io.redspace.ironsspellbooks.capabilities.magic.TargetEntityCastData;
import io.redspace.ironsspellbooks.network.casting.CancelCastPacket;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Native Iron continuous channel. Only a paid, completed channel may release the detached strike. */
public final class AbyssStarfallSpell extends AbstractSpell {
    public static final ResourceLocation ID=EOTPCore.id("abyss_starfall");
    private final DefaultConfig config=new DefaultConfig().setSchoolResource(EOTPCore.id("void"))
            .setMinRarity(SpellRarity.COMMON).setMaxLevel(StarfallTiming.LEVELS)
            .setCooldownSeconds(StarfallTiming.COOLDOWN).build();

    private static final class Lock extends TargetEntityCastData {
        final ResourceKey<Level> space;
        final float heading;
        int paidRank;
        Lock(ServerPlayer owner,LivingEntity chosen) {
            super(chosen);
            space=owner.level().dimension();
            heading=owner.getYRot();
        }
        LivingEntity resolve(ServerLevel world, ServerPlayer owner) {
            if(world.dimension()!=space || owner.level()!=world || !owner.isAlive() || owner.isSpectator()) return null;
            LivingEntity victim=getTarget(world);
            return enemy(owner,victim)?victim:null;
        }
    }
    public AbyssStarfallSpell() {
        castTime=StarfallTiming.CHANNEL;
        baseManaCost=StarfallTiming.MANA;
        manaCostPerLevel=0;
        baseSpellPower=spellPowerPerLevel=StarfallTiming.DAMAGE_PER_LEVEL;
    }
    @Override public ResourceLocation getSpellResource() {return ID;}
    @Override public DefaultConfig getDefaultConfig() {return config;}
    @Override public CastType getCastType() {return CastType.CONTINUOUS;}
    @Override public SchoolType getSchoolType() {return VoidContent.SCHOOL.get();}
    @Override public int getEffectiveCastTime(int rank,LivingEntity owner) {return StarfallTiming.CHANNEL;}
    @Override public Optional<SoundEvent> getCastStartSound() {return Optional.empty();}
    @Override public Optional<SoundEvent> getCastFinishSound() {return Optional.empty();}
    @Override public List<MutableComponent> getUniqueInfo(int rank,LivingEntity caster) {
        return List.of(Component.translatable("ui.eotp_core.abyss_starfall.pulse",
                Utils.stringTruncation(getSpellPower(rank,caster),1)),Component.translatable("ui.eotp_core.abyss_starfall.field"));
    }

    static boolean enemy(ServerPlayer owner, LivingEntity entity) {
        return entity instanceof Enemy && !(entity instanceof Player) && !entity.isRemoved()
                && entity.isAttackable() && TrinityImpact.canHit(owner,entity);
    }
    @Override public boolean checkPreCastConditions(Level level,int rank,LivingEntity caster,MagicData magic) {
        if(!(caster instanceof ServerPlayer player) || !(level instanceof ServerLevel server)
                || !player.isAlive() || player.isSpectator()) return false;
        if (!Utils.preCastTargetHelper(server,player,magic,this,StarfallTiming.RANGE,.15f,true,
                entity -> enemy(player,entity))) return false;
        // Keep the UUID selected by Iron (including multipart targets). Never re-roll a target mid-channel.
        if (!(magic.getAdditionalCastData() instanceof TargetEntityCastData selected)) return false;
        var target=selected.getTarget(server);
        if(!enemy(player,target)) return false;
        magic.setAdditionalCastData(new Lock(player,target));
        return true;
    }
    @Override public void onServerCastTick(Level level,int rank,LivingEntity caster,MagicData magic) {
        if (level instanceof ServerLevel server && caster instanceof ServerPlayer player
                && (!(magic.getAdditionalCastData() instanceof Lock lock) || lock.resolve(server,player)==null))
            CancelCastPacket.cancelCast(player,true);
    }
    @Override public void onCast(Level level,int rank,LivingEntity caster,CastSource source,MagicData magic) {
        // Iron calls this at each mana payment. Only the final pulse arms the impact.
        if (magic.getCastDurationRemaining()==0 && magic.getAdditionalCastData() instanceof Lock lock)
            lock.paidRank=rank;
        super.onCast(level,rank,caster,source,magic);
    }
    @Override public void onServerCastComplete(Level level,int rank,LivingEntity caster,MagicData magic,boolean cancelled) {
        try {
            if(level instanceof ServerLevel server && caster instanceof ServerPlayer owner
                    && magic.getAdditionalCastData() instanceof Lock lock) {
                LivingEntity target=lock.resolve(server,owner);
                // The low-mana path may call onServerCastComplete with cancelled=false and time still left.
                if (StarfallTiming.released(cancelled,magic.getCastDurationRemaining(),target!=null,lock.paidRank>0)) {
                    float power=getSpellPower(lock.paidRank,owner);
                    lock.paidRank=0;
                    StarfallImpact.strike(server,owner,target.position(),lock.heading,power);
                }
            }
        } finally { super.onServerCastComplete(level,rank,caster,magic,cancelled); }
    }
}
