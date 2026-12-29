package dev.eotp.core.engraving;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

final class LaserEngraver extends BaseEntityBlock {
    private static final MapCodec<LaserEngraver> CODEC = simpleCodec(LaserEngraver::new);

    LaserEngraver(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(BlockStateProperties.HORIZONTAL_FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, ctx.getHorizontalDirection().getOpposite());
    }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new LaserEngraverEntity(pos, state); }
    @Override public void setPlacedBy(Level level, BlockPos pos, BlockState state,
                                       net.minecraft.world.entity.LivingEntity entity, ItemStack stack) {
        super.setPlacedBy(level, pos, state, entity, stack);
        if (!level.isClientSide && entity instanceof Player player && level.getBlockEntity(pos) instanceof LaserEngraverEntity be)
            be.getMainNode().setOwningPlayer(player);
    }

    private static int lane(BlockState state, BlockPos pos, BlockHitResult hit, LaserEngraverEntity be) {
        if (be.lanes == 1) return 0;
        var p = hit.getLocation().subtract(pos.getCenter());
        var local = p.yRot((float)Math.toRadians(state.getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot()));
        return (local.x < 0 ? 0 : 1) + (local.z < 0 ? 0 : 2);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                         Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.is(Circuits.BLANK.get())) {
            if (player instanceof ServerPlayer server) EngravingMenu.openMask(server, hand, null);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (PhotomaskItem.design(stack) != null && level.getBlockEntity(pos) instanceof LaserEngraverEntity machine) {
            int slot = lane(state, pos, hit, machine) * 4 + LaserEngraverEntity.MASK;
            if (level.isClientSide) return ItemInteractionResult.SUCCESS;
            if (!player.isSpectator() && machine.items.insertItem(slot, stack.copyWithCount(1), false).isEmpty()) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .6F, 1.15F);
                return ItemInteractionResult.CONSUME;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof LaserEngraverEntity machine) {
            if (server.isShiftKeyDown() && server.getMainHandItem().isEmpty() && !server.isSpectator()) {
                var removed = machine.items.extractItem(4 * lane(state, pos, hit, machine) + LaserEngraverEntity.MASK, 1, false);
                if (!removed.isEmpty()) {
                    server.setItemInHand(InteractionHand.MAIN_HAND, removed);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, .6F, 1F);
                    return InteractionResult.CONSUME;
                }
            }
            appeng.menu.MenuOpener.open(Circuits.LASER_MENU.get(),server,appeng.menu.locator.MenuLocators.forBlockEntity(machine));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }


    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof LaserEngraverEntity be) {
            var upgrades = be.getUpgrades();
            for (int i = 0; i < upgrades.size(); ++i) {
                var card = upgrades.extractItem(i, Integer.MAX_VALUE, false);
                if (!card.isEmpty()) popResource(level, pos, card);
            }
            for (int i = 0; i < be.items.getSlots(); ++i) {
                var stack = be.items.getStackInSlot(i);
                if (stack.isEmpty()) continue;
                be.items.setStackInSlot(i, ItemStack.EMPTY);
                popResource(level, pos, stack);
            }
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
