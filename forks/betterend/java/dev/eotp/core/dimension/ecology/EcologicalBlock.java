package dev.eotp.core.dimension.ecology;

import dev.eotp.core.dimension.ForkContent;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class EcologicalBlock extends Block {
    static final class StateNames extends Property<String> {
        private final List<String> names;
        StateNames(String name, List<String> names) {
            super(name, String.class);
            this.names = List.copyOf(names);
        }
        @Override public Collection<String> getPossibleValues() { return names; }
        @Override public Optional<String> getValue(String name) { return names.contains(name) ? Optional.of(name) : Optional.empty(); }
        @Override public String getName(String value) { return value; }
    }

    private final String kind;
    private final String path;
    private static boolean solidStone(String id) {
        return id.contains("obsidian") || id.endsWith("/budding_smaragdant_crystal") || id.endsWith("/hydrothermal_vent")
                || id.endsWith("/smoker") || id.endsWith("/geyser");
    }
    private static boolean woody(String id) {
        return id.endsWith("_trunk") || id.endsWith("_hyphae") || id.endsWith("_branch") || id.endsWith("_bookshelf");
    }
    private static BlockBehaviour.Properties properties(String kind, String id) {
        Block base = switch (kind) {
            case "terrain", "spike" -> Blocks.END_STONE;
            case "log" -> Blocks.OAK_LOG;
            case "canopy" -> Blocks.OAK_LEAVES;
            case "aquatic" -> Blocks.SEAGRASS;
            default -> Blocks.FERN;
        };
        if (woody(id)) base = id.endsWith("_bookshelf") ? Blocks.BOOKSHELF : Blocks.OAK_LOG;
        else if (solidStone(id)) base = id.contains("obsidian") ? Blocks.OBSIDIAN : Blocks.END_STONE;
        else if (id.endsWith("_bars")) base = Blocks.IRON_BARS;
        else if (id.endsWith("_chain")) base = Blocks.CHAIN;
        else if (id.contains("lantern")) base = Blocks.SHROOMLIGHT;
        var properties = BlockBehaviour.Properties.ofFullCopy(base);
        if (base == Blocks.OAK_LOG) properties.mapColor(net.minecraft.world.level.material.MapColor.WOOD);
        if (base == Blocks.FERN || base == Blocks.SEAGRASS) properties.noOcclusion().noCollission();
        if (id.contains("luminophor") || id.contains("lantern")) properties.lightLevel(s -> 15);
        return properties;
    }

    EcologicalBlock(String kind, String id) {
        super(properties(kind, id));
        this.kind = kind;
        this.path = id;
        var state = stateDefinition.any();
        if (state.hasProperty(BlockStateProperties.WATERLOGGED))
            state = state.setValue(BlockStateProperties.WATERLOGGED, kind.equals("aquatic"));
        if (state.hasProperty(BlockStateProperties.DISTANCE)) state=state.setValue(BlockStateProperties.DISTANCE,7);
        if (id.endsWith("/smaragdant_crystal_shard")) state=state.setValue(BlockStateProperties.FACING,Direction.UP);
        registerDefaultState(state);
    }
    public static void initialize() { EcologyPalette.register(); }
    static void register(String id, Supplier<Block> supplier) {
        var block = ForkContent.BLOCKS.register(id, supplier);
        if (id.equals("betterend/flamaea")) ForkContent.ITEMS.register(id, () -> new net.minecraft.world.item.PlaceOnWaterBlockItem(block.get(), new net.minecraft.world.item.Item.Properties()));
        else if (!id.equals("betternether/black_apple")) ForkContent.ITEMS.registerSimpleBlockItem(block);
    }
    @Override protected FluidState getFluidState(BlockState state) {
        if ("aquatic".equals(kind) || state.getOptionalValue(BlockStateProperties.WATERLOGGED).orElse(false))
            return Fluids.WATER.getSource(false);
        return super.getFluidState(state);
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
            LevelAccessor level, BlockPos pos, BlockPos adjacent) {
        if (!getFluidState(state).isEmpty()) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, side, neighbor, level, pos, adjacent);
    }
    @Override protected boolean canSurvive(BlockState s, net.minecraft.world.level.LevelReader world, BlockPos pos) {
        if (kind == null) return true;
        if ("aquatic".equals(kind)) return !world.getBlockState(pos.below()).canBeReplaced();
        if (path.startsWith("betterend/")) {
            if (path.endsWith("_vine") && s.hasProperty(BlocksHelper.SHAPE))
                return !world.getBlockState(pos.above()).canBeReplaced() || world.getBlockState(pos.above()).is(this);
            if ("crop".equals(kind) && path.endsWith("/cave_pumpkin_seed")) return !world.getBlockState(pos.above()).canBeReplaced();
            if (s.hasProperty(PlantStates.TOP) && s.getValue(PlantStates.TOP)) return world.getBlockState(pos.below()).is(this);
            if (groundPlant(path) || "crop".equals(kind)) return !world.getBlockState(pos.below()).canBeReplaced();
        }
        return super.canSurvive(s,world,pos);
    }
    private static boolean groundPlant(String path) {
        return switch (path.substring(path.indexOf('/')+1)) {
            case "inflexia","flamaea","bolux_mushroom","shadow_plant","twisted_umbrella_moss","clawfern",
                 "flammalix","chorus_grass","murkweed","amber_grass","small_amaranita_mushroom","jungle_grass",
                 "bushy_grass","globulagus","umbrella_moss","needlegrass","twisted_umbrella_moss_tall","umbrella_moss_tall","cave_grass" -> true;
            default -> false;
        };
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        if (path != null && (solidStone(path) || woody(path) || path.contains("lantern")))
            return super.getShape(state,level,pos,context);
        return switch (kind) {
            case "plant", "crop", "aquatic" -> Block.box(2,0,2,14,13,14);
            case "hanging" -> Block.box(2,2,2,14,16,14);
            default -> super.getShape(state, level, pos, context);
        };
    }
}
