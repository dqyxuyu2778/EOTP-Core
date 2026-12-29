package dev.eotp.core.fusion;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The UI button and direct redstone share the core's server-side start transaction. */
public abstract class FusionSignalBlock extends Block implements EntityBlock {
    public interface Host {
        FusionControl fusionControl();
    }
    protected FusionSignalBlock(Properties properties) { super(properties); }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos,
                                             Block neighbor, BlockPos source, boolean moved) {
        if (level.isClientSide()) return;
        if (level.getBlockEntity(pos) instanceof Host core) {
            core.fusionControl().neighbor(true, level.hasNeighborSignal(pos));
        }
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof Host core ? core.fusionControl().comparator() : 0;
    }
    public static FusionControl attach(BlockEntity tile, FusionControl.Inventory inventory) {
        return new FusionControl(inventory, signal -> {
            Level level = tile.getLevel();
            if (level != null && !level.isClientSide() && !tile.isRemoved()) {
                tile.setChanged();
                level.updateNeighbourForOutputSignal(tile.getBlockPos(), tile.getBlockState().getBlock());
            }
        });
    }
}

