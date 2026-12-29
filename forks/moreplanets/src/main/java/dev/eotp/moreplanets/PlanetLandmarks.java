package dev.eotp.moreplanets;
import net.minecraft.core.*;import net.minecraft.core.registries.Registries;import net.minecraft.util.RandomSource;import net.minecraft.world.level.*;import net.minecraft.world.level.block.*;import net.minecraft.world.level.block.state.*;import net.minecraft.world.level.levelgen.feature.*;import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;import net.neoforged.bus.api.IEventBus;import net.neoforged.neoforge.registries.DeferredRegister;
/** More Planets original wells, obelisks and attached cave crystals; API adaptation only. */
public final class PlanetLandmarks {
 private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,"moreplanets");
 private static Block block(String name){return MorePlanets.CONTENT.get(name).get();}
 public static void register(IEventBus bus){FEATURES.register("infected_desert_well",WorldGenInfectedDesertWells::new);FEATURES.register("crystal_obelisk",WorldGenCrystalObelisk::new);FEATURES.register("multalic_crystal",WorldGenMultalicCrystal::new);FEATURES.register("purlonite_crystal",WorldGenInfectedPurloniteCrystal::new);FEATURES.register(bus);}
public static final class WorldGenInfectedDesertWells extends Feature<NoneFeatureConfiguration>
{
    public WorldGenInfectedDesertWells(){super(NoneFeatureConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){return generate(context.level(),context.random(),context.origin());}

    private static final BlockState SANDSTONE_SLAB = block("infected_sandstone_slab").defaultBlockState();
    private static final BlockState SANDSTONE = block("infected_sandstone").defaultBlockState();
    private static final BlockState WATER = PlanetFluids.ALL.get("infected_water_fluid_mp").block.get().defaultBlockState();

    public boolean generate(WorldGenLevel world, RandomSource rand, BlockPos pos)
    {
        while (world.isEmptyBlock(pos) && pos.getY() > 2)
        {
            pos = pos.below();
        }
        if (world.getBlockState(pos).getBlock() != block("infected_sand"))
        {
            return false;
        }
        else
        {
            for (int i = -2; i <= 2; ++i)
            {
                for (int j = -2; j <= 2; ++j)
                {
                    if (world.isEmptyBlock(pos.offset(i, -1, j)) && world.isEmptyBlock(pos.offset(i, -2, j)))
                    {
                        return false;
                    }
                }
            }
            for (int l = -1; l <= 0; ++l)
            {
                for (int l1 = -2; l1 <= 2; ++l1)
                {
                    for (int k = -2; k <= 2; ++k)
                    {
                        world.setBlock(pos.offset(l1, l, k), WorldGenInfectedDesertWells.SANDSTONE, 2);
                    }
                }
            }

            world.setBlock(pos, WorldGenInfectedDesertWells.WATER, 2);

            for (Direction enumfacing : Direction.Plane.HORIZONTAL)
            {
                world.setBlock(pos.relative(enumfacing), WorldGenInfectedDesertWells.WATER, 2);
            }

            for (int i1 = -2; i1 <= 2; ++i1)
            {
                for (int i2 = -2; i2 <= 2; ++i2)
                {
                    if (i1 == -2 || i1 == 2 || i2 == -2 || i2 == 2)
                    {
                        world.setBlock(pos.offset(i1, 1, i2), WorldGenInfectedDesertWells.SANDSTONE, 2);
                    }
                }
            }

            world.setBlock(pos.offset(2, 1, 0), WorldGenInfectedDesertWells.SANDSTONE_SLAB, 2);
            world.setBlock(pos.offset(-2, 1, 0), WorldGenInfectedDesertWells.SANDSTONE_SLAB, 2);
            world.setBlock(pos.offset(0, 1, 2), WorldGenInfectedDesertWells.SANDSTONE_SLAB, 2);
            world.setBlock(pos.offset(0, 1, -2), WorldGenInfectedDesertWells.SANDSTONE_SLAB, 2);

            for (int j1 = -1; j1 <= 1; ++j1)
            {
                for (int j2 = -1; j2 <= 1; ++j2)
                {
                    if (j1 == 0 && j2 == 0)
                    {
                        world.setBlock(pos.offset(j1, 4, j2), WorldGenInfectedDesertWells.SANDSTONE, 2);
                    }
                    else
                    {
                        world.setBlock(pos.offset(j1, 4, j2), WorldGenInfectedDesertWells.SANDSTONE_SLAB, 2);
                    }
                }
            }
            for (int k1 = 1; k1 <= 3; ++k1)
            {
                world.setBlock(pos.offset(-1, k1, -1), WorldGenInfectedDesertWells.SANDSTONE, 2);
                world.setBlock(pos.offset(-1, k1, 1), WorldGenInfectedDesertWells.SANDSTONE, 2);
                world.setBlock(pos.offset(1, k1, -1), WorldGenInfectedDesertWells.SANDSTONE, 2);
                world.setBlock(pos.offset(1, k1, 1), WorldGenInfectedDesertWells.SANDSTONE, 2);
            }
            return true;
        }
    }
}
public static final class WorldGenCrystalObelisk extends Feature<NoneFeatureConfiguration>
{
    public WorldGenCrystalObelisk(){super(NoneFeatureConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){return generate(context.level(),context.random(),context.origin());}

    public boolean generate(WorldGenLevel world, RandomSource rand, BlockPos pos)
    {
        int height = 8 + rand.nextInt(4);

        for (int y = 0; y < height; y++)
        {
            for (int x = 0; x < 2; x++)
            {
                for (int z = 0; z < 2; z++)
                {
                    Block block = world.getBlockState(pos.below()).getBlock();

                    if ((block == block("infected_grass_block") || block == block("infected_sand") || block == block("green_vein_grass_block")) && world.isEmptyBlock(pos.offset(x, height, z)))
                    {
                        world.setBlock(pos.offset(x, y, z), Blocks.OBSIDIAN.defaultBlockState(), 2);

                        switch (rand.nextInt(4))
                        {
                        case 1:
                            world.setBlock(pos.offset(x, y + 1, 0), Blocks.OBSIDIAN.defaultBlockState(), 2);
                            world.setBlock(pos.offset(x, y + 2, 0), rand.nextInt(5) == 0 ? block("multalic_crystal_block").defaultBlockState() : Blocks.LAPIS_BLOCK.defaultBlockState(), 2);
                            this.genCrystal(world, pos.offset(x, y + 3, 0));
                            break;
                        case 2:
                            world.setBlock(pos.offset(1, y + 1, 0), Blocks.OBSIDIAN.defaultBlockState(), 2);
                            world.setBlock(pos.offset(1, y + 2, 0), rand.nextInt(5) == 0 ? block("multalic_crystal_block").defaultBlockState() : Blocks.LAPIS_BLOCK.defaultBlockState(), 2);
                            this.genCrystal(world, pos.offset(1, y + 3, 0));
                            break;
                        case 3:
                            world.setBlock(pos.offset(x, y + 1, 1), Blocks.OBSIDIAN.defaultBlockState(), 2);
                            world.setBlock(pos.offset(x, y + 2, 1), rand.nextInt(5) == 0 ? block("multalic_crystal_block").defaultBlockState() : Blocks.LAPIS_BLOCK.defaultBlockState(), 2);
                            this.genCrystal(world, pos.offset(x, y + 3, 1));
                            break;
                            default:
                                world.setBlock(pos.offset(0, y + 1, 0), Blocks.OBSIDIAN.defaultBlockState(), 2);
                                world.setBlock(pos.offset(0, y + 2, 0), rand.nextInt(5) == 0 ? block("multalic_crystal_block").defaultBlockState() : Blocks.LAPIS_BLOCK.defaultBlockState(), 2);
                                this.genCrystal(world, pos.offset(0, y + 3, 0));
                                break;
                        }
                    }
                }
            }
        }
        return true;
    }

    private void genCrystal(WorldGenLevel world, BlockPos pos)
    {
        for (Direction facing : Direction.values())
        {
            Block block = block("multalic_crystal");

            if (world.isEmptyBlock(pos) && block.defaultBlockState().setValue(AmethystClusterBlock.FACING,facing).canSurvive(world,pos))
            {
                world.setBlock(pos, block.defaultBlockState().setValue(AmethystClusterBlock.FACING, facing), 2);
            }
        }
    }
}
public static final class WorldGenMultalicCrystal extends Feature<NoneFeatureConfiguration>
{
    public WorldGenMultalicCrystal(){super(NoneFeatureConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){return generate(context.level(),context.random(),context.origin());}

    public boolean generate(WorldGenLevel world, RandomSource rand, BlockPos pos)
    {
        for (Direction facing : Direction.values())
        {
            Block block = block("multalic_crystal");

            if (world.isEmptyBlock(pos) && block.defaultBlockState().setValue(AmethystClusterBlock.FACING,facing).canSurvive(world,pos))
            {
                world.setBlock(pos, block.defaultBlockState().setValue(AmethystClusterBlock.FACING, facing), 2);
            }
        }
        return true;
    }
}
public static final class WorldGenInfectedPurloniteCrystal extends Feature<NoneFeatureConfiguration>
{
    public WorldGenInfectedPurloniteCrystal(){super(NoneFeatureConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){return generate(context.level(),context.random(),context.origin());}

    public boolean generate(WorldGenLevel world, RandomSource rand, BlockPos pos)
    {
        for (int i = 0; i < 2; ++i)
        {
            for (Direction facing : Direction.values())
            {
                Block block = block("infected_purlonite_crystal");

                if (world.isEmptyBlock(pos) && block.defaultBlockState().setValue(AmethystClusterBlock.FACING,facing).canSurvive(world,pos))
                {
                    world.setBlock(pos, block.defaultBlockState().setValue(AmethystClusterBlock.FACING, facing), 2);
                }
            }
        }
        return true;
    }
}
}
