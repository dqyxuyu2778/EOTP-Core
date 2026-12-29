package dev.eotp.core.compat.extendedjar;

import appeng.api.stacks.GenericStack;
import appeng.menu.AEBaseMenu;
import appeng.menu.SlotSemantics;
import appeng.menu.slot.FakeSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

public final class ExtendedJarMenu extends AEBaseMenu {
    public ExtendedJarMenu(MenuType<?> type, int id, Inventory inventory, ExtendedJarEntity jar) {
        super(type,id,inventory,jar);
        addSlot(new FakeSlot(jar.mark.createMenuWrapper(),0) {
            @Override public boolean canSetFilterTo(ItemStack stack) {
                if (stack.isEmpty()) return true;
                var wrapped = GenericStack.unwrapItemStack(stack);
                return wrapped != null && ExtendedJarEntity.allowed(wrapped.what());
            }
        }, SlotSemantics.CONFIG);
        createPlayerInventorySlots(inventory);
    }
}
