package dev.eotp.core.compat.laserio;

import com.direwolf20.laserio.common.blockentities.LaserNodeBE;
import com.direwolf20.laserio.common.blocks.LaserNode;
import com.direwolf20.laserio.common.containers.CardHolderContainer;
import com.direwolf20.laserio.common.containers.CardItemContainer;
import com.direwolf20.laserio.common.containers.LaserNodeContainer;
import com.direwolf20.laserio.common.items.CardHolder;
import com.direwolf20.laserio.common.items.cards.BaseCard;
import com.direwolf20.laserio.util.CardHolderItemStackHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/** Native layout with the overclocker, optional card holder and player inventory.
 * The selector is display-only. It never contains an item, even during quick-craft.
 */
public final class ArcaneCardMenu extends CardItemContainer {
    private final LaserNodeBE owner;
    private final int cardSlot;

    ArcaneCardMenu(int id, Inventory inv, RegistryFriendlyByteBuf data) {
        this(id, inv, ItemStack.STREAM_CODEC.decode(data), null, data.readByte(), data.readByte(),
            ItemStack.OPTIONAL_STREAM_CODEC.decode(data));
        sourceContainer = data.readBlockPos();
    }

    private ArcaneCardMenu(int id, Inventory inv, ItemStack stack, LaserNodeBE owner,
                           byte side, int slot, ItemStack holder) {
        super(LaserCards.MENU.get(), id);
        this.owner = owner;
        this.cardSlot = slot;
        this.direction = side;
        this.sourceContainer = owner == null ? BlockPos.ZERO : owner.getBlockPos();
        this.cardItem = stack;
        this.playerEntity = inv.player;
        this.playerInventory = new InvWrapper(inv);
        this.handler = BaseCard.getInventory(stack);
        this.cardHolder = holder;
        // Keep native numbering: 0 filter, 1 upgrade, 2..16 ghost, 17.. holder/inventory.
        SimpleContainer empty = new SimpleContainer(1);
        addSlot(new LockedSlot(empty));
        addSlotRange(handler, 1, 153, 5, 1, 18);
        for (int i = 0; i < FILTERSLOTS; i++) addSlot(new LockedSlot(empty));
        if (!holder.isEmpty()) {
            cardHolderHandler = new CardHolderItemStackHandler(CardHolderContainer.SLOTS, holder);
            cardHolderUUID = CardHolder.getUUID(holder);
            addSlotBox(cardHolderHandler, 0, -92, 32, 5, 18, 3, 18);
        }
        layoutPlayerInventorySlots(8, 84);
    }

    private static final class LockedSlot extends Slot {
        LockedSlot(SimpleContainer empty) { super(empty, 0, -2048, -2048); }
        @Override public boolean mayPlace(ItemStack stack) { return false; }
        @Override public boolean mayPickup(Player player) { return false; }
        @Override public boolean isActive() { return false; }
    }

    @Override public void clicked(int slot, int button, ClickType action, Player player) {
        if (slot >= slots.size() || slot == 0 || slot >= SLOTS && slot < SLOTS + FILTERSLOTS) return;
        if (!player.level().isClientSide && !stillValid(player)) return;
        if (slot >= 0 && getSlot(slot).getItem() == cardItem) return;
        if (action == ClickType.SWAP && button >= 0 && button < player.getInventory().getContainerSize() &&
            player.getInventory().getItem(button) == cardItem) return;
        super.clicked(slot, button, action, player);
    }

    @Override public boolean stillValid(Player player) {
        if (player.level().isClientSide) return true;
        if (player != playerEntity || cardItem.getCount() != 1 || !player.isAlive()) return false;
        if (cardHolderUUID != null && (cardHolder.isEmpty() || LaserNode.findCardHolders(player) != cardHolder))
            return false;
        if (owner == null) return player.getMainHandItem() == cardItem || player.getOffhandItem() == cardItem;
        return direction >= 0 && direction < 6 && cardSlot >= 0 && cardSlot < LaserNodeContainer.CARDSLOTS
            && owner.getLevel() == player.level() && !owner.isRemoved() && player.level().isLoaded(sourceContainer)
            && player.level().getBlockEntity(sourceContainer) == owner
            && player.distanceToSqr(sourceContainer.getCenter()) <= 64
            && owner.nodeSideCaches[direction].itemHandler.getStackInSlot(cardSlot) == cardItem;
    }

    @Override public void removed(Player player) {
        // Parent does an unguarded world lookup. Refresh only our own still-loaded tile,
        // including a legitimate node at (0,0,0).
        BlockPos pos = sourceContainer;
        sourceContainer = BlockPos.ZERO;
        super.removed(player);
        if (owner != null && owner.getLevel() == player.level() && !owner.isRemoved() &&
            player.level().isLoaded(pos) && player.level().getBlockEntity(pos) == owner) owner.updateThisNode();
    }

    public static void open(ServerPlayer player, ItemStack stack, LaserNodeBE node, byte side, int slot) {
        if (!(stack.getItem() instanceof ArcaneCard) || stack.getCount() != 1) return;
        ItemStack holder = LaserNode.findCardHolders(player);
        if (!holder.isEmpty()) CardHolder.getUUID(holder);
        player.openMenu(new SimpleMenuProvider((id, inv, user) ->
            new ArcaneCardMenu(id, inv, stack, node, side, slot, holder), stack.getHoverName()), out -> {
                ItemStack.STREAM_CODEC.encode(out, stack);
                out.writeByte(side);
                out.writeByte(slot);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(out, holder);
                out.writeBlockPos(node == null ? BlockPos.ZERO : node.getBlockPos());
            });
    }
}