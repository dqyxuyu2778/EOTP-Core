package dev.eotp.core.compat.aurora.ae;
import dev.eotp.core.compat.aurora.AuroraKeys;
import gripe._90.arseng.me.key.SourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.RegistryFriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(value=SourceKey.class,remap=false)
abstract class SourceIdentityMixin {
    @Inject(method="getId",at=@At("HEAD"),cancellable=true)
    private void eotp$id(CallbackInfoReturnable<ResourceLocation> ci) {
        var kind = AuroraKeys.kind((SourceKey)(Object)this);
        if (kind != null) ci.setReturnValue(kind.id);
    }
    @Inject(method="computeDisplayName",at=@At("HEAD"),cancellable=true)
    private void eotp$name(CallbackInfoReturnable<Component> ci) {
        var kind = AuroraKeys.kind((SourceKey)(Object)this);
        if (kind != null) ci.setReturnValue(Component.translatable(kind.translationKey()));
    }
    @Inject(method="writeToPacket",at=@At("HEAD"))
    private void eotp$write(RegistryFriendlyByteBuf buf,CallbackInfo ci) {
        var kind = AuroraKeys.kind((SourceKey)(Object)this);
        if (kind!=null && kind.custom()) {
            buf.writeByte(255);
            buf.writeResourceLocation(kind.id);
        } else buf.writeByte(kind == null ? 0 : kind.jarState);
    }
    @Inject(method="toTag",at=@At("RETURN"))
    private void eotp$tag(net.minecraft.core.HolderLookup.Provider lookup, CallbackInfoReturnable<net.minecraft.nbt.CompoundTag> ci) {
        var type = AuroraKeys.kind((SourceKey)(Object)this);
        if (type == null) return;
        if (type.custom()) ci.getReturnValue().putString(AuroraKeys.SOURCE_TAG, type.id.toString());
        else ci.getReturnValue().putBoolean(type.legacyName(),true);
    }
}
