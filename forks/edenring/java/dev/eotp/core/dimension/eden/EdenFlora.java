package dev.eotp.core.dimension.eden;
import java.util.*;
import dev.eotp.core.dimension.ForkContent;
import dev.eotp.core.dimension.eden.blocks.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.neoforged.neoforge.registries.DeferredBlock;
public final class EdenFlora {
    private static boolean supportsIslandPlant(net.minecraft.world.level.block.state.BlockState soil) {
        return soil.getBlock() instanceof GrassBlock || soil.getBlock() instanceof MossyStoneBlock || soil.is(net.minecraft.tags.BlockTags.DIRT) || soil.is(Blocks.FARMLAND);
    }
    private static final class EdenTallPlant extends DoublePlantBlock {
        EdenTallPlant(Properties properties){super(properties);}
        @Override protected boolean mayPlaceOn(net.minecraft.world.level.block.state.BlockState soil,net.minecraft.world.level.BlockGetter level,net.minecraft.core.BlockPos pos){
            return supportsIslandPlant(soil);
        }
    }
    private static class EdenPlant extends BushBlock implements BonemealableBlock {
        private static final com.mojang.serialization.MapCodec<EdenPlant> CODEC = simpleCodec(EdenPlant::new);
        EdenPlant(Properties properties) {super(properties);}
        @Override protected boolean mayPlaceOn(net.minecraft.world.level.block.state.BlockState soil,net.minecraft.world.level.BlockGetter world,net.minecraft.core.BlockPos pos) {
            return supportsIslandPlant(soil);
        }
        @Override public net.minecraft.world.phys.shapes.VoxelShape getShape(net.minecraft.world.level.block.state.BlockState s,net.minecraft.world.level.BlockGetter w,net.minecraft.core.BlockPos p,net.minecraft.world.phys.shapes.CollisionContext ctx) { return Block.box(2,0,2,14,13,14); }
        @Override public boolean isValidBonemealTarget(net.minecraft.world.level.LevelReader world,net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState s){return true;}
        @Override public boolean isBonemealSuccess(net.minecraft.world.level.Level world,net.minecraft.util.RandomSource random,net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState s){return true;}
        @Override public void performBonemeal(net.minecraft.server.level.ServerLevel world,net.minecraft.util.RandomSource random,net.minecraft.core.BlockPos pos,net.minecraft.world.level.block.state.BlockState s){
            if(this==MYCOTIC_GRASS.get()){
                if (world.isEmptyBlock(pos.above())) {
                    var lower = TALL_MYCOTIC_GRASS.get().defaultBlockState();
                    var upper = lower.setValue(DoublePlantBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
                    world.setBlock(pos.above(), upper, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                    world.setBlockAndUpdate(pos, lower);
                }
            }else{
                var center=pos.getCenter();
                world.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(world,center.x,center.y,center.z,new net.minecraft.world.item.ItemStack(this)));
            }
        }
        @Override protected com.mojang.serialization.MapCodec<EdenPlant> codec() {return CODEC;}
    }
    public static final DeferredBlock<Block> EDEN_GRASS = ForkContent.BLOCKS.register("edenring/eden_grass", () -> new EdenGrassBlock());
    public static final DeferredBlock<Block> EDEN_MYCELIUM = ForkContent.BLOCKS.register("edenring/eden_mycelium", () -> new TexturedTerrainBlock());
    public static final DeferredBlock<Block> PULSE_TREE = ForkContent.BLOCKS.register("edenring/pulse_tree", () -> new PulseTreeBlock());
    public static final DeferredBlock<Block> PULSE_TREE_SAPLING = ForkContent.BLOCKS.register("edenring/pulse_tree_sapling", () -> new SaplingBlock(new TreeGrower("edenring:edenring/pulse_tree", Optional.empty(), Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, EdenDevices.id("pulse_tree"))), Optional.empty()), Properties.ofFullCopy(Blocks.OAK_SAPLING)));
    public static final DeferredBlock<Block> MYCOTIC_GRASS = ForkContent.BLOCKS.register("edenring/mycotic_grass", () -> new EdenPlant(Properties.ofFullCopy(Blocks.SHORT_GRASS)));
    public static final DeferredBlock<Block> GOLDEN_GRASS = ForkContent.BLOCKS.register("edenring/golden_grass", () -> new EdenPlant(Properties.ofFullCopy(Blocks.SHORT_GRASS)));
    public static final DeferredBlock<Block> COPPER_GRASS = ForkContent.BLOCKS.register("edenring/copper_grass", () -> new EdenPlant(Properties.ofFullCopy(Blocks.SHORT_GRASS)));
    public static final DeferredBlock<Block> IRON_GRASS = ForkContent.BLOCKS.register("edenring/iron_grass", () -> new EdenPlant(Properties.ofFullCopy(Blocks.SHORT_GRASS)));
    public static final DeferredBlock<Block> GOLD_GRASS = ForkContent.BLOCKS.register("edenring/gold_grass", () -> new EdenPlant(Properties.ofFullCopy(Blocks.SHORT_GRASS)));
    public static final DeferredBlock<Block> LONLIX = ForkContent.BLOCKS.register("edenring/lonlix", () -> new EdenPlant(Properties.ofFullCopy(Blocks.SHORT_GRASS)));
    public static final DeferredBlock<Block> TALL_MYCOTIC_GRASS = ForkContent.BLOCKS.register("edenring/tall_mycotic_grass", () -> new EdenTallPlant(Properties.ofFullCopy(Blocks.TALL_GRASS)));
    public static final DeferredBlock<Block> TALL_COPPER_GRASS = ForkContent.BLOCKS.register("edenring/tall_copper_grass", () -> new EdenTallPlant(Properties.ofFullCopy(Blocks.TALL_GRASS)));
    public static final DeferredBlock<Block> TALL_IRON_GRASS = ForkContent.BLOCKS.register("edenring/tall_iron_grass", () -> new EdenTallPlant(Properties.ofFullCopy(Blocks.TALL_GRASS)));
    public static final DeferredBlock<Block> TALL_GOLD_GRASS = ForkContent.BLOCKS.register("edenring/tall_gold_grass", () -> new EdenTallPlant(Properties.ofFullCopy(Blocks.TALL_GRASS)));
    public static final DeferredBlock<Block> VIOLUM = ForkContent.BLOCKS.register("edenring/violum", () -> new EdenTallPlant(Properties.ofFullCopy(Blocks.TALL_GRASS)));
    public static final DeferredBlock<Block> EDEN_MOSS = ForkContent.BLOCKS.register("edenring/eden_moss", () -> new EdenMossBlock());
    public static final DeferredBlock<Block> PARIGNUM = ForkContent.BLOCKS.register("edenring/parignum", () -> new SixSidePlant(Properties.ofFullCopy(Blocks.VINE)));
    public static final DeferredBlock<Block> AQUATUS_BLOCK = ForkContent.BLOCKS.register("edenring/aquatus_block", () -> new RotatedPillarBlock(Properties.ofFullCopy(Blocks.OAK_PLANKS).sound(SoundType.WART_BLOCK)));
    public static final DeferredBlock<Block> AQUATUS_SAPLING = ForkContent.BLOCKS.register("edenring/aquatus_sapling", () -> new AquatusSapling(new TreeGrower("edenring:edenring/aquatus", Optional.empty(), Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, EdenDevices.id("aquatus"))), Optional.empty())));
    public static final DeferredBlock<Block> AQUATUS_ROOTS = ForkContent.BLOCKS.register("edenring/aquatus_roots", () -> new AquatusRootsBlock());
    public static final DeferredBlock<Block> EDEN_VINE = ForkContent.BLOCKS.register("edenring/eden_vine", () -> new EdenVineBlock());
    public static final DeferredBlock<Block> AURITIS_LEAVES = ForkContent.BLOCKS.register("edenring/auritis_leaves", () -> new AuritisLeavesBlock());
    public static final DeferredBlock<Block> AURITIS_SAPLING = ForkContent.BLOCKS.register("edenring/auritis_sapling", () -> new SaplingBlock(new TreeGrower("edenring:edenring/auritis_tree", Optional.empty(), Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE, EdenDevices.id("auritis_tree"))), Optional.empty()), Properties.ofFullCopy(Blocks.OAK_SAPLING)));
    public static final DeferredBlock<Block> BRAIN_TREE_BLOCK_IRON = ForkContent.BLOCKS.register("edenring/brain_tree_block_iron", () -> new BrainTreeBlock(net.minecraft.world.level.material.MapColor.COLOR_LIGHT_GRAY));
    public static final DeferredBlock<Block> BRAIN_TREE_BLOCK_COPPER = ForkContent.BLOCKS.register("edenring/brain_tree_block_copper", () -> new BrainTreeBlock(net.minecraft.world.level.material.MapColor.COLOR_ORANGE));
    public static final DeferredBlock<Block> BRAIN_TREE_BLOCK_GOLD = ForkContent.BLOCKS.register("edenring/brain_tree_block_gold", () -> new BrainTreeBlock(net.minecraft.world.level.material.MapColor.GOLD));
    public static final DeferredBlock<Block> LIMPHIUM = ForkContent.BLOCKS.register("edenring/limphium", LimphiumBlock::new);
    public static final DeferredBlock<Block> LIMPHIUM_SAPLING = ForkContent.BLOCKS.register("edenring/limphium_sapling", LimphiumSapling::new);
    public static final DeferredBlock<Block> BALLOON_MUSHROOM_BLOCK = ForkContent.BLOCKS.register("edenring/balloon_mushroom_block", () -> new BalloonMushroomBlock());
    public static final DeferredBlock<Block> BALLOON_MUSHROOM_STEM = ForkContent.BLOCKS.register("edenring/balloon_mushroom_stem", () -> new BalloonMushroomStemBlock());
    public static final DeferredBlock<Block> BALLOON_MUSHROOM_BRANCH = ForkContent.BLOCKS.register("edenring/balloon_mushroom_branch", () -> new BranchBlock(BALLOON_MUSHROOM_STEM.get()));
    public static final DeferredBlock<Block> BALLOON_MUSHROOM_HYMENOPHORE = ForkContent.BLOCKS.register("edenring/balloon_mushroom_hymenophore", () -> new ShadedVineBlock());
    public static final DeferredBlock<Block> BALLOON_MUSHROOM_SMALL = ForkContent.BLOCKS.register("edenring/balloon_mushroom_small", () -> new BalloonMushroomSmallBlock());
    public static final DeferredBlock<Block> TALL_BALLOON_MUSHROOM = ForkContent.BLOCKS.register("edenring/tall_balloon_mushroom", () -> new TallBalloonMushroom());
    public static final DeferredBlock<Block> MOSSY_STONE = ForkContent.BLOCKS.register("edenring/mossy_stone", () -> new MossyStoneBlock());
    public static final DeferredBlock<Block> VOLVOX_BLOCK = ForkContent.BLOCKS.register("edenring/volvox_block", () -> new net.minecraft.world.level.block.SlimeBlock(Properties.ofFullCopy(Blocks.SLIME_BLOCK).destroyTime(0.5F)));
    public static final DeferredBlock<Block> SYMBIOTIC_MOLD = ForkContent.BLOCKS.register("edenring/symbiotic_mold", () -> new CeilPlantBlock(Properties.ofFullCopy(Blocks.WARPED_ROOTS).offsetType(net.minecraft.world.level.block.state.BlockBehaviour.OffsetType.NONE)));
    public static final DeferredBlock<Block> SYMBIOTIC_MOLD_EMISSIVE = ForkContent.BLOCKS.register("edenring/symbiotic_mold_emissive", () -> new CeilPlantBlock(Properties.ofFullCopy(Blocks.WARPED_ROOTS).offsetType(net.minecraft.world.level.block.state.BlockBehaviour.OffsetType.NONE).lightLevel(state -> 13)));
    public static final List<DeferredBlock<Block>> ALL = List.of(MOSSY_STONE, VOLVOX_BLOCK, SYMBIOTIC_MOLD, SYMBIOTIC_MOLD_EMISSIVE, TALL_BALLOON_MUSHROOM, BALLOON_MUSHROOM_SMALL, BALLOON_MUSHROOM_HYMENOPHORE, BALLOON_MUSHROOM_BRANCH, BALLOON_MUSHROOM_STEM, BALLOON_MUSHROOM_BLOCK, LIMPHIUM_SAPLING, BRAIN_TREE_BLOCK_GOLD, BRAIN_TREE_BLOCK_COPPER, BRAIN_TREE_BLOCK_IRON, AURITIS_SAPLING, AURITIS_LEAVES, EDEN_VINE, AQUATUS_SAPLING, AQUATUS_BLOCK, PARIGNUM, EDEN_MOSS, EDEN_GRASS, EDEN_MYCELIUM, PULSE_TREE, PULSE_TREE_SAPLING, MYCOTIC_GRASS, GOLDEN_GRASS, COPPER_GRASS, IRON_GRASS, GOLD_GRASS, LONLIX, TALL_MYCOTIC_GRASS, TALL_COPPER_GRASS, TALL_IRON_GRASS, TALL_GOLD_GRASS, VIOLUM);
    public static final Map<net.minecraft.world.item.DyeColor, DeferredBlock<MycoticLanternBlock>> LANTERNS = new EnumMap<>(net.minecraft.world.item.DyeColor.class);
    static {
        // The upstream lantern assets only cover the sixteen vanilla dyes.
        for (int id=0; id<16; id++) {
            var dye=net.minecraft.world.item.DyeColor.byId(id);
            LANTERNS.put(dye, ForkContent.BLOCKS.register("edenring/mycotic_lantern_" + dye.getName(), MycoticLanternBlock::new));
        }
    }
    public static void register() { ALL.forEach(block -> {
        if (block == BALLOON_MUSHROOM_BLOCK) ForkContent.ITEMS.register("edenring/balloon_mushroom_block", () -> new dev.eotp.core.dimension.eden.items.BalloonMushroomBlockItem(block.get(), new net.minecraft.world.item.Item.Properties()));
        else ForkContent.ITEMS.registerSimpleBlockItem(block);
    });
    LANTERNS.values().forEach(block -> ForkContent.ITEMS.registerSimpleBlockItem(block)); }
}
