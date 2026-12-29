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
@Mixin(value=SourceStorageImportStrategy.class,remap=false)
abstract class ImportMixin {
    @Shadow @Final private BlockCapabilityCache<ISourceCap,Direction> cache;
    @Inject(method="transfer",at=@At("HEAD"),cancellable=true)
    private void eotp$import(StackTransferContext ctx,CallbackInfoReturnable<Boolean> ci) {
        if (!ctx.isKeyTypeEnabled(SourceKeyType.TYPE)) return; // let Ars Energistique return before a capability lookup
        if (!(cache.getCapability() instanceof SpecialSourcePort t)) return;
        var kind = t.kind();
        var key = AuroraKeys.key(kind);
        if(ctx.isInFilter(key) == ctx.isInverted()){ci.setReturnValue(false);return;}
        if (key == SourceKey.KEY) return;
        int unit=key.getType().getAmountPerOperation();
        int offered=t.extract(kind, (long)ctx.getOperationsRemaining()*unit,true);
        if (offered <= 0) { ci.setReturnValue(false); return; }
        long moved=StorageHelper.poweredInsert(ctx.getEnergySource(),ctx.getInternalStorage().getInventory(),key,offered,ctx.getActionSource());
        if (moved > 0) {
            int extracted = t.extract(kind, moved, false);
            ctx.reduceOperationsRemaining((moved+unit-1)/unit);
            if (extracted > 0 && cache.context() != null)
                kind.showTransfer(cache.level(), cache.pos(), cache.pos().relative(cache.context()));
        }
        ci.setReturnValue(moved>0);
    }
}
