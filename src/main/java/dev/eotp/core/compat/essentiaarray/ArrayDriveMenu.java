package dev.eotp.core.compat.essentiaarray;

import dev.eotp.core.EOTPCore;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import java.util.function.Supplier;

public final class ArrayDriveMenu extends AbstractContainerMenu {
    public static final Supplier<MenuType<ArrayDriveMenu>> TYPE = EOTPCore.MENUS.register("arcane_array_drive",
            () -> IMenuTypeExtension.create((id, inventory, data) -> new ArrayDriveMenu(id, inventory, null, data.readEnum(EssentiaArray.Tier.class))));
    private final ArrayDrive drive;
    final int cellSlots;
    final int inventoryTop;
    static void register() {} // Initialize the deferred holder during mod construction.

    ArrayDriveMenu(int id, Inventory inventory, ArrayDrive drive, EssentiaArray.Tier tier) {
        super(TYPE.get(), id);
        this.drive = drive;
        cellSlots = tier.driveSlots;
        inventoryTop = tier == EssentiaArray.Tier.I ? 66 : 170;
        var cells = drive == null ? new ItemStackHandler(cellSlots) : drive.slots();
        for (int i = 0; i < cellSlots; i++) {
            addSlot(new SlotItemHandler(cells, i, 8 + i % 8 * 18, 17 + i / 8 * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return stack.getItem() instanceof RiftCell; }
                @Override public int getMaxStackSize() { return 1; }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, inventoryTop + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, inventoryTop + 58));
    }
    @Override public boolean stillValid(Player player) {
        return drive == null || (!drive.isRemoved() && drive.getLevel() == player.level()
                && player.canInteractWithBlock(drive.getBlockPos(), 4));
    }
    @Override public ItemStack quickMoveStack(Player player, int index) {
        Slot from = slots.get(index);
        if (!from.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = from.getItem(), original = stack.copy();
        boolean moved = index < cellSlots
                ? moveItemStackTo(stack, cellSlots, slots.size(), true)
                : stack.getItem() instanceof RiftCell && moveItemStackTo(stack, 0, cellSlots, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) from.setByPlayer(ItemStack.EMPTY);
        else from.setChanged();
        from.onTake(player, stack);
        return original;
    }
}
