package dev.eotp.core.dimension.ecology;

import java.util.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import dev.eotp.core.dimension.ForkContent;

final class EcologyPalette {
    static final Property<?> FACING_DOWN_EAST_NORTH_SOUTH_UP_WEST = BlockStateProperties.FACING;
    static final Property<?> AXIS_X_Y_Z = BlockStateProperties.AXIS;
    static final Property<?> AGE_0_1_2_3 = BlockStateProperties.AGE_3;
    static final Property<?> FACING_EAST_NORTH_SOUTH_WEST = BlockStateProperties.HORIZONTAL_FACING;
    static final Property<?> SHAPE_BOTTOM_MIDDLE_TOP = BlocksHelper.SHAPE;
    static final Property<?> NATURAL_FALSE_TRUE = BlocksHelper.NATURAL;
    static final Property<?> ACTIVE_FALSE_TRUE = TerrainContext.ACTIVE;
    static final Property<?> SMALL_FALSE_TRUE = PlantStates.SMALL;
    static final Property<?> DISTANCE_1_2_3_4_5_6_7 = BlockStateProperties.DISTANCE;
    static final Property<?> PERSISTENT_FALSE_TRUE = BlockStateProperties.PERSISTENT;
    static final Property<?> WATERLOGGED_FALSE_TRUE = BlockStateProperties.WATERLOGGED;
    static final Property<?> LEAF_FALSE_TRUE = PlantStates.LEAF;
    static final Property<?> IS_FLOOR_FALSE_TRUE = PlantStates.IS_FLOOR;
    static final Property<?> SIZE_0_1_2_3_4_5_6_7 = PlantStates.SIZE;
    static final Property<?> COLOR_0_1_2_3_4_5_6_7 = BlocksHelper.COLOR;
    static final Property<?> SHAPE_FLOWER_BIG_BOTTOM_FLOWER_BIG_TOP_FLOWER_SMALL_BOTTOM_FLOWER_SMALL_TOP_ROOTS_VINE = PlantStates.HYDRALUX;
    static final Property<?> ROTATION_0_1_2_3 = PlantStates.ROTATION;
    static final Property<?> SHAPE_BOTTOM_MIDDLE_PRE_BOTTOM_PRE_TOP_TOP = PlantStates.PENTA;
    static final Property<?> TRANSITION_FALSE_TRUE = BlocksHelper.TRANSITION;
    static final Property<?> BOTTOM_EMPTY_MOSS_SAND = PlantStates.CACTUS_BOTTOM;
    static final Property<?> FULLNESS_0_1_2_3 = IntegerProperty.create("fullness", 0, 3);
    static final Property<?> AGE_0_1_2 = BlockStateProperties.AGE_2;
    static final Property<?> HALF_BOTTOM_TOP = new EcologicalBlock.StateNames("half", List.of("bottom", "top"));
    static final Property<?> OPEN_FALSE_TRUE = BooleanProperty.create("open");
    static final Property<?> TOP_FALSE_TRUE = PlantStates.TOP;
    static final Property<?> BOTTOM_FALSE_TRUE = BooleanProperty.create("bottom");
    static final Property<?> SHAPE_INNER_LEFT_INNER_RIGHT_OUTER_LEFT_OUTER_RIGHT_STRAIGHT = new EcologicalBlock.StateNames("shape", List.of("inner_left", "inner_right", "outer_left", "outer_right", "straight"));
    static final Property<?> SHAPE_BOTTOM_CORNER_E_CORNER_N_CORNER_S_CORNER_W_MIDDLE_SIDE_E_SIDE_N_SIDE_S_SIDE_W_TOP = new EcologicalBlock.StateNames("shape", List.of("bottom", "corner_e", "corner_n", "corner_s", "corner_w", "middle", "side_e", "side_n", "side_s", "side_w", "top"));
    static final Property<?> DESTRUCTED_FALSE_TRUE = BooleanProperty.create("destructed");
    static final Property<?> DOWN_FALSE_TRUE = BlockStateProperties.DOWN;
    static final Property<?> EAST_FALSE_TRUE = BlockStateProperties.EAST;
    static final Property<?> NORTH_FALSE_TRUE = BlockStateProperties.NORTH;
    static final Property<?> SOUTH_FALSE_TRUE = BlockStateProperties.SOUTH;
    static final Property<?> UP_FALSE_TRUE = BlockStateProperties.UP;
    static final Property<?> WEST_FALSE_TRUE = BlockStateProperties.WEST;
    static final Property<?> OFFSET_FALSE_TRUE = BooleanProperty.create("offset");
    static final Property<?> ROTATION_EAST_NORTH_RANDOM_SOUTH_WEST = new EcologicalBlock.StateNames("rotation", List.of("east", "north", "random", "south", "west"));
    static final Property<?> VISUAL_NORMAL_POOR_SEPIA = new EcologicalBlock.StateNames("visual", List.of("normal", "poor", "sepia"));
    static final Property<?> SHAPE_CENTER_CORNER_SIDE = new EcologicalBlock.StateNames("shape", List.of("center", "corner", "side"));
    static final Property<?> SHAPE_BOTTOM_END_MIDDLE_SIDE_BIG_E_SIDE_BIG_N_SIDE_BIG_S_SIDE_BIG_W_SIDE_SMALL_E_SIDE_SMALL_N_SIDE_SMALL_S_SIDE_SMALL_W_TOP = new EcologicalBlock.StateNames("shape", List.of("bottom", "end", "middle", "side_big_e", "side_big_n", "side_big_s", "side_big_w", "side_small_e", "side_small_n", "side_small_s", "side_small_w", "top"));
    static final Property<?> SHAPE_BIG_BOTTOM_BIG_MIDDLE_BIG_TOP_CENTER_BIG_TOP_SIDE_E_BIG_TOP_SIDE_N_BIG_TOP_SIDE_S_BIG_TOP_SIDE_W_MEDIUM_BOTTOM_MEDIUM_TOP_SMALL = new EcologicalBlock.StateNames("shape", List.of("big_bottom", "big_middle", "big_top_center", "big_top_side_e", "big_top_side_n", "big_top_side_s", "big_top_side_w", "medium_bottom", "medium_top", "small"));
    static final Property<?> SHAPE_END_MIDDLE = new EcologicalBlock.StateNames("shape", List.of("end", "middle"));
    static final class Shape0 extends EcologicalBlock {
        Shape0(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(FACING_DOWN_EAST_NORTH_SOUTH_UP_WEST);
        }
    }
    static final class Shape1 extends EcologicalBlock {
        Shape1(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(AXIS_X_Y_Z);
        }
    }
    static final class Shape2 extends EcologicalBlock {
        Shape2(String kind, String id) { super(kind, id); }
    }
    static final class Shape3 extends EcologicalBlock {
        Shape3(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(AGE_0_1_2_3);
        }
    }
    static final class Shape4 extends EcologicalBlock {
        Shape4(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(FACING_EAST_NORTH_SOUTH_WEST);
        }
    }
    static final class Shape5 extends EcologicalBlock {
        Shape5(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(SHAPE_BOTTOM_MIDDLE_TOP);
        }
    }
    static final class Shape6 extends EcologicalBlock {
        Shape6(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(NATURAL_FALSE_TRUE);
        }
    }
    static final class Shape7 extends EcologicalBlock {
        Shape7(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(ACTIVE_FALSE_TRUE);
        }
    }
    static final class Shape8 extends EcologicalBlock {
        Shape8(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(SMALL_FALSE_TRUE);
        }
    }
    static final class Shape9 extends EcologicalBlock {
        Shape9(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(DISTANCE_1_2_3_4_5_6_7, PERSISTENT_FALSE_TRUE, WATERLOGGED_FALSE_TRUE);
        }
    }
    static final class Shape10 extends EcologicalBlock {
        Shape10(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(FACING_EAST_NORTH_SOUTH_WEST, SHAPE_BOTTOM_MIDDLE_TOP);
        }
    }
    static final class Shape11 extends EcologicalBlock {
        Shape11(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(FACING_EAST_NORTH_SOUTH_WEST, LEAF_FALSE_TRUE, SHAPE_BOTTOM_MIDDLE_TOP, WATERLOGGED_FALSE_TRUE);
        }
    }
    static final class Shape12 extends EcologicalBlock {
        Shape12(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(IS_FLOOR_FALSE_TRUE, SIZE_0_1_2_3_4_5_6_7, WATERLOGGED_FALSE_TRUE);
        }
    }
    static final class Shape13 extends EcologicalBlock {
        Shape13(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(IS_FLOOR_FALSE_TRUE);
        }
    }
    static final class Shape14 extends EcologicalBlock {
        Shape14(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(COLOR_0_1_2_3_4_5_6_7);
        }
    }
    static final class Shape15 extends EcologicalBlock {
        Shape15(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(SHAPE_FLOWER_BIG_BOTTOM_FLOWER_BIG_TOP_FLOWER_SMALL_BOTTOM_FLOWER_SMALL_TOP_ROOTS_VINE);
        }
    }
    static final class Shape16 extends EcologicalBlock {
        Shape16(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(ACTIVE_FALSE_TRUE, WATERLOGGED_FALSE_TRUE);
        }
    }
    static final class Shape17 extends EcologicalBlock {
        Shape17(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(ROTATION_0_1_2_3, SHAPE_BOTTOM_MIDDLE_PRE_BOTTOM_PRE_TOP_TOP);
        }
    }
    static final class Shape18 extends EcologicalBlock {
        Shape18(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(TRANSITION_FALSE_TRUE);
        }
    }
    static final class Shape19 extends EcologicalBlock {
        Shape19(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(BOTTOM_EMPTY_MOSS_SAND, FACING_DOWN_EAST_NORTH_SOUTH_UP_WEST, SHAPE_BOTTOM_MIDDLE_TOP, WATERLOGGED_FALSE_TRUE);
        }
    }
    static final class Shape20 extends EcologicalBlock {
        Shape20(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(ACTIVE_FALSE_TRUE, FACING_EAST_NORTH_SOUTH_WEST, FULLNESS_0_1_2_3);
        }
    }
    static final class Shape21 extends EcologicalBlock {
        Shape21(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(FACING_DOWN_EAST_NORTH_SOUTH_UP_WEST, WATERLOGGED_FALSE_TRUE);
        }
    }
    static final class Shape22 extends EcologicalBlock {
        Shape22(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(AGE_0_1_2, FACING_DOWN_EAST_NORTH_SOUTH_UP_WEST, WATERLOGGED_FALSE_TRUE);
        }
    }
    static final class Shape23 extends EcologicalBlock {
        Shape23(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(FACING_EAST_NORTH_SOUTH_WEST, HALF_BOTTOM_TOP, OPEN_FALSE_TRUE);
        }
    }
    static final class Shape24 extends EcologicalBlock {
        Shape24(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(AXIS_X_Y_Z, WATERLOGGED_FALSE_TRUE);
        }
    }
    static final class Shape25 extends EcologicalBlock {
        Shape25(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(ROTATION_0_1_2_3, TOP_FALSE_TRUE);
        }
    }
    static final class Shape26 extends EcologicalBlock {
        Shape26(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(SIZE_0_1_2_3_4_5_6_7);
        }
    }
    static final class Shape27 extends EcologicalBlock {
        Shape27(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(BOTTOM_FALSE_TRUE);
        }
    }
    static final class Shape28 extends EcologicalBlock {
        Shape28(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(AGE_0_1_2, FACING_DOWN_EAST_NORTH_SOUTH_UP_WEST);
        }
    }
    static final class Shape29 extends EcologicalBlock {
        Shape29(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(FACING_EAST_NORTH_SOUTH_WEST, HALF_BOTTOM_TOP, SHAPE_INNER_LEFT_INNER_RIGHT_OUTER_LEFT_OUTER_RIGHT_STRAIGHT, WATERLOGGED_FALSE_TRUE);
        }
    }
    static final class Shape30 extends EcologicalBlock {
        Shape30(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(SHAPE_BOTTOM_CORNER_E_CORNER_N_CORNER_S_CORNER_W_MIDDLE_SIDE_E_SIDE_N_SIDE_S_SIDE_W_TOP);
        }
    }
    static final class Shape31 extends EcologicalBlock {
        Shape31(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(AGE_0_1_2_3, DESTRUCTED_FALSE_TRUE);
        }
    }
    static final class Shape32 extends EcologicalBlock {
        Shape32(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(DOWN_FALSE_TRUE, EAST_FALSE_TRUE, NORTH_FALSE_TRUE, SOUTH_FALSE_TRUE, UP_FALSE_TRUE, WEST_FALSE_TRUE);
        }
    }
    static final class Shape33 extends EcologicalBlock {
        Shape33(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(OFFSET_FALSE_TRUE, PERSISTENT_FALSE_TRUE, ROTATION_EAST_NORTH_RANDOM_SOUTH_WEST, SHAPE_BOTTOM_MIDDLE_TOP);
        }
    }
    static final class Shape34 extends EcologicalBlock {
        Shape34(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(SHAPE_BOTTOM_MIDDLE_TOP, VISUAL_NORMAL_POOR_SEPIA);
        }
    }
    static final class Shape35 extends EcologicalBlock {
        Shape35(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(FACING_EAST_NORTH_SOUTH_WEST, SHAPE_CENTER_CORNER_SIDE);
        }
    }
    static final class Shape36 extends EcologicalBlock {
        Shape36(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(SHAPE_BOTTOM_END_MIDDLE_SIDE_BIG_E_SIDE_BIG_N_SIDE_BIG_S_SIDE_BIG_W_SIDE_SMALL_E_SIDE_SMALL_N_SIDE_SMALL_S_SIDE_SMALL_W_TOP);
        }
    }
    static final class Shape37 extends EcologicalBlock {
        Shape37(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(TOP_FALSE_TRUE);
        }
    }
    static final class Shape38 extends EcologicalBlock {
        Shape38(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(AXIS_X_Y_Z, SHAPE_BOTTOM_MIDDLE_TOP);
        }
    }
    static final class Shape39 extends EcologicalBlock {
        Shape39(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(SHAPE_BIG_BOTTOM_BIG_MIDDLE_BIG_TOP_CENTER_BIG_TOP_SIDE_E_BIG_TOP_SIDE_N_BIG_TOP_SIDE_S_BIG_TOP_SIDE_W_MEDIUM_BOTTOM_MEDIUM_TOP_SMALL);
        }
    }
    static final class Shape40 extends EcologicalBlock {
        Shape40(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(UP_FALSE_TRUE);
        }
    }
    static final class Shape41 extends EcologicalBlock {
        Shape41(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(SHAPE_END_MIDDLE);
        }
    }
    static final class Shape42 extends EcologicalBlock {
        Shape42(String kind, String id) { super(kind, id); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(DISTANCE_1_2_3_4_5_6_7, FACING_DOWN_EAST_NORTH_SOUTH_UP_WEST, NATURAL_FALSE_TRUE, PERSISTENT_FALSE_TRUE, WATERLOGGED_FALSE_TRUE);
        }
    }
    static void register() {
        EcologicalBlock.register("betternether/willow_torch", dev.eotp.core.dimension.nether.BlockWillowTorch::new);
        dev.eotp.core.dimension.ecology.nativeblocks.BlockEntityHydrothermalVent.initialize();
        EcologicalBlock.register("betterend/umbrella_tree_cluster_empty", dev.eotp.core.dimension.ecology.nativeblocks.UmbrellaTreeClusterEmptyBlock::new);
        EcologicalBlock.register("betterend/amaranita_fur", () -> new dev.eotp.core.dimension.ecology.nativeblocks.FurBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.FERN).offsetType(Block.OffsetType.NONE).replaceable().mapColor(net.minecraft.world.level.material.MapColor.COLOR_CYAN).sound(net.minecraft.world.level.block.SoundType.WET_GRASS).lightLevel(state -> 15)));
        EcologicalBlock.register("betterend/blue_vine_fur", () -> new dev.eotp.core.dimension.ecology.nativeblocks.FurBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.FERN).offsetType(Block.OffsetType.NONE).replaceable().mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLUE).sound(net.minecraft.world.level.block.SoundType.GRASS).lightLevel(state -> 15)));
        EcologicalBlock.register("betterend/filalux_wings", dev.eotp.core.dimension.ecology.nativeblocks.FilaluxWingsBlock::new);
        EcologicalBlock.register("betterend/glowing_pillar_leaves", () -> new dev.eotp.core.dimension.ecology.nativeblocks.FurBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.FERN).offsetType(Block.OffsetType.NONE).replaceable().mapColor(net.minecraft.world.level.material.MapColor.COLOR_ORANGE).sound(net.minecraft.world.level.block.SoundType.GRASS).lightLevel(state -> 15)));
        EcologicalBlock.register("betterend/lucernia_outer_leaves", () -> new dev.eotp.core.dimension.ecology.nativeblocks.FurBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.FERN).offsetType(Block.OffsetType.NONE).replaceable().mapColor(net.minecraft.world.level.material.MapColor.COLOR_RED).sound(net.minecraft.world.level.block.SoundType.GRASS).lightLevel(state -> 0)));
        EcologicalBlock.register("betterend/mossy_glowshroom_fur", () -> new dev.eotp.core.dimension.ecology.nativeblocks.FurBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.FERN).offsetType(Block.OffsetType.NONE).replaceable().mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE).sound(net.minecraft.world.level.block.SoundType.WET_GRASS).lightLevel(state -> 15)));
        EcologicalBlock.register("betterend/small_jellyshroom", dev.eotp.core.dimension.ecology.nativeblocks.SmallJellyshroomBlock::new);
        EcologicalBlock.register("betterend/tenanea_outer_leaves", () -> new dev.eotp.core.dimension.ecology.nativeblocks.FurBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.FERN).offsetType(Block.OffsetType.NONE).replaceable().mapColor(net.minecraft.world.level.material.MapColor.COLOR_PINK).sound(net.minecraft.world.level.block.SoundType.GRASS).lightLevel(state -> 0)));
        EcologicalBlock.register("betternether/gloomsculk_crystal", dev.eotp.core.dimension.nether.BlockGloomsculkCrystal::new);
        EcologicalBlock.register("betterend/amaranita_hyphae", () -> new net.minecraft.world.level.block.RotatedPillarBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_PLANKS).mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_GREEN)));
        EcologicalBlock.register("betterend/amaranita_stem", () -> new net.minecraft.world.level.block.RotatedPillarBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_PLANKS).mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_GREEN)));
        EcologicalBlock.register("betterend/budding_smaragdant_crystal", dev.eotp.core.dimension.ecology.nativeblocks.BuddingSmaragdantCrystalBlock::new);
        EcologicalBlock.register("betterend/dragon_bone_block", () -> new net.minecraft.world.level.block.RotatedPillarBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BONE_BLOCK)));
        EcologicalBlock.register("betterend/smaragdant_crystal", () -> new net.minecraft.world.level.block.RotatedPillarBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.GLASS).strength(1F).lightLevel(state -> 15).sound(net.minecraft.world.level.block.SoundType.AMETHYST)));
        EcologicalBlock.register("betterend/amaranita_lantern", () -> new Block(Block.Properties.of().mapColor(net.minecraft.world.level.material.MapColor.WOOD).strength(1f).lightLevel(s -> 15).sound(net.minecraft.world.level.block.SoundType.SHROOMLIGHT)));
        EcologicalBlock.register("betterend/amber_grass", () -> new dev.eotp.core.dimension.ecology.nativeblocks.GroundFlora("#betterend:betterend/survives_on/amber_moss"));
        EcologicalBlock.register("betterend/bolux_mushroom", dev.eotp.core.dimension.ecology.nativeblocks.BoluxMushroomBlock::new);
        EcologicalBlock.register("betterend/bubble_coral", dev.eotp.core.dimension.ecology.nativeblocks.BubbleCoralBlock::new);
        EcologicalBlock.register("betterend/bushy_grass", () -> new dev.eotp.core.dimension.ecology.nativeblocks.GroundFlora("betterend:betterend/basic/pink_moss"));
        EcologicalBlock.register("betterend/cave_bush", () -> new Block(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES).mapColor(net.minecraft.world.level.material.MapColor.COLOR_MAGENTA).sound(net.minecraft.world.level.block.SoundType.GRASS)));
        EcologicalBlock.register("betterend/cave_grass", () -> new dev.eotp.core.dimension.ecology.nativeblocks.GroundFlora("betterend:betterend/basic/cave_moss"));
        EcologicalBlock.register("betterend/charnia_cyan", dev.eotp.core.dimension.ecology.nativeblocks.CharniaBlock::new);
        EcologicalBlock.register("betterend/charnia_green", dev.eotp.core.dimension.ecology.nativeblocks.CharniaBlock::new);
        EcologicalBlock.register("betterend/charnia_light_blue", dev.eotp.core.dimension.ecology.nativeblocks.CharniaBlock::new);
        EcologicalBlock.register("betterend/charnia_orange", dev.eotp.core.dimension.ecology.nativeblocks.CharniaBlock::new);
        EcologicalBlock.register("betterend/charnia_purple", dev.eotp.core.dimension.ecology.nativeblocks.CharniaBlock::new);
        EcologicalBlock.register("betterend/charnia_red", dev.eotp.core.dimension.ecology.nativeblocks.CharniaBlock::new);
        EcologicalBlock.register("betterend/chorus_grass", () -> new dev.eotp.core.dimension.ecology.nativeblocks.GroundFlora("betterend:betterend/basic/chorus_nylium"));
        EcologicalBlock.register("betterend/clawfern", () -> new dev.eotp.core.dimension.ecology.nativeblocks.GroundFlora("betterend:betterend/sangnum", "betterend:betterend/mossy_obsidian", "betterend:betterend/mossy_dragon_bone"));
        EcologicalBlock.register("betterend/end_lotus_flower", dev.eotp.core.dimension.ecology.nativeblocks.EndLotusFlowerBlock::new);
        EcologicalBlock.register("betterend/filalux_lantern", () -> new Block(Block.Properties.of().lightLevel(s -> 15).sound(net.minecraft.world.level.block.SoundType.WOOD)));
        EcologicalBlock.register("betterend/flamaea", dev.eotp.core.dimension.ecology.nativeblocks.FlamaeaBlock::new);
        EcologicalBlock.register("betterend/flammalix", dev.eotp.core.dimension.ecology.nativeblocks.FlammalixBlock::new);
        EcologicalBlock.register("betterend/globulagus", () -> new dev.eotp.core.dimension.ecology.nativeblocks.GroundFlora("betterend:betterend/sangnum", "betterend:betterend/mossy_obsidian", "betterend:betterend/mossy_dragon_bone"));
        EcologicalBlock.register("betterend/inflexia", () -> new dev.eotp.core.dimension.ecology.nativeblocks.GroundFlora("betterend:betterend/pallidium_full", "betterend:betterend/pallidium_heavy", "betterend:betterend/pallidium_thin", "betterend:betterend/pallidium_tiny"));
        EcologicalBlock.register("betterend/jellyshroom_bookshelf", () -> new Block(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BOOKSHELF)));
        EcologicalBlock.register("betterend/jungle_grass", () -> new dev.eotp.core.dimension.ecology.nativeblocks.GroundFlora("#betterend:ecology/wover/surfaces/soil"));
        EcologicalBlock.register("betterend/lacugrove_bookshelf", () -> new Block(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BOOKSHELF)));
        EcologicalBlock.register("betterend/lucernia_bookshelf", () -> new Block(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BOOKSHELF)));
        EcologicalBlock.register("betterend/mossy_glowshroom_bookshelf", () -> new Block(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BOOKSHELF)));
        EcologicalBlock.register("betterend/murkweed", dev.eotp.core.dimension.ecology.nativeblocks.MurkweedBlock::new);
        EcologicalBlock.register("betterend/needlegrass", dev.eotp.core.dimension.ecology.nativeblocks.NeedlegrassBlock::new);
        EcologicalBlock.register("betterend/pond_anemone", dev.eotp.core.dimension.ecology.nativeblocks.PondAnemoneBlock::new);
        EcologicalBlock.register("betterend/shadow_plant", () -> new dev.eotp.core.dimension.ecology.nativeblocks.GroundFlora("#betterend:betterend/survives_on/shadow_grass"));
        EcologicalBlock.register("betterend/small_amaranita_mushroom", dev.eotp.core.dimension.ecology.nativeblocks.SmallAmaranitaBlock::new);
        EcologicalBlock.register("betterend/tenanea_bookshelf", () -> new Block(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BOOKSHELF)));
        EcologicalBlock.register("betterend/terminite_bars", () -> new net.minecraft.world.level.block.IronBarsBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_BARS)));
        EcologicalBlock.register("betterend/thallasium_bars", () -> new net.minecraft.world.level.block.IronBarsBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_BARS)));
        EcologicalBlock.register("betterend/twisted_umbrella_moss", dev.eotp.core.dimension.ecology.nativeblocks.TwistedUmbrellaMossBlock::new);
        EcologicalBlock.register("betterend/umbrella_moss", dev.eotp.core.dimension.ecology.nativeblocks.UmbrellaMossBlock::new);
        EcologicalBlock.register("betterend/vent_bubble_column", dev.eotp.core.dimension.ecology.nativeblocks.VentBubbleColumnBlock::new);
        EcologicalBlock.register("betternether/black_bush", dev.eotp.core.dimension.nether.BlockBlackBush::new);
        EcologicalBlock.register("betternether/blue_crying_obsidian", dev.eotp.core.dimension.nether.BlueCryingObsidianBlock::new);
        EcologicalBlock.register("betternether/blue_obsidian", () -> new net.minecraft.world.level.block.Block(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OBSIDIAN)));
        EcologicalBlock.register("betternether/blue_obsidian_glass", dev.eotp.core.dimension.nether.BlockObsidianGlass::new);
        EcologicalBlock.register("betternether/blue_weeping_obsidian", dev.eotp.core.dimension.nether.BlueWeepingObsidianBlock::new);
        EcologicalBlock.register("betternether/bone_grass", () -> new dev.eotp.core.dimension.nether.NetherGroundGrass(true));
        EcologicalBlock.register("betternether/eyeball", dev.eotp.core.dimension.nether.BlockEyeball::new);
        EcologicalBlock.register("betternether/eyeball_small", dev.eotp.core.dimension.nether.BlockEyeballSmall::new);
        EcologicalBlock.register("betternether/geyser", dev.eotp.core.dimension.nether.BlockGeyser::new);
        EcologicalBlock.register("betternether/gloomgrass", () -> new dev.eotp.core.dimension.nether.NetherGroundGrass(true));
        EcologicalBlock.register("betternether/gray_mold", dev.eotp.core.dimension.nether.BlockGrayMold::new);
        EcologicalBlock.register("betternether/jungle_plant", () -> new dev.eotp.core.dimension.nether.NetherGroundGrass(false));
        EcologicalBlock.register("betternether/moss_cover", dev.eotp.core.dimension.nether.BlockMossCover::new);
        EcologicalBlock.register("betternether/nether_grass", () -> new dev.eotp.core.dimension.nether.NetherGroundGrass(false));
        EcologicalBlock.register("betternether/pale_gloomgrass", () -> new dev.eotp.core.dimension.nether.NetherGroundGrass(true));
        EcologicalBlock.register("betternether/red_mold", dev.eotp.core.dimension.nether.BlockRedMold::new);
        EcologicalBlock.register("betternether/rubeus_cone", dev.eotp.core.dimension.nether.BlockRubeusCone::new);
        EcologicalBlock.register("betternether/sepia_bone_grass", () -> new dev.eotp.core.dimension.nether.NetherGroundGrass(true));
        EcologicalBlock.register("betternether/soul_grass", dev.eotp.core.dimension.nether.BlockSoulGrass::new);
        EcologicalBlock.register("betternether/soul_lily_sapling", dev.eotp.core.dimension.nether.BlockSoulLilySapling::new);
        dev.eotp.core.dimension.nether.SoulVein.register();
        EcologicalBlock.register("betternether/soul_vein", dev.eotp.core.dimension.nether.SoulVein::new);
        EcologicalBlock.register("betternether/swamp_grass", () -> new dev.eotp.core.dimension.nether.NetherGroundGrass(false));
        EcologicalBlock.register("betternether/weeping_obsidian", dev.eotp.core.dimension.nether.VanillaWeepingObsidianBlock::new);
        EcologicalBlock.register("betterend/amber_root_seed", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndGarden.Berry("amber_moss"));
        EcologicalBlock.register("betterend/blossom_berry_seed", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndGarden.Berry("pink_moss"));
        EcologicalBlock.register("betterend/blue_vine_seed", dev.eotp.core.dimension.ecology.plants.GardenSeeds::blueVine);
        EcologicalBlock.register("betterend/cave_pumpkin_seed", dev.eotp.core.dimension.ecology.nativeblocks.CavePumpkinVineBlock::new);
        EcologicalBlock.register("betterend/chorus_mushroom_seed", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndGarden.Berry("chorus_nylium"));
        EcologicalBlock.register("betterend/end_lily_seed", dev.eotp.core.dimension.ecology.plants.GardenSeeds::lily);
        EcologicalBlock.register("betterend/end_lotus_seed", dev.eotp.core.dimension.ecology.plants.GardenSeeds::lotus);
        EcologicalBlock.register("betterend/glowing_pillar_seed", dev.eotp.core.dimension.ecology.plants.GardenSeeds::glowingPillar);
        EcologicalBlock.register("betterend/hydralux_sapling", dev.eotp.core.dimension.ecology.nativeblocks.EndGarden.WaterSeed::new);
        EcologicalBlock.register("betterend/lanceleaf_seed", dev.eotp.core.dimension.ecology.plants.GardenSeeds::lanceleaf);
        EcologicalBlock.register("betterend/shadow_berry", dev.eotp.core.dimension.ecology.nativeblocks.EndGarden.Berry::new);
        EcologicalBlock.register("betternether/agave", () -> new dev.eotp.core.dimension.nether.NetherAgedPlant(dev.eotp.core.dimension.nether.NetherAgedPlant.Kind.AGAVE));
        EcologicalBlock.register("betternether/black_apple", () -> new dev.eotp.core.dimension.nether.NetherAgedPlant(dev.eotp.core.dimension.nether.NetherAgedPlant.Kind.BLACK_APPLE));
        EcologicalBlock.register("betternether/feather_fern", () -> new dev.eotp.core.dimension.nether.NetherAgedPlant(dev.eotp.core.dimension.nether.NetherAgedPlant.Kind.FEATHER_FERN));
        EcologicalBlock.register("betternether/ink_bush", () -> new dev.eotp.core.dimension.nether.NetherAgedPlant(dev.eotp.core.dimension.nether.NetherAgedPlant.Kind.INK_BUSH));
        EcologicalBlock.register("betternether/magma_flower", () -> new dev.eotp.core.dimension.nether.NetherAgedPlant(dev.eotp.core.dimension.nether.NetherAgedPlant.Kind.MAGMA_FLOWER));
        EcologicalBlock.register("betternether/orange_mushroom", () -> new dev.eotp.core.dimension.nether.NetherAgedPlant(dev.eotp.core.dimension.nether.NetherAgedPlant.Kind.ORANGE_MUSHROOM));
        EcologicalBlock.register("betterend/aurant_polypore", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndWallMushroom(13));
        EcologicalBlock.register("betterend/bulb_moss", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndWallPlantBlock(net.minecraft.world.level.material.MapColor.TERRACOTTA_ORANGE, 12));
        EcologicalBlock.register("betterend/cyan_moss", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndWallPlantBlock(net.minecraft.world.level.material.MapColor.COLOR_CYAN, 0));
        EcologicalBlock.register("betterend/jellyshroom_ladder", () -> new net.minecraft.world.level.block.LadderBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.LADDER)));
        EcologicalBlock.register("betterend/jungle_fern", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndWallPlantBlock(net.minecraft.world.level.material.MapColor.COLOR_GREEN, 0));
        EcologicalBlock.register("betterend/mossy_glowshroom_ladder", () -> new net.minecraft.world.level.block.LadderBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.LADDER)));
        EcologicalBlock.register("betterend/purple_polypore", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndWallMushroom(13));
        EcologicalBlock.register("betterend/ruscus", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndWallPlantBlock(net.minecraft.world.level.material.MapColor.COLOR_RED, 0));
        EcologicalBlock.register("betterend/tail_moss", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndWallPlantBlock(net.minecraft.world.level.material.MapColor.COLOR_BLACK, 0));
        EcologicalBlock.register("betterend/tube_worm", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndUnderwaterWallPlantBlock(net.minecraft.world.level.material.MapColor.TERRACOTTA_BROWN));
        EcologicalBlock.register("betterend/twisted_moss", () -> new dev.eotp.core.dimension.ecology.nativeblocks.EndWallPlantBlock(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE, 0));
        EcologicalBlock.register("betternether/jungle_moss", () -> new dev.eotp.core.dimension.nether.BlockPlantWall(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_GREEN));
        EcologicalBlock.register("betternether/lucis_spore", dev.eotp.core.dimension.nether.BlockLucisSpore::new);
        EcologicalBlock.register("betterend/blue_vine", dev.eotp.core.dimension.ecology.nativeblocks.BlueVineBlock::new);
        EcologicalBlock.register("betterend/bulb_vine", dev.eotp.core.dimension.ecology.nativeblocks.BulbVineBlock::new);
        EcologicalBlock.register("betterend/bulb_vine_seed",dev.eotp.core.dimension.end.BulbVineSeed::new);
        EcologicalBlock.register("betterend/mossy_dragon_bone",dev.eotp.core.dimension.end.MossyDragonBoneBlock::new);
        EcologicalBlock.register("betterend/dense_vine", () -> new dev.eotp.core.dimension.ecology.nativeblocks.BaseVineBlock(15, true));
        EcologicalBlock.register("betterend/end_lily", dev.eotp.core.dimension.ecology.nativeblocks.EndLilyBlock::new);
        EcologicalBlock.register("betterend/filalux", dev.eotp.core.dimension.ecology.nativeblocks.FilaluxBlock::new);
        EcologicalBlock.register("betterend/glowing_pillar_roots", dev.eotp.core.dimension.ecology.nativeblocks.GlowingPillarRootsBlock::new);
        EcologicalBlock.register("betterend/jungle_vine", dev.eotp.core.dimension.ecology.nativeblocks.BaseVineBlock::new);
        EcologicalBlock.register("betterend/large_amaranita_mushroom", dev.eotp.core.dimension.ecology.nativeblocks.LargeAmaranitaBlock::new);
        EcologicalBlock.register("betterend/magnula", dev.eotp.core.dimension.ecology.nativeblocks.BaseVineBlock::new);
        EcologicalBlock.register("betterend/rubinea", dev.eotp.core.dimension.ecology.nativeblocks.BaseVineBlock::new);
        EcologicalBlock.register("betterend/tenanea_flowers", dev.eotp.core.dimension.ecology.nativeblocks.TenaneaFlowersBlock::new);
        EcologicalBlock.register("betterend/twisted_vine", dev.eotp.core.dimension.ecology.nativeblocks.BaseVineBlock::new);
        EcologicalBlock.register("betternether/anchor_tree_vine", dev.eotp.core.dimension.nether.BlockAnchorTreeVine::new);
        EcologicalBlock.register("betternether/eye_vine", dev.eotp.core.dimension.nether.BlockEyeVine::new);
        EcologicalBlock.register("betternether/giant_mold", dev.eotp.core.dimension.nether.BlockGiantMold::new);
        EcologicalBlock.register("betternether/golden_lumabus_vine", () -> new dev.eotp.core.dimension.nether.BlockLumabusVine(net.minecraft.world.level.material.MapColor.COLOR_YELLOW, "betternether:betternether/golden_lumabus_seed"));
        EcologicalBlock.register("betternether/lumabus_vine", () -> new dev.eotp.core.dimension.nether.BlockLumabusVine(net.minecraft.world.level.material.MapColor.COLOR_CYAN, "betternether:betternether/lumabus_seed"));
        EcologicalBlock.register("betternether/neon_equisetum", dev.eotp.core.dimension.nether.BlockNeonEquisetum::new);
        EcologicalBlock.register("betternether/red_large_mushroom", dev.eotp.core.dimension.nether.BlockRedLargeMushroom::new);
        EcologicalBlock.register("betternether/smoker", dev.eotp.core.dimension.nether.BlockSmoker::new);
        EcologicalBlock.register("betternether/stalagnate_trunk", dev.eotp.core.dimension.nether.BlockStalagnate::new);
        EcologicalBlock.register("betternether/whispering_gourd_vine", dev.eotp.core.dimension.nether.WhisperingGourdVine::new);
        EcologicalBlock.register("betternether/willow_trunk", dev.eotp.core.dimension.nether.BlockWillowTrunk::new);
        EcologicalBlock.register("betterend/blue_vine_lantern", dev.eotp.core.dimension.ecology.nativeblocks.BlueVineLanternBlock::new);
        EcologicalBlock.register("betterend/glowing_pillar_luminophor", dev.eotp.core.dimension.ecology.nativeblocks.GlowingPillarLuminophorBlock::new);
        EcologicalBlock.register("betterend/umbrella_tree_cluster", dev.eotp.core.dimension.ecology.nativeblocks.UmbrellaTreeClusterBlock::new);
        EcologicalBlock.register("betterend/brimstone", dev.eotp.core.dimension.ecology.nativeblocks.BrimstoneBlock::new);
        EcologicalBlock.register("betterend/cave_pumpkin", dev.eotp.core.dimension.ecology.nativeblocks.CavePumpkinBlock::new);
        EcologicalBlock.register("betterend/dragon_tree_leaves", () -> new net.minecraft.world.level.block.LeavesBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES)));
        EcologicalBlock.register("betterend/lacugrove_leaves", () -> new net.minecraft.world.level.block.LeavesBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES)));
        EcologicalBlock.register("betterend/lucernia_leaves", () -> new net.minecraft.world.level.block.LeavesBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES)));
        EcologicalBlock.register("betterend/pythadendron_leaves", () -> new net.minecraft.world.level.block.LeavesBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES)));
        EcologicalBlock.register("betterend/tenanea_leaves", () -> new net.minecraft.world.level.block.LeavesBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES)));
        EcologicalBlock.register("betternether/anchor_tree_leaves", () -> new dev.eotp.core.dimension.nether.StaticNetherLeaves(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES)));
        EcologicalBlock.register("betternether/gloomwood_bleached_leaves", () -> new dev.eotp.core.dimension.nether.StaticNetherLeaves(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES)));
        EcologicalBlock.register("betternether/gloomwood_leaves", () -> new dev.eotp.core.dimension.nether.StaticNetherLeaves(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES)));
        EcologicalBlock.register("betternether/nether_sakura_leaves", dev.eotp.core.dimension.nether.BlockNetherSakuraLeaves::new);
        EcologicalBlock.register("betternether/rubeus_leaves", () -> new net.minecraft.world.level.block.LeavesBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.OAK_LEAVES).mapColor(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_BLUE)));
        EcologicalBlock.register("betterend/end_lotus_leaf", dev.eotp.core.dimension.ecology.nativeblocks.EndLotusLeafBlock::new);
        EcologicalBlock.register("betterend/end_lotus_stem", dev.eotp.core.dimension.ecology.nativeblocks.EndLotusStemBlock::new);
        EcologicalBlock.register("betterend/end_stone_stalactite", () -> new dev.eotp.core.dimension.ecology.nativeblocks.StalactiteBlock.Stone(net.minecraft.world.level.block.Blocks.END_STONE));
        EcologicalBlock.register("betterend/end_stone_stalactite_cavemoss", () -> new dev.eotp.core.dimension.ecology.nativeblocks.StalactiteBlock.Stone(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.END_STONE).mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE).noOcclusion()));
        EcologicalBlock.register("betterend/helix_tree_leaves", dev.eotp.core.dimension.ecology.nativeblocks.HelixTreeLeavesBlock::new);
        EcologicalBlock.register("betterend/jellyshroom_cap_purple", () -> new dev.eotp.core.dimension.ecology.nativeblocks.JellyshroomCapBlock(217,142,255,164,0,255));
        EcologicalBlock.register("betterend/umbrella_tree_membrane", dev.eotp.core.dimension.ecology.nativeblocks.UmbrellaTreeMembraneBlock::new);
        EcologicalBlock.register("betterend/hydralux", dev.eotp.core.dimension.ecology.nativeblocks.HydraluxBlock::new);
        EcologicalBlock.register("betterend/hydrothermal_vent", dev.eotp.core.dimension.ecology.nativeblocks.HydrothermalVentBlock::new);
        EcologicalBlock.register("betterend/lanceleaf", dev.eotp.core.dimension.ecology.nativeblocks.LanceleafBlock::new);
        EcologicalBlock.register("betterend/mossy_glowshroom_cap", dev.eotp.core.dimension.ecology.nativeblocks.MossyGlowshroomCapBlock::new);
        EcologicalBlock.register("betterend/neon_cactus", dev.eotp.core.dimension.ecology.nativeblocks.NeonCactusPlantBlock::new);
        EcologicalBlock.register("betterend/smaragdant_crystal_shard", dev.eotp.core.dimension.ecology.nativeblocks.SmaragdantCrystalShardBlock::new);
        EcologicalBlock.register("betterend/sulphur_crystal", dev.eotp.core.dimension.ecology.nativeblocks.SulphurCrystalBlock::new);
        EcologicalBlock.register("betterend/terminite_trapdoor", () -> new net.minecraft.world.level.block.TrapDoorBlock(net.minecraft.world.level.block.state.properties.BlockSetType.IRON, net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.IRON_TRAPDOOR)));
        EcologicalBlock.register("betterend/thallasium_chain", () -> new net.minecraft.world.level.block.ChainBlock(net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.CHAIN)));
        EcologicalBlock.register("betterend/twisted_umbrella_moss_tall", dev.eotp.core.dimension.ecology.nativeblocks.TwistedUmbrellaMossTallBlock::new);
        EcologicalBlock.register("betterend/umbrella_moss_tall", dev.eotp.core.dimension.ecology.nativeblocks.UmbrellaMossTallBlock::new);
        EcologicalBlock.register("betternether/basalt_stalactite", () -> new dev.eotp.core.dimension.nether.BlockStalactite(net.minecraft.world.level.block.Blocks.BASALT));
        EcologicalBlock.register("betternether/blackstone_stalactite", () -> new dev.eotp.core.dimension.nether.BlockStalactite(net.minecraft.world.level.block.Blocks.BLACKSTONE));
        EcologicalBlock.register("betternether/bone_stalactite", () -> new dev.eotp.core.dimension.nether.BlockStalactite(net.minecraft.world.level.block.Blocks.BONE_BLOCK));
        EcologicalBlock.register("betternether/netherrack_stalactite", () -> new dev.eotp.core.dimension.nether.BlockStalactite(net.minecraft.world.level.block.Blocks.NETHERRACK));
        EcologicalBlock.register("betternether/blooming_vine", () -> new dev.eotp.core.dimension.ecology.nativeblocks.BaseSimpleVineBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.VINE).mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK).instabreak(),27,1));
        EcologicalBlock.register("betternether/gloomsculk_vine", () -> new dev.eotp.core.dimension.ecology.nativeblocks.BaseSimpleVineBlock(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.VINE).mapColor(net.minecraft.world.level.material.MapColor.COLOR_BLACK).instabreak(),27,1));
        EcologicalBlock.register("betternether/bone_mushroom", dev.eotp.core.dimension.nether.BlockBoneMushroom::new);
        EcologicalBlock.register("betternether/bone_stairs", () -> new net.minecraft.world.level.block.StairBlock(net.minecraft.world.level.block.Blocks.BONE_BLOCK.defaultBlockState(),net.minecraft.world.level.block.state.BlockBehaviour.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.BONE_BLOCK)));
        EcologicalBlock.register("betternether/brown_large_mushroom", dev.eotp.core.dimension.nether.BlockBrownLargeMushroom::new);
        EcologicalBlock.register("betternether/egg_plant", dev.eotp.core.dimension.nether.BlockEggPlant::new);
        EcologicalBlock.register("betternether/giant_lucis", dev.eotp.core.dimension.nether.BlockGiantLucis::new);
        EcologicalBlock.register("betternether/gloomwisp_vine", () -> new dev.eotp.core.dimension.nether.BlockGloomwispVine(Block.Properties.ofFullCopy(net.minecraft.world.level.block.Blocks.WARPED_ROOTS).lightLevel(state->5).randomTicks()));
        EcologicalBlock.register("betternether/jellyfish_mushroom", dev.eotp.core.dimension.nether.BlockJellyfishMushroom::new);
        EcologicalBlock.register("betternether/lucis_mushroom", dev.eotp.core.dimension.nether.BlockLucisMushroom::new);
        EcologicalBlock.register("betternether/mushroom_fir_trunk", dev.eotp.core.dimension.nether.BlockMushroomFir::new);
        EcologicalBlock.register("betternether/nether_cactus", dev.eotp.core.dimension.nether.BlockNetherCactus::new);
        EcologicalBlock.register("betternether/nether_reed_stem", dev.eotp.core.dimension.nether.BlockNetherReed::new);
        EcologicalBlock.register("betternether/rubeus_bark", () -> new dev.eotp.core.dimension.nether.RubeusPillar("betternether:betternether/basic/rubeus_stripped_bark"));
        EcologicalBlock.register("betternether/rubeus_log", () -> new dev.eotp.core.dimension.nether.RubeusPillar("betternether:betternether/basic/rubeus_stripped_log"));
        EcologicalBlock.register("betternether/soul_lily", dev.eotp.core.dimension.nether.BlockSoulLily::new);
        EcologicalBlock.register("betternether/soul_sandstone", dev.eotp.core.dimension.nether.BlockSoulSandstone::new);
        EcologicalBlock.register("betternether/willow_branch", dev.eotp.core.dimension.nether.BlockWillowBranch::new);
        EcologicalBlock.register("betternether/willow_leaves", dev.eotp.core.dimension.nether.BlockWillowLeaves::new);
    }
}
