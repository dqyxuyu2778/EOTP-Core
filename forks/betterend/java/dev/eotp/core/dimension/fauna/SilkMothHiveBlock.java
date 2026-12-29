package dev.eotp.core.dimension.fauna;
import dev.eotp.core.dimension.fauna.*;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class SilkMothHiveBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty FULLNESS = Fauna.FULLNESS;

    public SilkMothHiveBlock() {
        super(Properties.of().of()
                        .strength(0.5F, 0.1f)
                        .sound(SoundType.WOOL)
                        .noOcclusion()
                        .randomTicks());
        this.registerDefaultState(defaultBlockState().setValue(FULLNESS, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(FACING, FULLNESS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction dir = ctx.getHorizontalDirection().getOpposite();
        return this.defaultBlockState().setValue(FACING, dir);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING,mirror.mirror(state.getValue(FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public void randomTick(BlockState state, ServerLevel world, BlockPos pos, RandomSource random) {
        Direction dir = state.getValue(FACING);
        BlockPos spawn = pos.relative(dir);
        if (!world.getBlockState(spawn).isAir()) {
            return;
        }
        int count = world.getEntities(Fauna.SILK_MOTH.get(), new AABB(pos).inflate(16), (entity) -> {
            return true;
        }).size();
        if (count > 6) {
            return;
        }
        SilkMothEntity moth = new SilkMothEntity(Fauna.SILK_MOTH.get(), world);
        moth.moveTo(spawn.getX() + 0.5, spawn.getY() + 0.5, spawn.getZ() + 0.5, dir.toYRot(), 0);
        moth.setDeltaMovement(new Vec3(dir.getStepX() * 0.4, 0, dir.getStepZ() * 0.4));
        moth.setHive(world, pos);
        world.addFreshEntity(moth);
        world.playSound(null, pos, SoundEvents.BEEHIVE_EXIT, SoundSource.BLOCKS, 1, 1);
    }


    @Override
    @SuppressWarnings("deprecation")
    public ItemInteractionResult useItemOn(
            ItemStack itemStack,
            BlockState state,
            Level world,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        if (hand == InteractionHand.MAIN_HAND) {
            ItemStack stack = player.getMainHandItem();
            if (stack.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHEARS_HARVEST) && state.getValue(FULLNESS) == 3) {
                Fauna.setWithUpdate(world, pos, state.setValue(FULLNESS, 0));
                Direction dir = state.getValue(FACING);
                double px = pos.getX() + dir.getStepX() + 0.5;
                double py = pos.getY() + dir.getStepY() + 0.5;
                double pz = pos.getZ() + dir.getStepZ() + 0.5;
                ItemStack drop = new ItemStack(Fauna.item("betterend:betterend/basic/silk_fiber"), MHelper.randRange(8, 16, world.getRandom()));
                ItemEntity entity = new ItemEntity(world, px, py, pz, drop);
                world.addFreshEntity(entity);
                if (world.getRandom().nextInt(4) == 0) {
                    drop = new ItemStack(Fauna.item("betterend:betterend/basic/silk_moth_matrix"));
                    entity = new ItemEntity(world, px, py, pz, drop);
                    world.addFreshEntity(entity);
                }
                if (!player.isCreative()) {
                    stack.setDamageValue(stack.getDamageValue() + 1);
                }
                return ItemInteractionResult.SUCCESS;
            }
        }
        return ItemInteractionResult.FAIL;
    }
}
