package dev.eotp.core.packaged.machines.mixin;

import dev.eotp.core.packaged.machines.ShakerQuality;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import thelm.packagedauto.api.IPackagePattern;
import thelm.packagedauto.block.entity.PackagerBlockEntity;
import java.util.List;

/** Does not alter any existing recipe family, including the original AoA integration. */
@Mixin(value=PackagerBlockEntity.class,remap=false)
public abstract class ShakerPackagerMixin {
    @Shadow public IPackagePattern currentPattern;
    @Shadow public List<IPackagePattern> patternList;
    @Shadow public boolean disjoint;
    @Shadow public boolean lockPattern;
    @Unique private PackagerBlockEntity eotp$self(){return (PackagerBlockEntity)(Object)this;}
    @Unique private List<ItemStack> eotp$inputs(){return eotp$self().getItemHandler().getStacks().subList(0,9);}
    @Inject(method="getPattern",at=@At("TAIL"))
    private void eotp$find(CallbackInfo ci){
        // Preserve the native lock, redstone gate, and priority of already-matched recipes.
        if(currentPattern!=null||eotp$self().powered||lockPattern)return;
        for(var pattern:patternList)if(ShakerQuality.applies(pattern)&&ShakerQuality.plan(eotp$inputs(),pattern.getInputs(),disjoint)!=null){currentPattern=pattern;return;}
    }
    @Inject(method="isInputValid",at=@At("HEAD"),cancellable=true)
    private void eotp$valid(CallbackInfoReturnable<Boolean> cir){
        if(ShakerQuality.applies(currentPattern))cir.setReturnValue(ShakerQuality.plan(eotp$inputs(),currentPattern.getInputs(),disjoint&&!lockPattern)!=null);
    }
    @Inject(method="finishProcess",at=@At("HEAD"),cancellable=true)
    private void eotp$consume(CallbackInfo ci){
        if(!ShakerQuality.applies(currentPattern))return;
        ci.cancel();var self=eotp$self();var inputs=eotp$inputs();
        var plan=ShakerQuality.plan(inputs,currentPattern.getInputs(),disjoint&&!lockPattern);
        var wanted=currentPattern.getOutput();var output=self.getItemHandler().getStackInSlot(9);
        if(plan==null||(!output.isEmpty()&&(!ItemStack.isSameItemSameComponents(output,wanted)||output.getCount()+wanted.getCount()>output.getMaxStackSize()))){self.endProcess();return;}
        self.getItemHandler().setStackInSlot(9,wanted.copyWithCount(output.getCount()+wanted.getCount()));
        for(int i=0;i<plan.length;i++)if(plan[i]>0){var stack=inputs.get(i).copy();stack.shrink(plan[i]);self.getItemHandler().setStackInSlot(i,stack);}
        self.setChanged();
    }
}
