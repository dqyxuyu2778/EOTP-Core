package dev.eotp.core.compat;

import dev.eotp.core.EOTPCore;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** Uses the native pack filter to leave minecraft:empty to vanilla registration. */
public final class JitlLootCompatibility {
    private JitlLootCompatibility() {}

    public static void addPacks(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA && ModList.get().isLoaded("jitl")) {
            event.addPackFinders(EOTPCore.id("resourcepacks/jitl_empty_fix"),
                    PackType.SERVER_DATA, Component.literal("EOTP JITL empty loot table fix"),
                    PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }
}