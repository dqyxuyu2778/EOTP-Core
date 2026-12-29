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
import net.minecraft.world.item.ItemStack;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
@Mixin(value=SourceContainerItemStrategy.class,remap=false)
abstract class JarItemMixin {
    @Shadow private int getSource(ItemStack jar){throw new AssertionError();}
    @Inject(method="getContainedStack",at=@At("HEAD"),cancellable=true)
    private void eotp$contents(ItemStack item,CallbackInfoReturnable<GenericStack> ci){
        if (!item.is(BlockRegistry.SOURCE_JAR.get().asItem())) return;
        for (SpecialSource kind : SpecialSource.all()) {
            long stored = item.getOrDefault(kind.amountComponent(), 0L);
            if (stored > 0) {
                ci.setReturnValue(new GenericStack(AuroraKeys.key(kind), stored));
                return;
            }
        }
    }
    @Unique private void eotp$move(SourceContainerItemStrategy.Context ctx,SourceKey key,long amount,Actionable mode,boolean insert,CallbackInfoReturnable<Long> ci){
        ItemStack item = ctx.getStack();
        SpecialSource requested = AuroraKeys.kind(key);
        for (SpecialSource kind : SpecialSource.all()) {
            if (kind != requested && item.getOrDefault(kind.amountComponent(), 0L) > 0) {
                ci.setReturnValue(0L);
                return;
            }
        }
        if (requested == null) return;
        var component = requested.amountComponent();
        long stored = item.getOrDefault(component, 0L);
        long n = 0;
        if (item.is(BlockRegistry.SOURCE_JAR.get().asItem()) && getSource(item) == 0)
            n = Math.clamp(amount, 0L, insert ? 10000 - stored : stored);
        if (n > 0 && !mode.isSimulate()) {
            ItemStack result = item.copyWithCount(1);
            long left = stored + (insert ? n : -n);
            if (left == 0) result.remove(component); else result.set(component, left);
            item.shrink(1);ctx.addOverflow(result);
        }
        ci.setReturnValue(n);
    }
    @Inject(method="insert(Lgripe/_90/arseng/me/strategy/SourceContainerItemStrategy$Context;Lgripe/_90/arseng/me/key/SourceKey;JLappeng/api/config/Actionable;)J",at=@At("HEAD"),cancellable=true)
    private void eotp$fill(SourceContainerItemStrategy.Context ctx,SourceKey key,long amount,Actionable mode,CallbackInfoReturnable<Long> ci){eotp$move(ctx,key,amount,mode,true,ci);}
    @Inject(method="extract(Lgripe/_90/arseng/me/strategy/SourceContainerItemStrategy$Context;Lgripe/_90/arseng/me/key/SourceKey;JLappeng/api/config/Actionable;)J",at=@At("HEAD"),cancellable=true)
    private void eotp$empty(SourceContainerItemStrategy.Context ctx,SourceKey key,long amount,Actionable mode,CallbackInfoReturnable<Long> ci){eotp$move(ctx,key,amount,mode,false,ci);}
}
