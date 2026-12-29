package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import io.redspace.ironsspellbooks.api.spells.*;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import java.util.List;
import java.util.Optional;

/** Iron owns cast start, duration, synchronization and cancellation; loaded scrolls own each shot. */
public final class VoidRingSpell extends AbstractSpell {
    public static final ResourceLocation ID=EOTPCore.id("void_ring");
    private final DefaultConfig defaults=new DefaultConfig().setMinRarity(SpellRarity.EPIC)
            .setSchoolResource(EOTPCore.id("void")).setMaxLevel(1).setCooldownSeconds(0).build();
    public VoidRingSpell(){baseManaCost=0;manaCostPerLevel=0;castTime=72000;baseSpellPower=1;spellPowerPerLevel=0;}
    @Override public ResourceLocation getSpellResource(){return ID;}
    @Override public DefaultConfig getDefaultConfig(){return defaults;}
    @Override public CastType getCastType(){return CastType.CONTINUOUS;}
    @Override public SchoolType getSchoolType(){return VoidContent.SCHOOL.get();}
    @Override public boolean allowCrafting(){return false;}
    @Override public boolean allowLooting(){return false;}
    @Override public Optional<SoundEvent> getCastStartSound(){return Optional.empty();}
    @Override public Optional<SoundEvent> getCastFinishSound(){return Optional.empty();}
    @Override public boolean checkPreCastConditions(Level level,int spellLevel,LivingEntity entity,MagicData magic){
        boolean ready=entity instanceof ServerPlayer player&&player.isAlive()&&!player.isSpectator()
                &&player.containerMenu==player.inventoryMenu&&VoidRingCasting.loaded(VoidRingCasting.equipped(player));
        if(!ready&&entity instanceof ServerPlayer player)
            player.displayClientMessage(Component.translatable("ui.eotp_core.void_ring_requires_scrolls").withStyle(ChatFormatting.RED),true);
        return ready;
    }
    @Override public void onServerPreCast(Level level,int spellLevel,LivingEntity entity,MagicData magic){
        if(entity instanceof ServerPlayer player)VoidRingCasting.begin(player,magic);
        super.onServerPreCast(level,spellLevel,entity,magic);
    }
    @Override public void onServerCastTick(Level level,int spellLevel,LivingEntity entity,MagicData magic){
        if(entity instanceof ServerPlayer player&&magic!=null)VoidRingCasting.tick(player,magic);
    }
    // Native CONTINUOUS invokes onCast every 10 ticks. Shots use the per-tick hook to preserve 2-tick cadence.
    // This parent adds no mana charge or projectile; each child uses native castSpell and its own scroll level.
    @Override public void onCast(Level level,int spellLevel,LivingEntity entity,CastSource source,MagicData magic){}
    @Override public List<MutableComponent> getUniqueInfo(int spellLevel,LivingEntity caster){
        return List.of(Component.translatable("ui.eotp_core.void_ring_channel"));
    }
}
