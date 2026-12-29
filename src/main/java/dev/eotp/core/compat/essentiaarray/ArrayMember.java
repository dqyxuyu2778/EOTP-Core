package dev.eotp.core.compat.essentiaarray;

import cn.dancingsnow.neoecoae.blocks.entity.NEBlockEntity;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public abstract class ArrayMember<T extends ArrayMember<T>> extends NEBlockEntity<ArrayCluster,T> {
    ArrayMember(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, ArrayCalculator::new);
    }

    // AE2's Jade provider asks the targeted member for its actionable node.
    // Storage access and cable capabilities still belong exclusively to the ME port.
    @Override public appeng.api.networking.IGridNode getActionableNode() {
        if (cluster == null || cluster.isDestroyed() || level == null || !level.isLoaded(cluster.port)) return null;
        if (level.getBlockEntity(cluster.port) instanceof ArrayPort port && port.getCluster() == cluster) {
            return port.getMainNode().getNode();
        }
        return null;
    }

    @Override protected net.minecraft.world.item.Item getItemFromBlockEntity() {
        // Each registered part entity supports both tiers, which have different block items.
        return getBlockState().getBlock().asItem();
    }

    @Override public void onReady() {
        super.onReady();
        if (cluster == null && level != null && !level.isClientSide &&
                (getBlockState().getValue(ArrayBlock.FORMED) || getBlockState().getValue(ArrayBlock.SKIN) != 0 || getBlockState().getValue(ArrayBlock.CONNECTED))) {
            updateCluster(null);
        }
    }

    @Override public void updateCluster(ArrayCluster next) {
        super.updateCluster(next);
        if (next == null && level != null && !level.isClientSide && !isRemoved()) {
            var state = level.getBlockState(worldPosition);
            if (state.getBlock() instanceof ArrayBlock<?> && (state.getValue(ArrayBlock.SKIN) != 0 || state.getValue(ArrayBlock.CONNECTED))) {
                level.setBlock(worldPosition, state.setValue(ArrayBlock.SKIN, 0).setValue(ArrayBlock.CONNECTED, false), Block.UPDATE_CLIENTS);
            }
        }
    }
    @Override public void onChunkUnloaded() {
        if (level != null && !level.isClientSide) disconnect(false);
        super.onChunkUnloaded();
    }

    public static final class StructurePart extends ArrayMember<StructurePart> {
        StructurePart(BlockEntityType<?> type, BlockPos pos, BlockState state) { super(type, pos, state); }
    }
}
