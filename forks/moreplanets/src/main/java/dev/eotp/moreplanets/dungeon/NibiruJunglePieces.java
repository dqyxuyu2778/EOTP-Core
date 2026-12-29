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
/** Original More Planets jungle temple geometry, hidden rooms and native redstone traps. */
public abstract class NibiruJunglePieces extends LegacyDungeonPiece
{
    protected int scatteredFeatureSizeX;
    protected int scatteredFeatureSizeY;
    protected int scatteredFeatureSizeZ;
    protected int horizontalPos = -1;

    public NibiruJunglePieces() {}

    protected NibiruJunglePieces(RandomSource rand, int x, int y, int z, int sizeX, int sizeY, int sizeZ)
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
    protected boolean createChest(WorldGenLevel world, BoundingBox box, RandomSource rand, int x, int y, int z, ResourceKey<LootTable> loot)
    {
        BlockPos blockpos = new BlockPos(this.getWorldX(x, z), this.getWorldY(y), this.getWorldZ(x, z));

        if (box.isInside(blockpos) && world.getBlockState(blockpos).getBlock() != DungeonContent.block("infected_chest"))
        {
            BlockState iblockstate = DungeonContent.block("infected_chest").defaultBlockState();
            world.setBlock(blockpos, reorient(world, blockpos, iblockstate), 2);
            BlockEntity tileentity = world.getBlockEntity(blockpos);

            if (tileentity instanceof TreasureChest)
            {
                ((TreasureChest)tileentity).setLootTable(loot, rand.nextLong());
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

    protected boolean offsetToAverageGroundLevel(WorldGenLevel world, BoundingBox box, int yOffset)
    {
        if (this.horizontalPos >= 0)
        {
            return true;
        }
        else
        {
            int i = 0;
            int j = 0;
            BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos();

            for (int k = this.boundingBox.minZ(); k <= this.boundingBox.maxZ(); ++k)
            {
                for (int l = this.boundingBox.minX(); l <= this.boundingBox.maxX(); ++l)
                {
                    blockpos$mutableblockpos.set(l, 64, k);

                    if (box.isInside(blockpos$mutableblockpos))
                    {
                        i += Math.max(world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,blockpos$mutableblockpos.getX(),blockpos$mutableblockpos.getZ()), world.getSeaLevel());
                        ++j;
                    }
                }
            }

            if (j == 0)
            {
                return false;
            }
            else
            {
                this.horizontalPos = i / j;
                this.boundingBox.move(0, this.horizontalPos - this.boundingBox.minY() + yOffset, 0);
                return true;
            }
        }
    }

    public static class JungleTemple extends NibiruJunglePieces
    {
        private boolean placedMainChest;
        private boolean placedHiddenChest;
        private boolean hasRandomChest;
        private boolean placedTrap1;
        private boolean placedTrap2;
        private final Stones scatteredStones = new Stones();

        public JungleTemple() {}

        public JungleTemple(RandomSource rand, int x, int z)
        {
            super(rand, x, 64, z, 12, 10, 15);
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            super.writeStructureToNBT(nbt);
            nbt.putBoolean("placedMainChest", this.placedMainChest);
            nbt.putBoolean("placedHiddenChest", this.placedHiddenChest);
            nbt.putBoolean("placedRandomChest", this.hasRandomChest);
            nbt.putBoolean("placedTrap1", this.placedTrap1);
            nbt.putBoolean("placedTrap2", this.placedTrap2);
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            super.readStructureFromNBT(nbt, manager);
            this.placedMainChest = nbt.getBoolean("placedMainChest");
            this.placedHiddenChest = nbt.getBoolean("placedHiddenChest");
            this.hasRandomChest = nbt.getBoolean("placedRandomChest");
            this.placedTrap1 = nbt.getBoolean("placedTrap1");
            this.placedTrap2 = nbt.getBoolean("placedTrap2");
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (!this.offsetToAverageGroundLevel(world, box, 0))
            {
                return false;
            }
            else
            {
                this.generateBox(world, box, 0, -4, 0, this.scatteredFeatureSizeX - 1, 0, this.scatteredFeatureSizeZ - 1, false, rand, this.scatteredStones);
                this.generateBox(world, box, 2, 1, 2, 9, 2, 2, false, rand, this.scatteredStones);
                this.generateBox(world, box, 2, 1, 12, 9, 2, 12, false, rand, this.scatteredStones);
                this.generateBox(world, box, 2, 1, 3, 2, 2, 11, false, rand, this.scatteredStones);
                this.generateBox(world, box, 9, 1, 3, 9, 2, 11, false, rand, this.scatteredStones);
                this.generateBox(world, box, 1, 3, 1, 10, 6, 1, false, rand, this.scatteredStones);
                this.generateBox(world, box, 1, 3, 13, 10, 6, 13, false, rand, this.scatteredStones);
                this.generateBox(world, box, 1, 3, 2, 1, 6, 12, false, rand, this.scatteredStones);
                this.generateBox(world, box, 10, 3, 2, 10, 6, 12, false, rand, this.scatteredStones);
                this.generateBox(world, box, 2, 3, 2, 9, 3, 12, false, rand, this.scatteredStones);
                this.generateBox(world, box, 2, 6, 2, 9, 6, 12, false, rand, this.scatteredStones);
                this.generateBox(world, box, 3, 7, 3, 8, 7, 11, false, rand, this.scatteredStones);
                this.generateBox(world, box, 4, 8, 4, 7, 8, 10, false, rand, this.scatteredStones);
                this.generateAirBox(world, box, 3, 1, 3, 8, 2, 11);
                this.generateAirBox(world, box, 4, 3, 6, 7, 3, 9);
                this.generateAirBox(world, box, 2, 4, 2, 9, 5, 12);
                this.generateAirBox(world, box, 4, 6, 5, 7, 6, 9);
                this.generateAirBox(world, box, 5, 7, 6, 6, 7, 8);
                this.generateAirBox(world, box, 5, 1, 2, 6, 2, 2);
                this.generateAirBox(world, box, 5, 2, 12, 6, 2, 12);
                this.generateAirBox(world, box, 5, 5, 1, 6, 5, 1);
                this.generateAirBox(world, box, 5, 5, 13, 6, 5, 13);
                this.placeBlock(world, Blocks.AIR.defaultBlockState(), 1, 5, 5, box);
                this.placeBlock(world, Blocks.AIR.defaultBlockState(), 10, 5, 5, box);
                this.placeBlock(world, Blocks.AIR.defaultBlockState(), 1, 5, 9, box);
                this.placeBlock(world, Blocks.AIR.defaultBlockState(), 10, 5, 9, box);

                for (int i = 0; i <= 14; i += 14)
                {
                    this.generateBox(world, box, 2, 4, i, 2, 5, i, false, rand, this.scatteredStones);
                    this.generateBox(world, box, 4, 4, i, 4, 5, i, false, rand, this.scatteredStones);
                    this.generateBox(world, box, 7, 4, i, 7, 5, i, false, rand, this.scatteredStones);
                    this.generateBox(world, box, 9, 4, i, 9, 5, i, false, rand, this.scatteredStones);
                }

                this.generateBox(world, box, 5, 6, 0, 6, 6, 0, false, rand, this.scatteredStones);

                for (int l = 0; l <= 11; l += 11)
                {
                    for (int j = 2; j <= 12; j += 2)
                    {
                        this.generateBox(world, box, l, 4, j, l, 5, j, false, rand, this.scatteredStones);
                    }

                    this.generateBox(world, box, l, 6, 5, l, 6, 5, false, rand, this.scatteredStones);
                    this.generateBox(world, box, l, 6, 9, l, 6, 9, false, rand, this.scatteredStones);
                }

                this.generateBox(world, box, 2, 7, 2, 2, 9, 2, false, rand, this.scatteredStones);
                this.generateBox(world, box, 9, 7, 2, 9, 9, 2, false, rand, this.scatteredStones);
                this.generateBox(world, box, 2, 7, 12, 2, 9, 12, false, rand, this.scatteredStones);
                this.generateBox(world, box, 9, 7, 12, 9, 9, 12, false, rand, this.scatteredStones);
                this.generateBox(world, box, 4, 9, 4, 4, 9, 4, false, rand, this.scatteredStones);
                this.generateBox(world, box, 7, 9, 4, 7, 9, 4, false, rand, this.scatteredStones);
                this.generateBox(world, box, 4, 9, 10, 4, 9, 10, false, rand, this.scatteredStones);
                this.generateBox(world, box, 7, 9, 10, 7, 9, 10, false, rand, this.scatteredStones);
                this.generateBox(world, box, 5, 9, 7, 6, 9, 7, false, rand, this.scatteredStones);
                BlockState iblockstate2 = DungeonContent.block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.EAST);
                BlockState iblockstate3 = DungeonContent.block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.WEST);
                BlockState iblockstate = DungeonContent.block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
                BlockState iblockstate1 = DungeonContent.block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH);
                this.placeBlock(world, iblockstate1, 5, 9, 6, box);
                this.placeBlock(world, iblockstate1, 6, 9, 6, box);
                this.placeBlock(world, iblockstate, 5, 9, 8, box);
                this.placeBlock(world, iblockstate, 6, 9, 8, box);
                this.placeBlock(world, iblockstate1, 4, 0, 0, box);
                this.placeBlock(world, iblockstate1, 5, 0, 0, box);
                this.placeBlock(world, iblockstate1, 6, 0, 0, box);
                this.placeBlock(world, iblockstate1, 7, 0, 0, box);
                this.placeBlock(world, iblockstate1, 4, 1, 8, box);
                this.placeBlock(world, iblockstate1, 4, 2, 9, box);
                this.placeBlock(world, iblockstate1, 4, 3, 10, box);
                this.placeBlock(world, iblockstate1, 7, 1, 8, box);
                this.placeBlock(world, iblockstate1, 7, 2, 9, box);
                this.placeBlock(world, iblockstate1, 7, 3, 10, box);
                this.generateBox(world, box, 4, 1, 9, 4, 1, 9, false, rand, this.scatteredStones);
                this.generateBox(world, box, 7, 1, 9, 7, 1, 9, false, rand, this.scatteredStones);
                this.generateBox(world, box, 4, 1, 10, 7, 2, 10, false, rand, this.scatteredStones);
                this.generateBox(world, box, 5, 4, 5, 6, 4, 5, false, rand, this.scatteredStones);
                this.placeBlock(world, iblockstate2, 4, 4, 5, box);
                this.placeBlock(world, iblockstate3, 7, 4, 5, box);

                if (!this.hasRandomChest)
                {
                    if (rand.nextBoolean())
                    {
                        this.createChest(world, box, rand, 6, 5, 5, ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_jungle_temple")));
                        this.createChest(world, box, rand, 5, 5, 5, ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_jungle_temple")));
                        this.hasRandomChest = true;
                    }
                }

                this.placeBlock(world, rand.nextBoolean() ? DungeonContent.block("multalic_crystal_block").defaultBlockState() : Blocks.AIR.defaultBlockState(), 6, 10, 7, box);
                this.placeBlock(world, rand.nextBoolean() ? DungeonContent.block("multalic_crystal_block").defaultBlockState() : Blocks.AIR.defaultBlockState(), 5, 10, 7, box);

                for (int k = 0; k < 4; ++k)
                {
                    this.placeBlock(world, iblockstate, 5, -k, 6 + k, box);
                    this.placeBlock(world, iblockstate, 6, -k, 6 + k, box);
                    this.generateAirBox(world, box, 5, -k, 7 + k, 6, -k, 9 + k);
                }

                this.generateAirBox(world, box, 1, -3, 12, 10, -1, 13);
                this.generateAirBox(world, box, 1, -3, 1, 3, -1, 13);
                this.generateAirBox(world, box, 1, -3, 1, 9, -1, 5);

                for (int i1 = 1; i1 <= 13; i1 += 2)
                {
                    this.generateBox(world, box, 1, -3, i1, 1, -2, i1, false, rand, this.scatteredStones);
                }

                for (int j1 = 2; j1 <= 12; j1 += 2)
                {
                    this.generateBox(world, box, 1, -1, j1, 3, -1, j1, false, rand, this.scatteredStones);
                }

                this.generateBox(world, box, 2, -2, 1, 5, -2, 1, false, rand, this.scatteredStones);
                this.generateBox(world, box, 7, -2, 1, 9, -2, 1, false, rand, this.scatteredStones);
                this.generateBox(world, box, 6, -3, 1, 6, -3, 1, false, rand, this.scatteredStones);
                this.generateBox(world, box, 6, -1, 1, 6, -1, 1, false, rand, this.scatteredStones);
                this.placeBlock(world, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.EAST).setValue(TripWireHookBlock.ATTACHED, true), 1, -3, 8, box);
                this.placeBlock(world, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.WEST).setValue(TripWireHookBlock.ATTACHED, true), 4, -3, 8, box);
                this.placeBlock(world, Blocks.TRIPWIRE.defaultBlockState().setValue(TripWireBlock.ATTACHED, true), 2, -3, 8, box);
                this.placeBlock(world, Blocks.TRIPWIRE.defaultBlockState().setValue(TripWireBlock.ATTACHED, true), 3, -3, 8, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 5, -3, 7, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 5, -3, 6, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 5, -3, 5, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 5, -3, 4, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 5, -3, 3, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 5, -3, 2, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 5, -3, 1, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 4, -3, 1, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 3, -3, 1, box);

                if (!this.placedTrap1)
                {
                    this.placedTrap1 = this.createDispenser(world, box, rand, 3, -2, 1, Direction.NORTH, ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_jungle_temple_dispenser")));
                }

                this.placeBlock(world, DungeonContent.block("infected_vines").defaultBlockState().setValue(VineBlock.SOUTH, true), 3, -2, 2, box);
                this.placeBlock(world, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.NORTH).setValue(TripWireHookBlock.ATTACHED, true), 7, -3, 1, box);
                this.placeBlock(world, Blocks.TRIPWIRE_HOOK.defaultBlockState().setValue(TripWireHookBlock.FACING, Direction.SOUTH).setValue(TripWireHookBlock.ATTACHED, true), 7, -3, 5, box);
                this.placeBlock(world, Blocks.TRIPWIRE.defaultBlockState().setValue(TripWireBlock.ATTACHED, true), 7, -3, 2, box);
                this.placeBlock(world, Blocks.TRIPWIRE.defaultBlockState().setValue(TripWireBlock.ATTACHED, true), 7, -3, 3, box);
                this.placeBlock(world, Blocks.TRIPWIRE.defaultBlockState().setValue(TripWireBlock.ATTACHED, true), 7, -3, 4, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 8, -3, 6, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 9, -3, 6, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 9, -3, 5, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 9, -3, 4, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 9, -2, 4, box);

                if (!this.placedTrap2)
                {
                    this.placedTrap2 = this.createDispenser(world, box, rand, 9, -2, 3, Direction.WEST, ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_jungle_temple_dispenser")));
                }

                this.placeBlock(world, DungeonContent.block("infected_vines").defaultBlockState().setValue(VineBlock.EAST, true), 8, -1, 3, box);
                this.placeBlock(world, DungeonContent.block("infected_vines").defaultBlockState().setValue(VineBlock.EAST, true), 8, -2, 3, box);

                if (!this.placedMainChest)
                {
                    this.placedMainChest = this.createChest(world, box, rand, 8, -3, 3, ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_jungle_temple")));
                }

                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 9, -3, 2, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 8, -3, 1, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 4, -3, 5, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 5, -2, 5, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 5, -1, 5, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 6, -3, 5, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 7, -2, 5, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 7, -1, 5, box);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 8, -3, 5, box);
                this.generateBox(world, box, 9, -1, 1, 9, -1, 5, false, rand, this.scatteredStones);
                this.generateAirBox(world, box, 8, -3, 8, 10, -1, 10);
                this.placeBlock(world, DungeonContent.block("infected_chiseled_stone_bricks").defaultBlockState(), 8, -2, 11, box);
                this.placeBlock(world, DungeonContent.block("infected_chiseled_stone_bricks").defaultBlockState(), 9, -2, 11, box);
                this.placeBlock(world, DungeonContent.block("infected_chiseled_stone_bricks").defaultBlockState(), 10, -2, 11, box);
                BlockState iblockstate4 = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACING,Direction.NORTH).setValue(LeverBlock.FACE,net.minecraft.world.level.block.state.properties.AttachFace.WALL);
                this.placeBlock(world, iblockstate4, 8, -2, 12, box);
                this.placeBlock(world, iblockstate4, 9, -2, 12, box);
                this.placeBlock(world, iblockstate4, 10, -2, 12, box);
                this.generateBox(world, box, 8, -3, 8, 8, -3, 10, false, rand, this.scatteredStones);
                this.generateBox(world, box, 10, -3, 8, 10, -3, 10, false, rand, this.scatteredStones);
                this.placeBlock(world, DungeonContent.block("nibiru_cobblestone").defaultBlockState(), 10, -2, 9, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 8, -2, 9, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 8, -2, 10, box);
                this.placeBlock(world, Blocks.REDSTONE_WIRE.defaultBlockState(), 10, -1, 9, box);
                this.placeBlock(world, Blocks.STICKY_PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.UP), 9, -2, 8, box);
                this.placeBlock(world, Blocks.STICKY_PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.WEST), 10, -2, 8, box);
                this.placeBlock(world, Blocks.STICKY_PISTON.defaultBlockState().setValue(DirectionalBlock.FACING, Direction.WEST), 10, -1, 8, box);
                this.placeBlock(world, Blocks.REPEATER.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), 10, -2, 10, box);

                if (!this.placedHiddenChest)
                {
                    this.placedHiddenChest = this.createChest(world, box, rand, 9, -3, 10, ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_jungle_temple")));
                }
                return true;
            }
        }

        static class Stones extends LegacyDungeonPiece.BlockSelector
        {
            private Stones() {}

            @Override
            public void next(RandomSource rand, int x, int y, int z, boolean wall)
            {
                if (rand.nextFloat() < 0.01F)
                {
                    this.next = Blocks.COBWEB.defaultBlockState();
                }
                else if (rand.nextFloat() < 0.05F)
                {
                    this.next = Blocks.AIR.defaultBlockState();
                }
                else if (rand.nextFloat() < 0.4F)
                {
                    this.next = DungeonContent.block("nibiru_cobblestone").defaultBlockState();
                }
                else
                {
                    this.next = DungeonContent.block("nibiru_vein_cobblestone").defaultBlockState();
                }
            }
        }
    }
}