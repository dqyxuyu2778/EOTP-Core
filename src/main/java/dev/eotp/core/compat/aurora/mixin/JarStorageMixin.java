package dev.eotp.core.compat.aurora.mixin;

import com.hollingsworth.arsnouveau.common.block.tile.SourceJarTile;
import com.hollingsworth.arsnouveau.common.capability.SourceStorage;
import dev.eotp.core.compat.aurora.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import java.util.List;

@Mixin(value=SourceJarTile.class,remap=false)
abstract class JarStorageMixin {
    @Inject(method="createDefaultStorage",at=@At("HEAD"),cancellable=true)
    private void eotp$storage(CallbackInfoReturnable<SourceStorage> ci) {
        SourceJarTile jar=(SourceJarTile)(Object)this;
        if(jar.getClass()==SourceJarTile.class) ci.setReturnValue(new AuroraTank(jar,false));
    }
    @ModifyExpressionValue(method="updateBlock",at=@At(value="INVOKE",target="Lcom/hollingsworth/arsnouveau/common/block/tile/SourceJarTile;getSource()I"))
    private int eotp$fill(int ordinary) {
        return ((SourceJarTile)(Object)this).getSourceStorage() instanceof AuroraTank t ? ordinary+t.specialAmount():ordinary;
    }
    @WrapOperation(method="updateBlock",at=@At(value="INVOKE",target="Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
    private boolean eotp$model(Level level, BlockPos pos, BlockState state, int flags, Operation<Boolean> original) {
        var jar = (SourceJarTile)(Object)this;
        if (state.hasProperty(AuroraLink.AURORA) && jar.getSourceStorage() instanceof AuroraTank tank) {
            var kind = tank.kind();
            state = state.setValue(AuroraLink.AURORA, kind == null ? 0 : kind.jarState);
            // Ars has already notified listeners and marked the tile dirty. Only the model
            // update can be skipped, and only when both fill stage and source type match.
            if (jar.getBlockState() == state) return false;
        }
        return original.call(level, pos, state, flags);
    }
    @Inject(method="getTooltip",at=@At("HEAD"),cancellable=true)
    private void eotp$tooltip(List<Component> lines,CallbackInfo ci) {
        if(((SourceJarTile)(Object)this).getSourceStorage() instanceof AuroraTank t && t.specialAmount()>0) {
            lines.add(Component.translatable(t.kind().translationKey()));
            lines.add(Component.translatable("ars_nouveau.source_jar.fullness",100*t.specialAmount()/t.physicalCapacity()));
            ci.cancel();
        }
    }
}
