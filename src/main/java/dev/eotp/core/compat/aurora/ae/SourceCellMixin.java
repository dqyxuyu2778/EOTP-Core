package dev.eotp.core.compat.aurora.ae;
import dev.eotp.core.compat.aurora.*;
import gripe._90.arseng.me.cell.*;
import net.minecraft.world.item.ItemStack;
import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.cells.ISaveProvider;
import appeng.api.upgrades.IUpgradeInventory;
import appeng.core.definitions.AEItems;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
@Mixin(value=SourceCellInventory.class,remap=false)
abstract class SourceCellMixin {
    @Shadow @Final private ItemStack stack;
    @Shadow private long sourceAmount;
    @Shadow public abstract long getMaxSource();
    @Shadow public abstract IUpgradeInventory getUpgrades();
    @Shadow private void saveChanges(){throw new AssertionError();}
    @Unique private long[] eotp$stored;
    @Unique private long eotp$totalSpecial;
    @Unique private void eotp$adjust(SpecialSource kind,long amount) {
        eotp$stored[kind.jarState] += amount;
        eotp$totalSpecial += amount;
        saveChanges();
    }
    @Inject(method="<init>",at=@At("RETURN"))
    private void eotp$load(ISourceCellItem cell,ItemStack item,ISaveProvider owner,CallbackInfo ci) {
        eotp$stored = new long[SpecialSource.typeCountIncludingOrdinary()];
        for (var type : SpecialSource.all()) {
            long amount = Math.max(0L,item.getOrDefault(type.amountComponent(),0L));
            eotp$stored[type.jarState] = amount;
            eotp$totalSpecial += amount;
        }
    }
    @ModifyExpressionValue(method="insert",at=@At(value="INVOKE",target="Lgripe/_90/arseng/me/cell/SourceCellInventory;getMaxSource()J"))
    private long eotp$freeForOrdinary(long capacity){return capacity-eotp$totalSpecial;}
    @ModifyExpressionValue(method={"getUsedBytes","getStatus"},at=@At(value="FIELD",target="Lgripe/_90/arseng/me/cell/SourceCellInventory;sourceAmount:J"))
    private long eotp$total(long ordinary){return ordinary+eotp$totalSpecial;}
    @Inject(method="insert",at=@At("HEAD"),cancellable=true)
    private void eotp$insert(AEKey key,long amount,Actionable mode,IActionSource src,CallbackInfoReturnable<Long> ci){
        var kind = AuroraKeys.kind(key);
        if (kind == null) return;
        if (amount <= 0) { ci.setReturnValue(0L); return; }
        long accepted=Math.min(amount,Math.max(0L,getMaxSource()-sourceAmount-eotp$totalSpecial));
        if (accepted>0 && !mode.isSimulate()) eotp$adjust(kind,accepted);
        ci.setReturnValue(accepted == amount || getUpgrades().isInstalled(AEItems.VOID_CARD) ? amount : accepted);
    }
    @Inject(method="extract",at=@At("HEAD"),cancellable=true)
    private void eotp$extract(AEKey key,long amount,Actionable mode,IActionSource src,CallbackInfoReturnable<Long> ci){
        var kind = AuroraKeys.kind(key);
        if (kind == null) return;
        long moved = Math.clamp(amount,0L,Math.min(eotp$stored[kind.jarState],Integer.MAX_VALUE));
        if (moved>0 && !mode.isSimulate()) eotp$adjust(kind,-moved);
        ci.setReturnValue(moved);
    }
    @Inject(method="persist",at=@At("TAIL"))
    private void eotp$persist(CallbackInfo ci){
        for (var type : SpecialSource.all()) eotp$writeAmount(type,eotp$stored[type.jarState]);
    }
    @Unique private void eotp$writeAmount(SpecialSource kind, long value) {
        var component = kind.amountComponent();
        Long previous = stack.get(component);
        if (value <= 0) {
            if (previous != null) stack.remove(component);
        } else if (previous == null || previous != value) {
            stack.set(component, value);
        }
    }
    @Inject(method="getAvailableStacks",at=@At("TAIL"))
    private void eotp$available(KeyCounter counter,CallbackInfo ci){
        for (var type : SpecialSource.all())
            if (eotp$stored[type.jarState]>0) counter.add(AuroraKeys.key(type),eotp$stored[type.jarState]);
    }
}
