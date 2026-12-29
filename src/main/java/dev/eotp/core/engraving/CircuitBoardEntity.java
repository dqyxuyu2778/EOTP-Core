package dev.eotp.core.engraving;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

final class CircuitBoardEntity extends BlockEntity {
    final CircuitPattern design;
    CircuitTrace trace;
    // Live server menu only. Do not lock a board across player disconnects or a chunk unload.
    EngravingMenu editor;

    CircuitBoardEntity(BlockPos pos, BlockState state) {
        super(Circuits.BOARD_ENTITY.get(), pos, state);
        design = ((CircuitBoard) state.getBlock()).design;
        trace = CircuitTrace.board(design.edges());
    }

    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("Engraved", trace.complete());
        tag.putIntArray("Cuts", trace.edges());
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        trace = CircuitTrace.board(design.edges());
        trace.restore(tag.getIntArray("Cuts"), tag.getBoolean("Engraved"));
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider registries) { return saveCustomOnly(registries); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    @Override public boolean onlyOpCanSetNbt() { return true; }
    @Override public void saveToItem(ItemStack stack, HolderLookup.Provider registries) {
        // Even creative pick-block must return the ordinary printed item without cuts or completion.
    }
}
