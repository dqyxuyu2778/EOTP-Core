package dev.eotp.core.compat.reconstruction;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerMenu;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;

/** Keep LDLib2's native screen, slot map and sync manager. Intercept only the chamber transactions. */
public final class ReconstructionChamberMenu extends ModularUIContainerMenu {
    private final ChamberContents stock;
    private final SimpleContainer icons;

    static MenuType<ModularUIContainerMenu> createType() {
        return IMenuTypeExtension.create((id, inv, buf) -> new ReconstructionChamberMenu(
                id, inv, new ReconstructionChamberUI(buf.readBlockPos(), null)));
    }

    static void open(ServerPlayer player, ReconstructionChamberEntity chamber) {
        var holder = new ReconstructionChamberUI(chamber.getBlockPos(), chamber);
        if (holder.isStillValid(player)) {
            player.openMenu(new SimpleMenuProvider((id, inv, owner) ->
                    new ReconstructionChamberMenu(id, inv, holder),
                    Component.translatable("block.eotp_core.reconstruction_chamber")), holder.pos);
        }
    }

    private ReconstructionChamberMenu(int id, Inventory inv, ReconstructionChamberUI holder) {
        super(ReconstructionChamber.MENU.get(), id, inv, holder);
        stock = holder.entity == null ? null : holder.entity.contents;
        icons = holder.icons;
        refreshIcons();
    }

    private void refreshIcons() {
        if (stock == null) return;
        for (int slot = 0; slot < 2; slot++) {
            // One icon suppresses the normal stack overlay. Preserve the full item components.
            var next = icon(stock, slot);
            if (!ItemStack.matches(next, icons.getItem(slot))) icons.setItem(slot, next);
        }
    }

    static ItemStack icon(ChamberContents stock, int slot) {
        return stock.portion(slot).copyWithCount(1);
    }

    @Override public void broadcastChanges() {
        refreshIcons();
        super.broadcastChanges();
    }

    private boolean usable(Player player) {
        return stock != null && player == inventory.player && !player.isSpectator() && stillValid(player);
    }

    @Override public boolean canDragTo(Slot slot) {
        return slot.container != icons && super.canDragTo(slot);
    }

    @Override public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.container != icons && super.canTakeItemForPickAll(stack, slot);
    }

    @Override public void clicked(int id, int button, ClickType type, Player player) {
        if (id < 0 || id >= slots.size() || getSlot(id).container != icons) {
            // Native player inventory, including drags, hotbar, outside clicks and shift-click.
            super.clicked(id, button, type, player);
            return;
        }
        if (!usable(player)) return;
        int window = getSlot(id).getContainerSlot();
        switch (type) {
            case PICKUP -> {
                if (button == 0 || button == 1)
                    setCarried(stock.pickup(window, getCarried(), button == 1));
            }
            case QUICK_MOVE -> {
                if (button == 0 || button == 1) quickMoveStack(player, id);
            }
            case SWAP -> {
                if ((button >= 0 && button < 9) || button == 40) {
                    var before = inventory.getItem(button);
                    if (before.isEmpty() || window == ChamberContents.INPUT) {
                        inventory.setItem(button, stock.pickup(window, before, false));
                        inventory.setChanged();
                    }
                }
            }
            case THROW -> {
                if (getCarried().isEmpty() && (button == 0 || button == 1)) {
                    var taken = stock.withdraw(window, button == 0 ? 1 : Integer.MAX_VALUE, false);
                    if (!taken.isEmpty()) player.drop(taken, true);
                }
            }
            default -> { /* Neither collect-all, clone nor drag can take or replace the icon. */ }
        }
        refreshIcons();
    }

    @Override public ItemStack quickMoveStack(Player player, int index) {
        if (!usable(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot source = getSlot(index);
        if (source.container == icons) {
            // LDLib2 InventorySlots registers the 27 inventory and 9 hotbar slots contiguously.
            // Find their range by owner, independent of the layout traversal's starting index.
            int first = 0;
            while (first < slots.size() && getSlot(first).container != inventory) first++;
            int end = first;
            while (end < slots.size() && getSlot(end).container == inventory) end++;
            if (end - first == 36) {
                int from = first, until = end;
                send(stock, source.getContainerSlot(), offered -> moveItemStackTo(offered, from, until, true));
            }
        } else if (source.container == inventory && source.mayPickup(player) && source.hasItem()) {
            accept(stock, source, player);
        }
        refreshIcons();
        // Stop AbstractContainerMenu's repeat loop after a single native stack.
        return ItemStack.EMPTY;
    }

    static void send(ChamberContents stock, int slot, Consumer<ItemStack> move) {
        var offered = stock.withdraw(slot, Integer.MAX_VALUE, true);
        int before = offered.getCount();
        if (before == 0) return;
        move.accept(offered);
        int moved = before - offered.getCount();
        if (moved > 0) stock.withdraw(slot, moved, false);
    }

    static void accept(ChamberContents stock, Slot source, Player player) {
        var offered = source.getItem();
        int sent = offered.getCount() - stock.insertItem(ChamberContents.INPUT, offered, false).getCount();
        if (sent > 0) source.onTake(player, source.remove(sent));
    }
}
