package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;

import java.util.Collections;
import java.util.List;

public class LanceleafBlock extends BasePlantBlock {

    public static final net.minecraft.world.level.block.state.properties.Property<String> SHAPE = dev.eotp.core.dimension.ecology.PlantStates.PENTA;
    public static final IntegerProperty ROTATION = dev.eotp.core.dimension.ecology.PlantStates.ROTATION;

    public LanceleafBlock() {
        super(Properties.ofFullCopy(Blocks.MUSHROOM_STEM).offsetType(OffsetType.NONE).mapColor(MapColor.TERRACOTTA_BROWN)
                               .ignitedByLava()
                               .dynamicShape()
                               .offsetType(OffsetType.XZ));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE, ROTATION);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        String shape = state.getValue(SHAPE);
        if (shape.equals("top")) {
            return world.getBlockState(pos.below()).is(this);
        } else if (shape.equals("bottom")) {
            return isTerrain(world.getBlockState(pos.below())) && world.getBlockState(pos.above()).is(this);
        } else {
            return world.getBlockState(pos.below()).is(this) && world.getBlockState(pos.above()).is(this);
        }
    }

    @Override
    public BlockState updateShape(
            BlockState state,
            Direction facing,
            BlockState neighborState,
            LevelAccessor world,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        if (!canSurvive(state, world, pos)) {
            return Blocks.AIR.defaultBlockState();
        } else {
            return state;
        }
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (state.getValue(SHAPE).equals("bottom")) {
            return Collections.singletonList(new ItemStack(NetherBlocksHelper.block("betterend:betterend/lanceleaf_seed")));
        }
        return builder.getLevel().random.nextBoolean() ? Collections.emptyList() : Collections.singletonList(new ItemStack(
                NetherBlocksHelper.block("betterend:betterend/lanceleaf_seed")));
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return state.is(NetherBlocksHelper.block("betterend:betterend/basic/amber_moss"));
    }
}
