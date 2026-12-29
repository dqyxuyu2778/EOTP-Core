package dev.eotp.core.client.skilltree.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RegisterKeyMappingsEvent.class, remap = false)
abstract class KeysMixin {
    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private void eotp$replacePanelBindings(KeyMapping mapping, CallbackInfo callback) {
        switch (mapping.getName()) {
            case "key.aoa3.adventGui", "jitl.key.stats", "key.apotheosis.open_world_tier_select" -> {
                mapping.setKeyModifierAndCode(KeyModifier.NONE, InputConstants.UNKNOWN);
                callback.cancel();
            }
        }
    }
}
