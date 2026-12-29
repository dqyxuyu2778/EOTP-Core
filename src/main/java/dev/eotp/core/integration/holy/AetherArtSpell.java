package dev.eotp.core.integration.holy;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.spells.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import java.util.List;
import java.util.Locale;

public final class AetherArtSpell extends AbstractSpell {
    public enum Art {
        NEPTUNE, VALKYRIE, PHOENIX;
        public String path() { return "aether_art_" + name().toLowerCase(Locale.ROOT); }
    }
    private final Art art;
    private final DefaultConfig defaults;
    public AetherArtSpell(Art art) {
        this.art=art;
        boolean channel=art==Art.PHOENIX;
        defaults=new DefaultConfig().setSchoolResource(VoidContent.AETHER_SCHOOL_ID)
                .setMinRarity(SpellRarity.EPIC).setMaxLevel(5).setCooldownSeconds(channel?24:14).build();
        baseManaCost=channel?8:40;
        manaCostPerLevel=channel?2:10;
        baseSpellPower=channel?5:7;
        spellPowerPerLevel=1;
        castTime=channel?112:0;
    }
    @Override public ResourceLocation getSpellResource() { return EOTPCore.id(art.path()); }
    @Override public DefaultConfig getDefaultConfig() { return defaults; }
    @Override public CastType getCastType() { return art==Art.PHOENIX?CastType.CONTINUOUS:CastType.INSTANT; }
    @Override public List<MutableComponent> getUniqueInfo(int rank, LivingEntity caster) {
        var power=Component.translatable("ui.irons_spellbooks.damage", String.format(Locale.ROOT,"%.1f",getSpellPower(rank,caster)));
        return art==Art.PHOENIX?List.of(power):List.of(power,Component.translatable("ui.eotp_core."+art.path()+".count",rank));
    }
    private record Channel(AetherArtEntity effect) implements ICastData {
        public void reset() { if(!effect.released()) effect.discard(); }
    }
    @Override public void onServerPreCast(Level world,int rank,LivingEntity caster,MagicData magic) {
        super.onServerPreCast(world,rank,caster,magic);
        if(art==Art.PHOENIX && world instanceof ServerLevel server)
            magic.setAdditionalCastData(new Channel(AetherArtEntity.spawn(server,caster,art,rank,getSpellPower(rank,caster))));
    }
    @Override public void onCast(Level world,int rank,LivingEntity caster,CastSource source,MagicData magic) {
        if(!(world instanceof ServerLevel server)) return;
        if(art==Art.PHOENIX) {
            if(source==CastSource.COMMAND && !(magic.getAdditionalCastData() instanceof Channel)) {
                AetherArtEntity.spawn(server,caster,art,rank,getSpellPower(rank,caster)).commandCast=true;
            } else if(magic.getAdditionalCastData() instanceof Channel channel) channel.effect.sustain();
        } else {
            AetherArtEntity.spawn(server,caster,art,rank,getSpellPower(rank,caster));
            super.onCast(world,rank,caster,source,magic);
        }
    }
    @Override public void onServerCastComplete(Level world,int rank,LivingEntity caster,MagicData magic,boolean cancelled) {
        if(art==Art.PHOENIX && magic.getAdditionalCastData() instanceof Channel channel)
            channel.effect.finish();
        super.onServerCastComplete(world,rank,caster,magic,cancelled);
    }
}

