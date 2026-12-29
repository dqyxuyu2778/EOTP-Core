package dev.eotp.core.compat.avaritia.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import committee.nova.mods.avaritia.Res;
import committee.nova.mods.avaritia.client.shader.AvaritiaRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * InfinityArmorModel repeatedly requests the same three layers. Keep their identities
 * stable for Iris without holding vertex buffers, shaders or texture objects.
 * Glow and WingGlow use different blend states even for the same eye texture.
 */
@Mixin(value = AvaritiaRenderTypes.class, remap = false)
abstract class InfinityGlowMixin {
    @Unique private static volatile RenderType eotp$eyeAlpha;
    @Unique private static volatile RenderType eotp$eyeLight;
    @Unique private static volatile RenderType eotp$wingLight;

    @WrapMethod(method = "Glow(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;")
    private static RenderType eotp$eyeGlow(ResourceLocation texture, Operation<RenderType> original) {
        if (!Res.EYE_TEX.equals(texture)) return original.call(texture);
        RenderType value = eotp$eyeAlpha;
        if (value == null) eotp$eyeAlpha = value = original.call(texture);
        return value;
    }

    @WrapMethod(method = "WingGlow(Lnet/minecraft/resources/ResourceLocation;)Lnet/minecraft/client/renderer/RenderType;")
    private static RenderType eotp$wingGlow(ResourceLocation texture, Operation<RenderType> original) {
        if (Res.EYE_TEX.equals(texture)) {
            RenderType value = eotp$eyeLight;
            if (value == null) eotp$eyeLight = value = original.call(texture);
            return value;
        }
        if (Res.WING_GLOW_TEX.equals(texture)) {
            RenderType value = eotp$wingLight;
            if (value == null) eotp$wingLight = value = original.call(texture);
            return value;
        }
        return original.call(texture);
    }
}
