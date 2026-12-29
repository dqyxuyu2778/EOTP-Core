package dev.eotp.core.compat.aurora.ae;
import dev.eotp.core.compat.aurora.AuroraKeys;
import gripe._90.arseng.me.key.*;
import appeng.api.stacks.AEKey;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(value=SourceKeyType.class,remap=false)
abstract class SourceCodecMixin {
    @Inject(method="codec",at=@At("HEAD"),cancellable=true)
    private void eotp$codec(CallbackInfoReturnable<MapCodec<? extends AEKey>> ci) { ci.setReturnValue(AuroraKeys.CODEC); }
    @Inject(method="readFromPacket",at=@At("HEAD"),cancellable=true)
    private void eotp$read(RegistryFriendlyByteBuf buf,CallbackInfoReturnable<AEKey> ci) {
        int code = buf.readUnsignedByte();
        if (code == 0) { ci.setReturnValue(SourceKey.KEY); return; }
        var source = code == 255 ? dev.eotp.core.compat.aurora.SpecialSource.byId(buf.readResourceLocation())
                : dev.eotp.core.compat.aurora.SpecialSource.byState(code);
        if (source == null || source.custom() != (code == 255)) throw new IllegalArgumentException("Unknown source key " + code);
        ci.setReturnValue(AuroraKeys.key(source));
    }
}
