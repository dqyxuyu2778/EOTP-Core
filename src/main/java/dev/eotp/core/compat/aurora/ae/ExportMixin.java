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
@Mixin(value=SourceStorageExportStrategy.class,remap=false)
abstract class ExportMixin {
    @Shadow @Final private BlockCapabilityCache<ISourceCap,Direction> cache;
    @Inject(method="transfer",at=@At("HEAD"),cancellable=true)
    private void eotp$transfer(StackTransferContext ctx,AEKey key,long amount,CallbackInfoReturnable<Long> ci) {
        var kind = AuroraKeys.kind(key);
        if (kind == null) return;
        long moved=0;
        if(cache.getCapability() instanceof SpecialSourcePort t && t.acceptsExternalSpecial()){
            int can=t.receive(kind, amount,true);
            if(can>0)moved=StorageHelper.poweredExtraction(ctx.getEnergySource(),ctx.getInternalStorage().getInventory(),key,can,ctx.getActionSource());
            long received = moved > 0 ? t.receive(kind, moved, false) : 0;
            if (received > 0 && cache.context() != null)
                kind.showTransfer(cache.level(), cache.pos().relative(cache.context()), cache.pos());
        }
        ci.setReturnValue(moved);
    }
    @Inject(method="push",at=@At("HEAD"),cancellable=true)
    private void eotp$push(AEKey key,long amount,Actionable mode,CallbackInfoReturnable<Long> ci){
        var kind = AuroraKeys.kind(key);
        if (kind == null) return;
        long moved = cache.getCapability() instanceof SpecialSourcePort t && t.acceptsExternalSpecial()
                ? t.receive(kind, amount, mode.isSimulate()) : 0;
        if (moved > 0 && !mode.isSimulate() && cache.context() != null)
            kind.showTransfer(cache.level(), cache.pos().relative(cache.context()), cache.pos());
        ci.setReturnValue(moved);
    }
}
