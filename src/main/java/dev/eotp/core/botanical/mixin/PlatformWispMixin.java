package dev.eotp.core.botanical.mixin;

import dev.eotp.core.botanical.PlateTint;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import velrondevs.botania.network.EffectType;

/** Only adjust the RGB local in the vanilla white-wisp loop, retaining the source timing and positions. */
@Mixin(targets = "velrondevs.botania.network.clientbound.BotaniaEffectPacket$Handler$1", remap = false)
abstract class PlatformWispMixin {
    @Shadow @Final private EffectType val$type;
    @Shadow @Final private double val$x, val$y, val$z;
    @Shadow @Final private int[] val$args;
    @ModifyVariable(method = "run", at = @At("STORE"), ordinal = 0)
    private float[] eotp$wisp(float[] rgb) {
        if (val$type == EffectType.TERRA_PLATE && rgb.length == 3) {
            var world = Minecraft.getInstance().level;
            if (world != null && world.getBlockEntity(BlockPos.containing(val$x,val$y,val$z)) instanceof PlateTint tint
                    && tint.eotp$start() >= 0)
                PlateTint.blend(rgb, tint.eotp$start(), tint.eotp$end(), Float.intBitsToFloat(val$args[0]));
        }
        return rgb;
    }
}
