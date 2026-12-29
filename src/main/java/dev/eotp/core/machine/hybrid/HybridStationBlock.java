package dev.eotp.core.machine.hybrid;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public final class HybridStationBlock extends Block implements EntityBlock {
    enum Role { MATRIX, CORE, ITEM, FLUID }
    final Role role;

    HybridStationBlock(Role role) {
        super(Properties.of().sound(SoundType.STONE).strength(3,15).requiresCorrectToolForDrops()
                .noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK));
        this.role = role;
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (role) {
            case MATRIX -> HybridShapes.MATRIX;
            case CORE -> HybridShapes.CACHE;
            case ITEM -> HybridShapes.ITEM;
            case FLUID -> HybridShapes.FLUID;
        };
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return role == Role.MATRIX ? new HybridMatrix(pos,state) : new HybridPedestal(pos,state);
    }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || role != Role.MATRIX || type != HybridInfusion.MATRIX_ENTITY.get()) return null;
        return (world,pos,s,be) -> ((HybridMatrix)be).tick((ServerLevel)world);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            var be = level.getBlockEntity(pos);
            if (be instanceof HybridMatrix matrix) matrix.interact((ServerLevel)level,player);
            if (be instanceof HybridPedestal pedestal) pedestal.interact(player,InteractionHand.MAIN_HAND);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                        Player player, InteractionHand hand, BlockHitResult hit) {
        if (role == Role.MATRIX || stack.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof HybridPedestal pedestal)
            pedestal.interact(player,hand);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && level instanceof ServerLevel server) {
            var be = level.getBlockEntity(pos);
            if (be instanceof HybridMatrix matrix) matrix.abort(server);
            if (be instanceof HybridPedestal pedestal) pedestal.removed(server);
        }
        super.onRemove(state,level,pos,next,moving);
    }
}
