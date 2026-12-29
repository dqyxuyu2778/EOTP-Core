package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.nether.NetherPlantShapes.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.nether.NetherPlantShapes.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import com.google.common.collect.Lists;

import java.util.List;

public class BlockLucisMushroom extends Block {
    private static final VoxelShape V_SHAPE = box(0, 0, 0, 16, 9, 16);
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<EnumLucisShape> SHAPE = EnumProperty.create("shape", EnumLucisShape.class);

    public BlockLucisMushroom() {
        super(Properties.ofFullCopy(Blocks.WARPED_WART_BLOCK).noOcclusion().mapColor(MapColor.COLOR_YELLOW)
                .lightLevel((bs) -> 15)
                .requiresCorrectToolForDrops()
                .sound(SoundType.WOOD)
                .strength(1F)
        );
        this.registerDefaultState(getStateDefinition().any()
                                                      .setValue(FACING, Direction.NORTH)
                                                      .setValue(SHAPE, EnumLucisShape.CORNER));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(FACING, SHAPE);
    }

    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return V_SHAPE;
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return Lists.newArrayList(
                new ItemStack(NetherBlocksHelper.block("betternether:betternether/lucis_spore")),
                new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("betternether:betternether/basic/glowstone_pile")), builder.getLevel().random.nextIntBetweenInclusive(2, 4))
        );
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.FRONT_BACK) {
            if (state.getValue(SHAPE) == EnumLucisShape.SIDE)
                state = state.setValue(FACING, state.getValue(FACING).getCounterClockWise());
            if (state.getValue(FACING) == Direction.NORTH) return state.setValue(FACING, Direction.WEST);
            if (state.getValue(FACING) == Direction.WEST) return state.setValue(FACING, Direction.NORTH);
            if (state.getValue(FACING) == Direction.SOUTH) return state.setValue(FACING, Direction.EAST);
            if (state.getValue(FACING) == Direction.EAST) return state.setValue(FACING, Direction.SOUTH);
        } else if (mirror == Mirror.LEFT_RIGHT) {
            if (state.getValue(SHAPE) == EnumLucisShape.SIDE)
                state = state.setValue(FACING, state.getValue(FACING).getCounterClockWise());
            if (state.getValue(FACING) == Direction.NORTH) return state.setValue(FACING, Direction.EAST);
            if (state.getValue(FACING) == Direction.EAST) return state.setValue(FACING, Direction.NORTH);
            if (state.getValue(FACING) == Direction.SOUTH) return state.setValue(FACING, Direction.WEST);
            if (state.getValue(FACING) == Direction.WEST) return state.setValue(FACING, Direction.SOUTH);
        }
        return state;
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ItemStack getCloneItemStack(LevelReader world, BlockPos pos, BlockState state) {
        return new ItemStack(NetherBlocksHelper.block("betternether:betternether/lucis_spore"));
    }
}
