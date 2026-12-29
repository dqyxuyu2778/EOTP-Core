package dev.eotp.core.optical.mixin.link;

import com.mojang.serialization.MapCodec;
import dev.eotp.core.optical.focus.FocusAttributes;
import dev.eotp.core.optical.focus.FocusCodecs;
import java.util.List;
import net.lpcamors.optical.recipes.FocusingRecipeParams;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = FocusingRecipeParams.class, remap = false)
public abstract class FocusParamsMixin implements FocusAttributes {
    @Shadow public static MapCodec<FocusingRecipeParams> CODEC;
    @Shadow public static StreamCodec<RegistryFriendlyByteBuf, FocusingRecipeParams> STREAM_CODEC;
    @Unique private List<String> eotp$requiredAttributes = List.of();

    @Override public List<String> eotp$attributes() { return eotp$requiredAttributes; }
    @Override public void eotp$attributes(List<String> ids) { eotp$requiredAttributes = List.copyOf(ids); }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void eotp$attachCodecs(CallbackInfo ci) {
        CODEC = FocusCodecs.json(CODEC);
        STREAM_CODEC = FocusCodecs.network(STREAM_CODEC);
    }
}
