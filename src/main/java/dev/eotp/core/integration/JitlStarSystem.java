package dev.eotp.core.integration;

import dev.eotp.core.EOTPCore;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.repository.*;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** Uses Stellaris' native star/planet resource codecs and existing JITL dimensions. */
public final class JitlStarSystem {
    private JitlStarSystem() {}
    public static void addPacks(AddPackFindersEvent event){
        if(ModList.get().isLoaded("jitl")&&ModList.get().isLoaded("stellaris"))
            event.addPackFinders(EOTPCore.id("resourcepacks/jitl_starmap"),event.getPackType(),
                    Component.literal("EOTP JITL blue star system"),PackSource.BUILT_IN,true,Pack.Position.TOP);
    }
}
