package dev.eotp.core.integration.holy;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.voidschool.FuriosoContent;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;

import java.util.List;

public final class GemCutSpell extends AbstractSpell {
    public static final ResourceLocation ID = EOTPCore.id("tourmaline_triple_cut");
    private final DefaultConfig config = new DefaultConfig().setSchoolResource(VoidContent.AETHER_SCHOOL_ID)
            .setMinRarity(SpellRarity.RARE).setMaxLevel(5).setCooldownSeconds(8).build();

    public GemCutSpell() {
        baseManaCost = 30;
        manaCostPerLevel = 5;
        baseSpellPower = 4;
        spellPowerPerLevel = 1;
        castTime = 0;
    }

    @Override public ResourceLocation getSpellResource() { return ID; }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public List<MutableComponent> getUniqueInfo(int level, LivingEntity caster) {
        return List.of(Component.translatable("ui.eotp_core.tourmaline_triple_cut.damage",
                Utils.stringTruncation(getSpellPower(level, caster), 1)));
    }

    @Override public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magic) {
        if (level instanceof ServerLevel server) {
            var arc = new GemCutEntity(FuriosoContent.GEM_CUT.get(), server);
            arc.begin(caster, getSpellPower(spellLevel, caster));
            server.addFreshEntity(arc);
        }
        super.onCast(level, spellLevel, caster, source, magic);
    }
}
