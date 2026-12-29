package dev.eotp.moreplanets.dungeon;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.loot.LootTable;
/** Original More Planets pyramid shell, treasure chamber and Juicer egg trap. */
public abstract class NibiruPyramidPieces extends LegacyDungeonPiece
{
    protected int scatteredFeatureSizeX;
    protected int scatteredFeatureSizeY;
    protected int scatteredFeatureSizeZ;
    protected int horizontalPos = -1;

    public NibiruPyramidPieces() {}

    protected NibiruPyramidPieces(RandomSource rand, int x, int y, int z, int sizeX, int sizeY, int sizeZ)
    {
        super();
        this.scatteredFeatureSizeX = sizeX;
        this.scatteredFeatureSizeY = sizeY;
        this.scatteredFeatureSizeZ = sizeZ;
        this.setOrientation(Direction.Plane.HORIZONTAL.getRandomDirection(rand));

        if (this.getOrientation().getAxis() == Direction.Axis.Z)
        {
            this.boundingBox = new BoundingBox(x, y, z, x + sizeX - 1, y + sizeY - 1, z + sizeZ - 1);
        }
        else
        {
            this.boundingBox = new BoundingBox(x, y, z, x + sizeZ - 1, y + sizeY - 1, z + sizeX - 1);
        }
    }

    @Override
    protected boolean createChest(WorldGenLevel world, BoundingBox box, RandomSource randomIn, int x, int y, int z, ResourceKey<LootTable> loot)
    {
        BlockPos blockpos = new BlockPos(this.getWorldX(x, z), this.getWorldY(y), this.getWorldZ(x, z));

        if (box.isInside(blockpos) && world.getBlockState(blockpos).getBlock() != DungeonContent.block("infected_chest"))
        {
            BlockState iblockstate = DungeonContent.block("infected_chest").defaultBlockState();
            world.setBlock(blockpos, reorient(world, blockpos, iblockstate), 2);
            BlockEntity tileentity = world.getBlockEntity(blockpos);

            if (tileentity instanceof TreasureChest)
            {
                ((TreasureChest)tileentity).setLootTable(loot, randomIn.nextLong());
            }
            return true;
        }
        else
        {
            return false;
        }
    }

    @Override
    protected void writeStructureToNBT(CompoundTag nbt)
    {
        nbt.putInt("Width", this.scatteredFeatureSizeX);
        nbt.putInt("Height", this.scatteredFeatureSizeY);
        nbt.putInt("Depth", this.scatteredFeatureSizeZ);
        nbt.putInt("HPos", this.horizontalPos);
    }

    @Override
    protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
    {
        this.scatteredFeatureSizeX = nbt.getInt("Width");
        this.scatteredFeatureSizeY = nbt.getInt("Height");
        this.scatteredFeatureSizeZ = nbt.getInt("Depth");
        this.horizontalPos = nbt.getInt("HPos");
    }

    public static class NibiruPyramid extends NibiruPyramidPieces
    {
        private final boolean[] hasPlacedChest = new boolean[4];

        public NibiruPyramid() {}

        public NibiruPyramid(RandomSource rand, int x, int z)
        {
            super(rand, x, 64, z, 21, 15, 21);
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            super.writeStructureToNBT(nbt);
            nbt.putBoolean("hasPlacedChest0", this.hasPlacedChest[0]);
            nbt.putBoolean("hasPlacedChest1", this.hasPlacedChest[1]);
            nbt.putBoolean("hasPlacedChest2", this.hasPlacedChest[2]);
            nbt.putBoolean("hasPlacedChest3", this.hasPlacedChest[3]);
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            super.readStructureFromNBT(nbt, manager);
            this.hasPlacedChest[0] = nbt.getBoolean("hasPlacedChest0");
            this.hasPlacedChest[1] = nbt.getBoolean("hasPlacedChest1");
            this.hasPlacedChest[2] = nbt.getBoolean("hasPlacedChest2");
            this.hasPlacedChest[3] = nbt.getBoolean("hasPlacedChest3");
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            this.generateBox(world, box, 0, -4, 0, this.scatteredFeatureSizeX - 1, 0, this.scatteredFeatureSizeZ - 1, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);

            for (int i = 1; i <= 9; ++i)
            {
                this.generateBox(world, box, i, i, i, this.scatteredFeatureSizeX - 1 - i, i, this.scatteredFeatureSizeZ - 1 - i, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
                this.generateBox(world, box, i + 1, i, i + 1, this.scatteredFeatureSizeX - 2 - i, i, this.scatteredFeatureSizeZ - 2 - i, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            }
            for (int i2 = 0; i2 < this.scatteredFeatureSizeX; ++i2)
            {
                for (int j = 0; j < this.scatteredFeatureSizeZ; ++j)
                {
                    this.fillColumnDown(world, DungeonContent.block("infected_sandstone").defaultBlockState(), i2, -5, j, box);
                }
            }

            BlockState orangeClay = Blocks.ORANGE_TERRACOTTA.defaultBlockState();
            BlockState iblockstate1 = DungeonContent.block("infected_sandstone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
            BlockState iblockstate2 = DungeonContent.block("infected_sandstone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
            BlockState iblockstate3 = DungeonContent.block("infected_sandstone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
            BlockState iblockstate = DungeonContent.block("infected_sandstone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
            this.generateBox(world, box, 0, 0, 0, 4, 9, 4, DungeonContent.block("infected_sandstone").defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 1, 10, 1, 3, 10, 3, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.setBlockState(world, iblockstate1, 2, 10, 0, box);
            this.setBlockState(world, iblockstate2, 2, 10, 4, box);
            this.setBlockState(world, iblockstate3, 0, 10, 2, box);
            this.setBlockState(world, iblockstate, 4, 10, 2, box);
            this.generateBox(world, box, this.scatteredFeatureSizeX - 5, 0, 0, this.scatteredFeatureSizeX - 1, 9, 4, DungeonContent.block("infected_sandstone").defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, this.scatteredFeatureSizeX - 4, 10, 1, this.scatteredFeatureSizeX - 2, 10, 3, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.setBlockState(world, iblockstate1, this.scatteredFeatureSizeX - 3, 10, 0, box);
            this.setBlockState(world, iblockstate2, this.scatteredFeatureSizeX - 3, 10, 4, box);
            this.setBlockState(world, iblockstate3, this.scatteredFeatureSizeX - 5, 10, 2, box);
            this.setBlockState(world, iblockstate, this.scatteredFeatureSizeX - 1, 10, 2, box);
            this.generateBox(world, box, 8, 0, 0, 12, 4, 4, DungeonContent.block("infected_sandstone").defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 9, 1, 0, 11, 3, 4, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 9, 1, 1, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 9, 2, 1, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 9, 3, 1, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 10, 3, 1, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 11, 3, 1, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 11, 2, 1, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 11, 1, 1, box);
            this.generateBox(world, box, 4, 1, 1, 8, 3, 3, DungeonContent.block("infected_sandstone").defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 4, 1, 2, 8, 2, 2, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 12, 1, 1, 16, 3, 3, DungeonContent.block("infected_sandstone").defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 12, 1, 2, 16, 2, 2, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 5, 4, 5, this.scatteredFeatureSizeX - 6, 4, this.scatteredFeatureSizeZ - 6, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 9, 4, 9, 11, 4, 11, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 8, 1, 8, 8, 3, 8, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), DungeonContent.block("infected_cut_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 12, 1, 8, 12, 3, 8, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), DungeonContent.block("infected_cut_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 8, 1, 12, 8, 3, 12, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), DungeonContent.block("infected_cut_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 12, 1, 12, 12, 3, 12, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), DungeonContent.block("infected_cut_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 1, 1, 5, 4, 4, 11, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, this.scatteredFeatureSizeX - 5, 1, 5, this.scatteredFeatureSizeX - 2, 4, 11, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 6, 7, 9, 6, 7, 11, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, this.scatteredFeatureSizeX - 7, 7, 9, this.scatteredFeatureSizeX - 7, 7, 11, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 5, 5, 9, 5, 7, 11, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), DungeonContent.block("infected_cut_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, this.scatteredFeatureSizeX - 6, 5, 9, this.scatteredFeatureSizeX - 6, 7, 11, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), DungeonContent.block("infected_cut_sandstone").defaultBlockState(), false);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 5, 5, 10, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 5, 6, 10, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 6, 6, 10, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), this.scatteredFeatureSizeX - 6, 5, 10, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), this.scatteredFeatureSizeX - 6, 6, 10, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), this.scatteredFeatureSizeX - 7, 6, 10, box);
            this.generateBox(world, box, 2, 4, 4, 2, 6, 4, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, this.scatteredFeatureSizeX - 3, 4, 4, this.scatteredFeatureSizeX - 3, 6, 4, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.setBlockState(world, iblockstate1, 2, 4, 5, box);
            this.setBlockState(world, iblockstate1, 2, 3, 4, box);
            this.setBlockState(world, iblockstate1, this.scatteredFeatureSizeX - 3, 4, 5, box);
            this.setBlockState(world, iblockstate1, this.scatteredFeatureSizeX - 3, 3, 4, box);
            this.generateBox(world, box, 1, 1, 3, 2, 2, 3, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, this.scatteredFeatureSizeX - 3, 1, 3, this.scatteredFeatureSizeX - 2, 2, 3, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.setBlockState(world, DungeonContent.block("infected_sandstone").defaultBlockState(), 1, 1, 2, box);
            this.setBlockState(world, DungeonContent.block("infected_sandstone").defaultBlockState(), this.scatteredFeatureSizeX - 2, 1, 2, box);
            this.setBlockState(world, DungeonContent.block("infected_sandstone_slab").defaultBlockState(), 1, 2, 2, box);
            this.setBlockState(world, DungeonContent.block("infected_sandstone_slab").defaultBlockState(), this.scatteredFeatureSizeX - 2, 2, 2, box);
            this.setBlockState(world, iblockstate, 2, 1, 2, box);
            this.setBlockState(world, iblockstate3, this.scatteredFeatureSizeX - 3, 1, 2, box);
            this.generateBox(world, box, 4, 3, 5, 4, 3, 18, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, this.scatteredFeatureSizeX - 5, 3, 5, this.scatteredFeatureSizeX - 5, 3, 17, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 3, 1, 5, 4, 2, 16, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, this.scatteredFeatureSizeX - 6, 1, 5, this.scatteredFeatureSizeX - 5, 2, 16, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);

            for (int j1 = 5; j1 <= 17; j1 += 2)
            {
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 4, 1, j1, box);
                this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), 4, 2, j1, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), this.scatteredFeatureSizeX - 5, 1, j1, box);
                this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), this.scatteredFeatureSizeX - 5, 2, j1, box);
            }

            this.setBlockState(world, orangeClay, 10, 0, 7, box);
            this.setBlockState(world, orangeClay, 10, 0, 8, box);
            this.setBlockState(world, orangeClay, 9, 0, 9, box);
            this.setBlockState(world, orangeClay, 11, 0, 9, box);
            this.setBlockState(world, orangeClay, 8, 0, 10, box);
            this.setBlockState(world, orangeClay, 12, 0, 10, box);
            this.setBlockState(world, orangeClay, 7, 0, 10, box);
            this.setBlockState(world, orangeClay, 13, 0, 10, box);
            this.setBlockState(world, orangeClay, 9, 0, 11, box);
            this.setBlockState(world, orangeClay, 11, 0, 11, box);
            this.setBlockState(world, orangeClay, 10, 0, 12, box);
            this.setBlockState(world, orangeClay, 10, 0, 13, box);
            this.setBlockState(world, Blocks.RED_TERRACOTTA.defaultBlockState(), 10, 0, 10, box);

            for (int j2 = 0; j2 <= this.scatteredFeatureSizeX - 1; j2 += this.scatteredFeatureSizeX - 1)
            {
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), j2, 2, 1, box);
                this.setBlockState(world, orangeClay, j2, 2, 2, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), j2, 2, 3, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), j2, 3, 1, box);
                this.setBlockState(world, orangeClay, j2, 3, 2, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), j2, 3, 3, box);
                this.setBlockState(world, orangeClay, j2, 4, 1, box);
                this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), j2, 4, 2, box);
                this.setBlockState(world, orangeClay, j2, 4, 3, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), j2, 5, 1, box);
                this.setBlockState(world, orangeClay, j2, 5, 2, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), j2, 5, 3, box);
                this.setBlockState(world, orangeClay, j2, 6, 1, box);
                this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), j2, 6, 2, box);
                this.setBlockState(world, orangeClay, j2, 6, 3, box);
                this.setBlockState(world, orangeClay, j2, 7, 1, box);
                this.setBlockState(world, orangeClay, j2, 7, 2, box);
                this.setBlockState(world, orangeClay, j2, 7, 3, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), j2, 8, 1, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), j2, 8, 2, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), j2, 8, 3, box);
            }

            for (int k2 = 2; k2 <= this.scatteredFeatureSizeX - 3; k2 += this.scatteredFeatureSizeX - 3 - 2)
            {
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), k2 - 1, 2, 0, box);
                this.setBlockState(world, orangeClay, k2, 2, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), k2 + 1, 2, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), k2 - 1, 3, 0, box);
                this.setBlockState(world, orangeClay, k2, 3, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), k2 + 1, 3, 0, box);
                this.setBlockState(world, orangeClay, k2 - 1, 4, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), k2, 4, 0, box);
                this.setBlockState(world, orangeClay, k2 + 1, 4, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), k2 - 1, 5, 0, box);
                this.setBlockState(world, orangeClay, k2, 5, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), k2 + 1, 5, 0, box);
                this.setBlockState(world, orangeClay, k2 - 1, 6, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), k2, 6, 0, box);
                this.setBlockState(world, orangeClay, k2 + 1, 6, 0, box);
                this.setBlockState(world, orangeClay, k2 - 1, 7, 0, box);
                this.setBlockState(world, orangeClay, k2, 7, 0, box);
                this.setBlockState(world, orangeClay, k2 + 1, 7, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), k2 - 1, 8, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), k2, 8, 0, box);
                this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), k2 + 1, 8, 0, box);
            }

            this.generateBox(world, box, 8, 4, 0, 12, 6, 0, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), DungeonContent.block("infected_cut_sandstone").defaultBlockState(), false);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 8, 6, 0, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 12, 6, 0, box);
            this.setBlockState(world, orangeClay, 9, 5, 0, box);
            this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), 10, 5, 0, box);
            this.setBlockState(world, orangeClay, 11, 5, 0, box);
            this.generateBox(world, box, 8, -14, 8, 12, -11, 12, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), DungeonContent.block("infected_cut_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 8, -10, 8, 12, -10, 12, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 8, -9, 8, 12, -9, 12, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), DungeonContent.block("infected_cut_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 8, -8, 8, 12, -1, 12, DungeonContent.block("infected_sandstone").defaultBlockState(), DungeonContent.block("infected_sandstone").defaultBlockState(), false);
            this.generateBox(world, box, 9, -11, 9, 11, -1, 11, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 9, -13, 9, 11, -13, 11, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), Blocks.AIR.defaultBlockState(), false);

            BlockPos blockpos = new BlockPos(this.getWorldX(10, 10), this.getWorldY(-11), this.getWorldZ(10, 10));

            if (box.isInside(blockpos))
            {
                world.setBlock(blockpos, DungeonContent.block("juicer_egg").defaultBlockState(), 2);

                if (world.getBlockEntity(blockpos) instanceof JuicerEgg.Egg)
                {
                    ((JuicerEgg.Egg)world.getBlockEntity(blockpos)).setNeedPlayerNearby();
                }
            }

            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 8, -11, 10, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 8, -10, 10, box);
            this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), 7, -10, 10, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 7, -11, 10, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 12, -11, 10, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 12, -10, 10, box);
            this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), 13, -10, 10, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 13, -11, 10, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 10, -11, 8, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 10, -10, 8, box);
            this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), 10, -10, 7, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 10, -11, 7, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 10, -11, 12, box);
            this.setBlockState(world, Blocks.AIR.defaultBlockState(), 10, -10, 12, box);
            this.setBlockState(world, DungeonContent.block("infected_chiseled_sandstone").defaultBlockState(), 10, -10, 13, box);
            this.setBlockState(world, DungeonContent.block("infected_cut_sandstone").defaultBlockState(), 10, -11, 13, box);

            for (Direction enumfacing : Direction.Plane.HORIZONTAL)
            {
                if (!this.hasPlacedChest[enumfacing.get2DDataValue()])
                {
                    int k1 = enumfacing.getStepX() * 2;
                    int l1 = enumfacing.getStepZ() * 2;
                    this.hasPlacedChest[enumfacing.get2DDataValue()] = this.createChest(world, box, rand, 10 + k1, -11, 10 + l1, ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_desert_pyramid")));
                }
            }
            return true;
        }
    }
}