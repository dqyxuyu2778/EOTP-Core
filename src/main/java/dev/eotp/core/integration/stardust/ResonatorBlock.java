package dev.eotp.core.integration.stardust;

import com.mojang.serialization.MapCodec;
import hellfirepvp.astralsorcery.common.lumen.transfer.LumenNetworkHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class ResonatorBlock extends BaseEntityBlock {
    private static final MapCodec<ResonatorBlock> CODEC = simpleCodec(ResonatorBlock::new);
    private static final VoxelShape SHAPE = shape();

    ResonatorBlock() {
        this(Properties.of().strength(3.5F, 8F).sound(SoundType.AMETHYST).noOcclusion().requiresCorrectToolForDrops());
    }

    private ResonatorBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    private static VoxelShape shape() {
        VoxelShape s = Shapes.or(Block.box(2, 0, 2, 14, 6, 14), Block.box(3.5, 6, 3.5, 12.5, 7.7, 12.5),
                Block.box(5.75, 8.5, 5.75, 10.25, 14, 10.25), Block.box(6.5, 14, 6.5, 9.5, 15.9, 9.5));
        for (double x : new double[]{3.25, 12.75}) for (double z : new double[]{3.25, 12.75}) {
            s = Shapes.or(s, Block.box(x-2.5, 0, z-2.5, x+2.5, 6.9, z+2.5),
                    Block.box(x-1.75, 6.9, z-1.75, x+1.75, 11, z+1.75),
                    Block.box(x-2.25, 11, z-2.25, x+2.25, 13.6, z+2.25));
        }
        return s.optimize();
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ResonatorEntity(pos, state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, Resonance.TYPE.get(),
                (world, pos, current, be) -> be.serverTick((net.minecraft.server.level.ServerLevel) world));
    }

    @Override protected void onRemove(BlockState old, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !old.is(next.getBlock()))
            LumenNetworkHelper.getNode(level, pos).ifPresent(n -> LumenNetworkHelper.removeNode(level, n));
        super.onRemove(old, level, pos, next, moving);
    }
}
