package dev.eotp.core.packaged.machines.mixin;

import appeng.api.stacks.*;
import com.github.ysbbbbbb.kaleidoscopetavern.init.ModDataComponents;
import dev.eotp.core.packaged.machines.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import thelm.packagedauto.api.IPackageRecipeInfo;
import thelm.packagedauto.integration.appeng.recipe.SimpleInput;
import java.util.*;

/** Native AE pattern inputs, extended only for this new shaker recipe type. */
@Mixin(value=SimpleInput.class,remap=false)
public abstract class ShakerAEInputMixin {
    @Shadow @Final private IPackageRecipeInfo recipe;
    @Shadow @Final private GenericStack[] template;
    @Unique private boolean eotp$isShaker(){return recipe instanceof MachinePackageInfo info && info.kind()==MachineKind.SHAKER;}
    @Inject(method="getPossibleInputs",at=@At("HEAD"),cancellable=true)
    private void eotp$qualities(CallbackInfoReturnable<GenericStack[]> cir){
        if(!eotp$isShaker() || !(template[0].what() instanceof AEItemKey key))return;
        var base=NativeMachineRecipes.withoutQuality(key.toStack());
        var choices=new LinkedHashMap<AEItemKey,GenericStack>();
        var canonical=AEItemKey.of(base);choices.put(canonical,new GenericStack(canonical,1));
        for(int quality=0;quality<=6;quality++){
            var stack=base.copy();stack.set(ModDataComponents.BREW_LEVEL.get(),quality);
            var candidate=AEItemKey.of(stack);choices.put(candidate,new GenericStack(candidate,1));
        }
        cir.setReturnValue(choices.values().toArray(GenericStack[]::new));
    }
    @Inject(method="isValid",at=@At("HEAD"),cancellable=true)
    private void eotp$acceptQuality(AEKey input,Level level,CallbackInfoReturnable<Boolean> cir){
        if(eotp$isShaker())cir.setReturnValue(input instanceof AEItemKey actual && template[0].what() instanceof AEItemKey wanted && ShakerQuality.same(actual.toStack(),wanted.toStack()));
    }
}
