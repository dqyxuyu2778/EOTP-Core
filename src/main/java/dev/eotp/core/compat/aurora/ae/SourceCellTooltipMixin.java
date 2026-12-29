package dev.eotp.core.compat.aurora.ae;

import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.core.AEConfig;
import appeng.core.localization.Tooltips;
import appeng.items.storage.StorageCellTooltipComponent;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.eotp.core.compat.aurora.SpecialSource;
import gripe._90.arseng.me.cell.SourceCellHandler;
import gripe._90.arseng.me.cell.SourceCellInventory;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ars Énergistique uses this handler for both regular and portable source cells. */
@Mixin(value = SourceCellHandler.class, remap = false)
abstract class SourceCellTooltipMixin {
    @Inject(method = "addCellInformationToTooltip", at = @At("TAIL"))
    private void eotp$showTypes(ItemStack stack, List<Component> lines, CallbackInfo ci,
                                @Local SourceCellInventory inventory) {
        if (inventory != null) {
            lines.add(Tooltips.typesUsed(inventory.getAvailableStacks().size(), SpecialSource.typeCountIncludingOrdinary()));
        }
    }

    // Keep ArsEng's upgrade stacks, and give AE2's own tooltip the actual keys.
    // Use the very same inventory that ArsEng has already opened for this tooltip.
    @ModifyReturnValue(method = "getTooltipImage", at = @At("TAIL"))
    private Optional<TooltipComponent> eotp$showContents(Optional<TooltipComponent> original,
                                                          @Local SourceCellInventory inventory) {
        if (inventory == null || !(original.orElse(null) instanceof StorageCellTooltipComponent tooltip)
                || !AEConfig.instance().isTooltipShowCellContent()) return original;
        return Optional.of(eotp$preview(tooltip, inventory.getAvailableStacks(),
                AEConfig.instance().getTooltipMaxCellContentShown()));
    }

    @Unique
    private static StorageCellTooltipComponent eotp$preview(StorageCellTooltipComponent tooltip,
                                                            KeyCounter available, int maximum) {
        var content = new ArrayList<GenericStack>(available.size());
        for (var entry : available) {
            if (entry.getLongValue() > 0) content.add(new GenericStack(entry.getKey(), entry.getLongValue()));
        }
        content.sort(Comparator.comparingLong(GenericStack::amount).reversed());
        int limit = Math.max(0, maximum);
        boolean more = content.size() > limit;
        if (more) content.subList(limit, content.size()).clear();
        return new StorageCellTooltipComponent(tooltip.upgrades(), content, more, true);
    }
}
