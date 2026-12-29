package dev.eotp.core.compat.aurora.ae;
import dev.eotp.core.compat.aurora.*;
import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import gripe._90.arseng.me.strategy.*;
import gripe._90.arseng.me.key.*;
import appeng.api.behaviors.StackTransferContext;
import appeng.api.stacks.*;
import appeng.api.config.Actionable;
import appeng.api.storage.StorageHelper;
import appeng.api.networking.security.IActionSource;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(targets="gripe._90.arseng.me.strategy.SourceExternalStorageStrategy$Adaptor",remap=false)
abstract class ExternalMixin {
    @Shadow @Final private ISourceCap sourceTile;
    @Shadow @Final private Runnable injectOrExtractCallback;
    @Inject(method="insert",at=@At("HEAD"),cancellable=true)
    private void eotp$insert(AEKey key,long amount,Actionable mode,IActionSource src,CallbackInfoReturnable<Long> ci){
        var kind = AuroraKeys.kind(key);
        if (kind == null) return;
        long moved=sourceTile instanceof SpecialSourcePort t && t.acceptsExternalSpecial()?t.receive(kind, amount,mode.isSimulate()):0;
        if(moved>0&&!mode.isSimulate())injectOrExtractCallback.run();
        ci.setReturnValue(moved);
    }
    @Inject(method="extract",at=@At("HEAD"),cancellable=true)
    private void eotp$extract(AEKey key,long amount,Actionable mode,IActionSource src,CallbackInfoReturnable<Long> ci){
        var kind = AuroraKeys.kind(key);
        if (kind == null) return;
        long moved=sourceTile instanceof SpecialSourcePort t?t.extract(kind, amount,mode.isSimulate()):0;
        if(moved>0&&!mode.isSimulate())injectOrExtractCallback.run();
        ci.setReturnValue(moved);
    }
    @Inject(method="getAvailableStacks",at=@At("TAIL"))
    private void eotp$list(KeyCounter out,CallbackInfo ci){
        if (!(sourceTile instanceof SpecialSourcePort t)) return;
        t.forEachSpecial((kind, amount) -> out.add(AuroraKeys.key(kind), amount));
    }
}
