package dev.eotp.core.integration.holy;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.voidschool.FuriosoContent;
import io.redspace.ironsspellbooks.api.config.DefaultConfig;
import io.redspace.ironsspellbooks.api.magic.MagicData;
import dev.eotp.core.integration.voidschool.VoidContent;
import io.redspace.ironsspellbooks.api.spells.*;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.network.chat.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import java.util.List;

public final class TrinityMaterialSpell extends AbstractSpell {
    private final DefaultConfig config = new DefaultConfig().setSchoolResource(VoidContent.AETHER_SCHOOL_ID)
            .setMinRarity(SpellRarity.RARE).setMaxLevel(5).setCooldownSeconds(6).build();

    public TrinityMaterialSpell() {
        baseManaCost = 25;
        manaCostPerLevel = 5;
        baseSpellPower = 8;
        spellPowerPerLevel = 2;
        castTime = 0;
    }

    @Override public ResourceLocation getSpellResource() { return EOTPCore.id("trinity_material"); }
    @Override public DefaultConfig getDefaultConfig() { return config; }
    @Override public CastType getCastType() { return CastType.INSTANT; }
    @Override public List<MutableComponent> getUniqueInfo(int level, LivingEntity caster) {
        return List.of(Component.translatable("ui.eotp_core.pink_feather_missile.damage",
                Utils.stringTruncation(getSpellPower(level, caster), 1)));
    }

    @Override public void onCast(Level level, int spellLevel, LivingEntity caster, CastSource source, MagicData magic) {
        if (level instanceof ServerLevel server) {
            var flight = new MaterialSlash(FuriosoContent.MATERIAL_SLASH.get(), server);
            flight.launch(caster, getSpellPower(spellLevel, caster));
            server.addFreshEntity(flight);
        }
        super.onCast(level, spellLevel, caster, source, magic);
    }
}
