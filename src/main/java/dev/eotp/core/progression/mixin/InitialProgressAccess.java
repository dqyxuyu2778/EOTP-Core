package dev.eotp.core.progression.mixin;

import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Finish a batch like loaded player data, without firing reward/announcement hooks. */
@Mixin(PlayerAdvancements.class)
public interface InitialProgressAccess {
    @Invoker("unregisterListeners")
    void eotp$stopListening(AdvancementHolder advancement);

    @Invoker("markForVisibilityUpdate")
    void eotp$updateRoot(AdvancementHolder advancement);

    @Accessor("progressChanged")
    Set<AdvancementHolder> eotp$changedProgress();
}
