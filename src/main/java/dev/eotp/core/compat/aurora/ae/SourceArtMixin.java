package dev.eotp.core.compat.aurora.ae;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.AuroraKeys;
import gripe._90.arseng.client.SourceRenderer;
import gripe._90.arseng.me.key.SourceKey;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.network.chat.Component;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(value=SourceRenderer.class,remap=false)
abstract class SourceArtMixin {
    @Unique private static final java.util.Map<ResourceLocation, Material> EOTP_SPRITES = new java.util.concurrent.ConcurrentHashMap<>();
    @ModifyExpressionValue(method={"drawInGui","drawOnBlockFace"},at=@At(value="FIELD",target="Lgripe/_90/arseng/client/SourceRenderer;SOURCE:Lnet/minecraft/client/resources/model/Material;"),require=2)
    private Material eotp$sprite(Material original,@Local(argsOnly=true) SourceKey key) {
        var kind = AuroraKeys.kind(key);
        return kind == null ? original : EOTP_SPRITES.computeIfAbsent(kind.icon(), id -> new Material(InventoryMenu.BLOCK_ATLAS, id));
    }
    @Inject(method="getDisplayName(Lgripe/_90/arseng/me/key/SourceKey;)Lnet/minecraft/network/chat/Component;",at=@At("HEAD"),cancellable=true)
    private void eotp$name(SourceKey key,CallbackInfoReturnable<Component> ci) { if(AuroraKeys.kind(key)!=null) ci.setReturnValue(key.getDisplayName()); }
}
