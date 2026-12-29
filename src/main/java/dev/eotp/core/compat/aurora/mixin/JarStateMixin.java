package dev.eotp.core.compat.aurora.mixin;
import com.hollingsworth.arsnouveau.common.block.SourceJar;
import dev.eotp.core.compat.aurora.AuroraLink;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
@Mixin(value=SourceJar.class,remap=false)
abstract class JarStateMixin {
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method="appendHoverText", at=@At(value="INVOKE",target="Lcom/hollingsworth/arsnouveau/common/items/data/BlockFillContents;get(Lnet/minecraft/world/item/ItemStack;)I"))
    private int eotp$itemFill(net.minecraft.world.item.ItemStack stack, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Integer> original) {
        var kind=dev.eotp.core.compat.aurora.SpecialSource.in(stack);
        return kind==null ? original.call(stack) : Math.clamp(stack.getOrDefault(kind.amountComponent(),0L),0,10000);
    }
    @Inject(method="appendHoverText",at=@At("TAIL"))
    private void eotp$itemKind(net.minecraft.world.item.ItemStack stack, net.minecraft.world.item.Item.TooltipContext context,
            java.util.List<net.minecraft.network.chat.Component> lines,net.minecraft.world.item.TooltipFlag flag,CallbackInfo ci) {
        var kind=dev.eotp.core.compat.aurora.SpecialSource.in(stack);
        if(kind!=null) lines.add(net.minecraft.network.chat.Component.translatable(kind.translationKey()));
    }

    @Inject(method="getAnalogOutputSignal",at=@At("HEAD"),cancellable=true)
    private void eotp$signal(BlockState state,net.minecraft.world.level.Level level,net.minecraft.core.BlockPos pos,CallbackInfoReturnable<Integer> ci) {
        if(level.getBlockEntity(pos) instanceof com.hollingsworth.arsnouveau.common.block.tile.SourceJarTile jar
                && jar.getSourceStorage() instanceof dev.eotp.core.compat.aurora.AuroraTank t && t.specialAmount()>0)
            ci.setReturnValue(1+(t.specialAmount()-1)/((t.physicalCapacity()-1)/14));
    }
    @Inject(method="createBlockStateDefinition",at=@At("TAIL"))
    private void eotp$aurora(StateDefinition.Builder<Block,BlockState> builder,CallbackInfo ci) {
        builder.add(AuroraLink.AURORA);
    }
}
