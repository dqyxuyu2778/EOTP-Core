package dev.eotp.core.machine;

import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.event.HoverTooltips;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import com.lowdragmc.lowdraglib2.gui.util.DrawerHelper;
import java.util.function.Supplier;
import net.minecraft.world.item.ItemStack;

/** Mirror LDLib's ItemSlot tooltip for read-only renderings. Never create an inventory for a preview. */
public final class MachineItemHints {
    private MachineItemHints() {}

    public static void preview(UIElement target, Supplier<ItemStack> hovered) {
        target.addEventListener(UIEvents.HOVER_TOOLTIPS, event -> {
            var item = hovered.get();
            if (!item.isEmpty()) {
                event.hoverTooltips = new HoverTooltips(DrawerHelper.getItemToolTip(item),
                        item.getTooltipImage().orElse(null), null, item);
            }
        });
    }
}
