package dev.eotp.core.engraving;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/** The client sends only one pair of lattice points or FINISH, never a result item or NBT.
 * Use the menu protocol so closing, switching hands and selecting another slot invalidate input. */
final class EngravingMenu extends AbstractContainerMenu {
    final boolean mask;
    final CircuitPattern design;
    final CircuitTrace trace;
    private final Player owner;
    private final InteractionHand hand;
    private final ItemStack original;
    private final CircuitBoardEntity board;
    private boolean closed;

    private EngravingMenu(int id, Inventory inventory, InteractionHand hand, boolean mask, CircuitPattern design,
                          CircuitTrace trace, CircuitBoardEntity board) {
        super(Circuits.MENU.get(), id);
        this.owner = inventory.player;
        this.hand = hand;
        this.original = owner.getItemInHand(hand);
        this.mask = mask;
        this.design = design;
        this.trace = trace;
        this.board = board;
        if (board != null) board.editor = this;
    }

    static EngravingMenu fromNetwork(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        var hand = buf.readEnum(InteractionHand.class);
        boolean mask = buf.readBoolean();
        String key = buf.readUtf(128);
        CircuitPattern def = key.isEmpty() ? null : Circuits.TYPES.get(key);
        if (!key.isEmpty() && def == null) throw new IllegalArgumentException("Unknown engraving " + key);
        CircuitTrace trace = mask ? CircuitTrace.freehand() : CircuitTrace.board(def.edges());
        trace.restore(buf.readVarIntArray(72), false);
        return new EngravingMenu(id, inv, hand, mask, def, trace, null);
    }

    static void openMask(ServerPlayer player, InteractionHand hand, CircuitPattern pattern) {
        var blank = player.getItemInHand(hand);
        if (pattern == null && blank.getCount() > 1 && player.getInventory().getFreeSlot() < 0) {
            player.displayClientMessage(Circuits.tr("need_slot"), true);
            return;
        }
        var trace = PhotomaskItem.draft(blank);
        if (pattern != null) trace.restore(pattern.edges().stream().mapToInt(Integer::intValue).toArray(), false);
        open(player, hand, null, pattern, trace,
                pattern == null ? Circuits.tr("mask_title") : blank.getHoverName());
    }

    static void openBoard(ServerPlayer player, InteractionHand hand, CircuitBoardEntity board) {
        if (board.editor != null && board.editor.owner.containerMenu == board.editor
                && board.editor.stillValid(board.editor.owner)) {
            player.displayClientMessage(Circuits.tr("same_board"), true);
            return;
        }
        open(player, hand, board, board.design, board.trace, board.getBlockState().getBlock().getName());
    }

    private static void open(ServerPlayer player, InteractionHand hand, CircuitBoardEntity board,
                             CircuitPattern def, CircuitTrace trace, Component title) {
        player.openMenu(new SimpleMenuProvider((id, inv, p) ->
                new EngravingMenu(id, inv, hand, board == null, def, trace, board), title), buf -> {
            buf.writeEnum(hand);
            buf.writeBoolean(board == null);
            buf.writeUtf(def == null ? "" : def.key(), 128);
            buf.writeVarIntArray(trace.edges());
        });
    }

    boolean preview() { return mask && design != null; }

    @Override public boolean stillValid(Player player) {
        if (closed || player != owner || !player.isAlive() || player.isSpectator()) return false;
        if (player.level().isClientSide) return true;
        var held = player.getItemInHand(hand);
        if (held.isEmpty() || held != original) return false;
        if (mask) return held.getItem() instanceof PhotomaskItem item && item.design == design;
        return board != null && board.editor == this && board.trace == trace && !board.isRemoved()
                && board.getLevel() == player.level() && player.mayBuild() && held.is(Circuits.TOOLS)
                && player.canInteractWithBlock(board.getBlockPos(), 0)
                && player.level().mayInteract(player, board.getBlockPos())
                && player.level().getBlockEntity(board.getBlockPos()) == board;
    }

    @Override public boolean clickMenuButton(Player player, int action) {
        if (!(player instanceof ServerPlayer server) || player.containerMenu != this || !stillValid(player)
                || preview() || action < 0 || action > CircuitTrace.FINISH) return false;
        if (action == CircuitTrace.FINISH) {
            if (!mask || trace.count() == 0 || original.getCount() != 1) return false;
            CircuitPattern result = Circuits.TYPES.values().stream().filter(p -> trace.matches(p.edges())).findFirst().orElse(null);
            player.setItemInHand(hand, result == null ? ItemStack.EMPTY : Circuits.mask(result));
            if (result == null) {
                player.playNotifySound(SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, .7F, 1.1F);
            } else {
                player.playNotifySound(SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, .65F, 1.4F);
            }
            server.closeContainer();
            return true;
        }
        // A pickup could have filled the last free slot while the player was looking at the grid.
        int slot = -1;
        if (mask && original.getCount() > 1) {
            slot = player.getInventory().getFreeSlot();
            if (slot < 0) {
                server.closeContainer();
                player.displayClientMessage(Circuits.tr("need_slot"), true);
                return false;
            }
        }
        var result = trace.connect(action / 25, action % 25);
        if (result == CircuitTrace.Result.IGNORED) return false;
        if (mask) {
            // Split only when the first line is drawn. A draft can never merge with a fresh blank.
            int count = original.getCount();
            var rest = count > 1 ? original.split(count - 1) : ItemStack.EMPTY;
            original.set(DataComponents.MAX_STACK_SIZE, 1);
            CustomData.update(DataComponents.CUSTOM_DATA, original, t -> t.putIntArray(PhotomaskItem.DRAFT, trace.edges()));
            if (!rest.isEmpty()) player.getInventory().setItem(slot, rest);
            player.getInventory().setChanged();
            return true;
        }
        if (result == CircuitTrace.Result.BROKEN) {
            var pos = board.getBlockPos();
            var level = server.serverLevel();
            level.levelEvent(2001, pos, net.minecraft.world.level.block.Block.getId(board.getBlockState()));
            level.removeBlock(pos, false);
        } else {
            board.setChanged();
            if (result != CircuitTrace.Result.COMPLETE) return true;
            // Lychee tests the same completed state on both logical sides.
            var state = board.getBlockState();
            server.serverLevel().sendBlockUpdated(board.getBlockPos(), state, state,
                    net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            player.playNotifySound(SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, .65F, 1.45F);
            player.displayClientMessage(Circuits.tr("done"), true);
        }
        // One use per resolved board, independent of stroke subdivision or a mid-edit close.
        original.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        server.closeContainer();
        return true;
    }

    @Override public void removed(Player player) {
        closed = true;
        if (board != null && board.editor == this) board.editor = null;
        super.removed(player);
    }
    @Override public void clicked(int slot, int button, ClickType type, Player player) {}
    @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
}
