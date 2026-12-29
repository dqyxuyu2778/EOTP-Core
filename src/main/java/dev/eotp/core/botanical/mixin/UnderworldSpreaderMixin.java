package dev.eotp.core.botanical.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.eotp.core.botanical.ManaTier;
import dev.eotp.core.botanical.UnderworldSpreaderBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;

@Mixin(value = ManaSpreaderBlockEntity.class, remap = false)
abstract class UnderworldSpreaderMixin {
    @ModifyExpressionValue(method = "getMaxMana", at = @At(value = "INVOKE",
            target = "Lvelrondevs/botania/common/block/mana/ManaSpreaderBlock$Variant;manaCapacity()I"), require = 1, allow = 1)
    private int eotp$underworldStorage(int value) {
        return ((ManaSpreaderBlockEntity)(Object)this).getBlockState().getBlock() instanceof UnderworldSpreaderBlock
                ? ManaTier.first(value) : value;
    }

    @ModifyExpressionValue(method = "getBurst", at = @At(value = "INVOKE",
            target = "Lvelrondevs/botania/common/block/mana/ManaSpreaderBlock$Variant;burstMana()I"), require = 1, allow = 1)
    private int eotp$underworldBurst(int value) {
        return ((ManaSpreaderBlockEntity)(Object)this).getBlockState().getBlock() instanceof UnderworldSpreaderBlock
                ? ManaTier.first(value) : value;
    }
}
