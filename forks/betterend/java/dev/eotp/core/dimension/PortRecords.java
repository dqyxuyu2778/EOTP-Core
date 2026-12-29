package dev.eotp.core.dimension;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

final class PortRecords {
    static void register(IEventBus bus) {
        var sounds = ForkContent.<SoundEvent>create(Registries.SOUND_EVENT);
        for (String id : java.util.List.of(
                "betterend/record.ender_hollow",
                "betterend/record.endseeker",
                "betterend/record.eo_dracona",
                "betterend/record.grasping_at_stars",
                "betterend/record.moonlit_undercurrents",
                "betterend/record.strange_and_alien",
                "betternether/record.gloom_wisps",
                "betternether/record.gloom_woods",
                "betternether/record.gloomsculk")) {
            sounds.register(id, () -> SoundEvent.createVariableRangeEvent(ForkContent.id(id)));
        }
        sounds.register(bus);
    }
}
