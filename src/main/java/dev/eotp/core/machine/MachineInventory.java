package dev.eotp.core.machine;

import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.elements.inventory.InventorySlots;

/** Minecraft's 162 by 76 player inventory, laid over the panel's own slot art. */
public final class MachineInventory {
    private MachineInventory() {}

    public static void align(UI ui, String id) {
        ui.selectId(id, InventorySlots.class).forEach(grid -> {
            // LDLib2 2.2.44 otherwise leaves a five-pixel gap above the hotbar.
            grid.hotbar.layout(l -> l.marginTop(4));
            grid.apply(slot -> {
                slot.layout(l -> l.paddingAll(1));
                slot.style(s -> s.background(IGuiTexture.EMPTY));
            });
        });
    }
}
