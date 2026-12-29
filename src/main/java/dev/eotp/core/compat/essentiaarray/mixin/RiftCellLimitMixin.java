package dev.eotp.core.compat.essentiaarray.mixin;

import appeng.api.storage.cells.IBasicCellItem;
import appeng.api.storage.cells.ISaveProvider;
import appeng.me.cells.BasicCellInventory;
import dev.eotp.core.compat.essentiaarray.RiftCell;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value = BasicCellInventory.class, remap = false)
abstract class RiftCellLimitMixin {
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 63), require = 2)
    private int eotp$riftTypeLimit(int vanilla, IBasicCellItem cell, ItemStack stack, ISaveProvider owner) {
        return cell instanceof RiftCell ? RiftCell.TYPES : vanilla;
    }
}
