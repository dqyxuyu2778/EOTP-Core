package dev.eotp.core.client.skilltree;

import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import java.util.Locale;

enum TreeTab {
    SKILLS("aoa3"), KNOWLEDGE("jitl"), ASTRAL("astralsorcery"), THAUM("thaumaturge"), TIER("apotheosis");

    final String mod;
    TreeTab(String mod) { this.mod = mod; }
    boolean available() { return ModList.get().isLoaded(mod); }
    Component title() { return text(name().toLowerCase(Locale.ROOT)); }
    static Component text(String key, Object... args) { return Component.translatable("gui.eotp_core.skill_tree." + key, args); }
}
