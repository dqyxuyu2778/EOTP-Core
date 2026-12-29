package dev.eotp.core.dimension.end;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.util.Collections;
import java.util.List;

@SuppressWarnings("deprecation")
public class LumecornBlock extends Block {
    public static final EnumProperty<Shape> SHAPE = EnumProperty.create(
            "shape",
            Shape.class
    );
    private static final VoxelShape SHAPE_BOTTOM = Block.box(6, 0, 6, 10, 16, 10);
    private static final VoxelShape SHAPE_TOP = Block.box(6, 0, 6, 10, 8, 10);

    public LumecornBlock() {
        super(Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion()
                .strength(0.5F)
                .lightLevel(state -> state.getValue(SHAPE).getLight())
        );
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }


    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return state.getValue(SHAPE) == Shape.LIGHT_TOP ? SHAPE_TOP : SHAPE_BOTTOM;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        Shape shape = state.getValue(SHAPE);
        if (shape == Shape.BOTTOM_BIG || shape == Shape.BOTTOM_SMALL) {
            return CrystalMountainBlocks.isEndStone(world.getBlockState(pos.below()));
        } else if (shape == Shape.LIGHT_TOP) {
            return world.getBlockState(pos.below()).is(this);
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
        Shape shape = state.getValue(SHAPE);
        if (shape == Shape.BOTTOM_BIG || shape == Shape.BOTTOM_SMALL || shape == Shape.MIDDLE) {
            return Collections.singletonList(new ItemStack(
                    EndMeadows.SEED.get(),
                    builder.getLevel().random.nextIntBetweenInclusive(1, 2)
            ));
        }
        return builder.getLevel().random.nextBoolean()
                ? Collections.singletonList(new ItemStack(rod()))
                : Collections
                        .emptyList();
    }

    @Override
    @OnlyIn(Dist.CLIENT)
    public ItemStack getCloneItemStack(LevelReader levelReader, BlockPos blockPos, BlockState blockState) {
        Shape shape = blockState.getValue(SHAPE);
        if (shape == Shape.BOTTOM_BIG || shape == Shape.BOTTOM_SMALL || shape == Shape.MIDDLE) {
            return new ItemStack(EndMeadows.SEED.get());
        }
        return new ItemStack(rod());
    }
    private static net.minecraft.world.item.Item rod() {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/lumecorn_rod"));
    }

    public enum Shape implements net.minecraft.util.StringRepresentable {
        LIGHT_TOP("light_top", 15),
        LIGHT_TOP_MIDDLE("light_top_middle", 15),
        LIGHT_MIDDLE("light_middle", 15),
        LIGHT_BOTTOM("light_bottom", 15),
        MIDDLE("middle", 0),
        BOTTOM_BIG("bottom_big", 0),
        BOTTOM_SMALL("bottom_small", 0);

        private final String name;
        private final int light;

        Shape(String name, int light) {
            this.name = name;
            this.light = light;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        @Override
        public String toString() {
            return name;
        }

        public int getLight() {
            return light;
        }
    }
}
