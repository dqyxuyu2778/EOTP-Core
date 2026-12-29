package dev.eotp.moreplanets.dungeon;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
/** Original 13-piece Nibiru village geometry, branching weights and biome palettes (More Planets MIT). */
public class NibiruVillagePieces
{
    private static Block block(String name){return DungeonContent.block(name);}
    private static LegacyDungeonPiece findIntersecting(List<LegacyDungeonPiece> pieces,BoundingBox bounds){for(var piece:pieces)if(piece.getBoundingBox().intersects(bounds))return piece;return null;}
    private static final Stones villageStones = new Stones();
    private static final Planks villagePlanks = new Planks();
    private static final Logs villageLogs = new Logs();
    private static final Dirts villageDirts = new Dirts();

    public static void registerVillagePieces(){DungeonContent.ROOM_TYPES.put("VillageHouse1",VillageHouse1::new);DungeonContent.ROOM_TYPES.put("VillageHouse2",VillageHouse2::new);DungeonContent.ROOM_TYPES.put("VillageHouse3",VillageHouse3::new);DungeonContent.ROOM_TYPES.put("VillageHouse4Garden",VillageHouse4Garden::new);DungeonContent.ROOM_TYPES.put("VillageField1",VillageField1::new);DungeonContent.ROOM_TYPES.put("VillageField2",VillageField2::new);DungeonContent.ROOM_TYPES.put("VillageTorch",VillageTorch::new);DungeonContent.ROOM_TYPES.put("VillageHall",VillageHall::new);DungeonContent.ROOM_TYPES.put("VillageWoodHut",VillageWoodHut::new);DungeonContent.ROOM_TYPES.put("VillageChurch",VillageChurch::new);DungeonContent.ROOM_TYPES.put("VillageStart",VillageStart::new);DungeonContent.ROOM_TYPES.put("VillagePath",VillagePath::new);DungeonContent.ROOM_TYPES.put("VillageWell",VillageWell::new);}

    public static List<PieceWeight> getStructureVillageWeightedPieceList(RandomSource rand, int size)
    {
        List<PieceWeight> list = new ArrayList<>();
        list.add(new PieceWeight(VillageHouse4Garden.class, 4, net.minecraft.util.Mth.nextInt(rand, 2 + size, 4 + size * 2)));
        list.add(new PieceWeight(VillageChurch.class, 20, net.minecraft.util.Mth.nextInt(rand, size, 1 + size)));
        list.add(new PieceWeight(VillageHouse1.class, 20, net.minecraft.util.Mth.nextInt(rand, size, 2 + size)));
        list.add(new PieceWeight(VillageWoodHut.class, 3, net.minecraft.util.Mth.nextInt(rand, 2 + size, 5 + size * 3)));
        list.add(new PieceWeight(VillageHall.class, 15, net.minecraft.util.Mth.nextInt(rand, size, 2 + size)));
        list.add(new PieceWeight(VillageField1.class, 3, net.minecraft.util.Mth.nextInt(rand, 1 + size, 4 + size)));
        list.add(new PieceWeight(VillageField2.class, 3, net.minecraft.util.Mth.nextInt(rand, 2 + size, 4 + size * 2)));
        list.add(new PieceWeight(VillageHouse2.class, 15, net.minecraft.util.Mth.nextInt(rand, 0, 1 + size)));
        list.add(new PieceWeight(VillageHouse3.class, 8, net.minecraft.util.Mth.nextInt(rand, size, 3 + size * 2)));
        list.removeIf(pieceWeight -> pieceWeight.villagePiecesLimit == 0);
        return list;
    }

    public static class VillageChurch extends Village
    {
        public VillageChurch() {}

        public VillageChurch(VillageStart start, int type, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 12 - 1, 0);
            }

            BlockState iblockstate = block("nibiru_cobblestone").defaultBlockState();
            BlockState iblockstate1 = this.getBiomeSpecificBlockState(block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            BlockState iblockstate2 = this.getBiomeSpecificBlockState(block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            BlockState iblockstate3 = this.getBiomeSpecificBlockState(block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
            this.generateBox(world, box, 1, 1, 1, 3, 3, 7, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 1, 5, 1, 3, 9, 3, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 1, 0, 0, 3, 0, 8, false, rand, villageStones);
            this.generateBox(world, box, 1, 1, 0, 3, 10, 0, false, rand, villageStones);
            this.generateBox(world, box, 0, 1, 1, 0, 10, 3, false, rand, villageStones);
            this.generateBox(world, box, 4, 1, 1, 4, 10, 3, false, rand, villageStones);
            this.generateBox(world, box, 0, 0, 4, 0, 4, 7, false, rand, villageStones);
            this.generateBox(world, box, 4, 0, 4, 4, 4, 7, false, rand, villageStones);
            this.generateBox(world, box, 1, 1, 8, 3, 4, 8, false, rand, villageStones);
            this.generateBox(world, box, 1, 5, 4, 3, 10, 4, false, rand, villageStones);
            this.generateBox(world, box, 1, 5, 5, 3, 5, 7, false, rand, villageStones);
            this.generateBox(world, box, 0, 9, 0, 4, 9, 4, false, rand, villageStones);
            this.generateBox(world, box, 0, 4, 0, 4, 4, 4, false, rand, villageStones);
            this.placeBlock(world, iblockstate, 0, 11, 2, box);
            this.placeBlock(world, iblockstate, 4, 11, 2, box);
            this.placeBlock(world, iblockstate, 2, 11, 0, box);
            this.placeBlock(world, iblockstate, 2, 11, 4, box);
            this.placeBlock(world, iblockstate, 1, 1, 6, box);
            this.placeBlock(world, iblockstate, 1, 1, 7, box);
            this.placeBlock(world, iblockstate, 2, 1, 7, box);
            this.placeBlock(world, iblockstate, 3, 1, 6, box);
            this.placeBlock(world, iblockstate, 3, 1, 7, box);
            this.placeBlock(world, iblockstate1, 1, 1, 5, box);
            this.placeBlock(world, iblockstate1, 2, 1, 6, box);
            this.placeBlock(world, iblockstate1, 3, 1, 5, box);
            this.placeBlock(world, iblockstate2, 1, 2, 7, box);
            this.placeBlock(world, iblockstate3, 3, 2, 7, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 3, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 4, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 4, 3, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 6, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 7, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 4, 6, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 4, 7, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 6, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 7, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 6, 4, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 7, 4, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 3, 6, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 4, 3, 6, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 3, 8, box);
            this.placeTorch(world, Direction.SOUTH, 2, 4, 7, box);
            this.placeTorch(world, Direction.EAST, 1, 4, 6, box);
            this.placeTorch(world, Direction.WEST, 3, 4, 6, box);
            this.placeTorch(world, Direction.NORTH, 2, 4, 5, box);
            BlockState iblockstate4 = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST);

            for (int i = 1; i <= 9; ++i)
            {
                this.placeBlock(world, iblockstate4, 3, i, 3, box);
            }

            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 2, 1, 0, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 2, 2, 0, box);
            this.createVillageDoor(world, box, rand, 2, 1, 0);

            if (!this.getBlock(world, 2, 0, -1, box).isAir() && this.getBlock(world, 2, -1, -1, box).isAir())
            {
                this.placeBlock(world, iblockstate1, 2, 0, -1, box);

                if (this.getBlock(world, 2, -1, -1, box).getBlock() == block("infected_grass_path"))
                {
                    this.placeBlock(world, block("infected_grass_block").defaultBlockState(), 2, -1, -1, box);
                }
            }
            for (int k = 0; k < 9; ++k)
            {
                for (int j = 0; j < 5; ++j)
                {
                    this.clearCurrentPositionBlocksUpwards(world, j, 12, k, box);
                    this.fillColumnDown(world, iblockstate, j, -1, k, box);
                }
            }
            this.spawnVillagers(world, box, 2, 1, 2, 1);
            return true;
        }

        @Override
        protected int chooseProfession(int villagersSpawnedIn, int currentVillagerProfession)
        {
            return this.structureType == 2 ? 5 : 2;
        }
    }

    public static class VillageField1 extends Village
    {
        private Block cropTypeA;
        private Block cropTypeB;
        private Block cropTypeC;
        private Block cropTypeD;

        public VillageField1() {}

        public VillageField1(VillageStart start, int type, RandomSource rand, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
            this.cropTypeA = this.getRandomCropType(rand);
            this.cropTypeB = this.getRandomCropType(rand);
            this.cropTypeC = this.getRandomCropType(rand);
            this.cropTypeD = this.getRandomCropType(rand);
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            super.writeStructureToNBT(nbt);
            nbt.putString("CA",BuiltInRegistries.BLOCK.getKey(this.cropTypeA).toString());
            nbt.putString("CB",BuiltInRegistries.BLOCK.getKey(this.cropTypeB).toString());
            nbt.putString("CC",BuiltInRegistries.BLOCK.getKey(this.cropTypeC).toString());
            nbt.putString("CD",BuiltInRegistries.BLOCK.getKey(this.cropTypeD).toString());
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            super.readStructureFromNBT(nbt, manager);
            this.cropTypeA = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(nbt.getString("CA")));
            this.cropTypeB = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(nbt.getString("CB")));
            this.cropTypeC = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(nbt.getString("CC")));
            this.cropTypeD = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(nbt.getString("CD")));
        }

        private Block getRandomCropType(RandomSource rand)
        {
            return this.structureType == 2 ? block("terraberry") : block("infected_wheat");
        }

        @SuppressWarnings("deprecation")
        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 4 - 1, 0);
            }

            this.generateBox(world, box, 0, 1, 0, 12, 4, 8, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 1, 0, 1, 2, 0, 7, block("infected_farmland").defaultBlockState(), block("infected_farmland").defaultBlockState(), false);
            this.generateBox(world, box, 4, 0, 1, 5, 0, 7, block("infected_farmland").defaultBlockState(), block("infected_farmland").defaultBlockState(), false);
            this.generateBox(world, box, 7, 0, 1, 8, 0, 7, block("infected_farmland").defaultBlockState(), block("infected_farmland").defaultBlockState(), false);
            this.generateBox(world, box, 10, 0, 1, 11, 0, 7, block("infected_farmland").defaultBlockState(), block("infected_farmland").defaultBlockState(), false);
            this.generateBox(world, box, 0, 0, 0, 0, 0, 8, false, rand, villageLogs);
            this.generateBox(world, box, 6, 0, 0, 6, 0, 8, false, rand, villageLogs);
            this.generateBox(world, box, 12, 0, 0, 12, 0, 8, false, rand, villageLogs);
            this.generateBox(world, box, 1, 0, 0, 11, 0, 0, false, rand, villageLogs);
            this.generateBox(world, box, 1, 0, 8, 11, 0, 8, false, rand, villageLogs);
            this.generateBox(world, box, 3, 0, 1, 3, 0, 7, block("infected_water_fluid_mp").defaultBlockState(), block("infected_water_fluid_mp").defaultBlockState(), false);
            this.generateBox(world, box, 9, 0, 1, 9, 0, 7, block("infected_water_fluid_mp").defaultBlockState(), block("infected_water_fluid_mp").defaultBlockState(), false);

            for (int i = 1; i <= 7; ++i)
            {
                int j = ((CropBlock)this.cropTypeA).getMaxAge();
                int k = j / 3;
                this.placeBlock(world, ((CropBlock)this.cropTypeA).getStateForAge(net.minecraft.util.Mth.nextInt(rand, k, j)), 1, 1, i, box);
                this.placeBlock(world, ((CropBlock)this.cropTypeA).getStateForAge(net.minecraft.util.Mth.nextInt(rand, k, j)), 2, 1, i, box);
                int l = ((CropBlock)this.cropTypeB).getMaxAge();
                int i1 = l / 3;
                this.placeBlock(world, ((CropBlock)this.cropTypeB).getStateForAge(net.minecraft.util.Mth.nextInt(rand, i1, l)), 4, 1, i, box);
                this.placeBlock(world, ((CropBlock)this.cropTypeB).getStateForAge(net.minecraft.util.Mth.nextInt(rand, i1, l)), 5, 1, i, box);
                int j1 = ((CropBlock)this.cropTypeC).getMaxAge();
                int k1 = j1 / 3;
                this.placeBlock(world, ((CropBlock)this.cropTypeC).getStateForAge(net.minecraft.util.Mth.nextInt(rand, k1, j1)), 7, 1, i, box);
                this.placeBlock(world, ((CropBlock)this.cropTypeC).getStateForAge(net.minecraft.util.Mth.nextInt(rand, k1, j1)), 8, 1, i, box);
                int l1 = ((CropBlock)this.cropTypeD).getMaxAge();
                int i2 = l1 / 3;
                this.placeBlock(world, ((CropBlock)this.cropTypeD).getStateForAge(net.minecraft.util.Mth.nextInt(rand, i2, l1)), 10, 1, i, box);
                this.placeBlock(world, ((CropBlock)this.cropTypeD).getStateForAge(net.minecraft.util.Mth.nextInt(rand, i2, l1)), 11, 1, i, box);
            }
            for (int j2 = 0; j2 < 9; ++j2)
            {
                for (int k2 = 0; k2 < 13; ++k2)
                {
                    this.clearCurrentPositionBlocksUpwards(world, k2, 4, j2, box);
                    this.fillColumnDown(world, block("infected_dirt").defaultBlockState(), k2, -1, j2, box);
                }
            }
            return true;
        }
    }

    public static class VillageField2 extends Village
    {
        private Block cropTypeA;
        private Block cropTypeB;

        public VillageField2() {}

        public VillageField2(VillageStart start, int type, RandomSource rand, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
            this.cropTypeA = this.getRandomCropType(rand);
            this.cropTypeB = this.getRandomCropType(rand);
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            super.writeStructureToNBT(nbt);
            nbt.putString("CA",BuiltInRegistries.BLOCK.getKey(this.cropTypeA).toString());
            nbt.putString("CB",BuiltInRegistries.BLOCK.getKey(this.cropTypeB).toString());
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            super.readStructureFromNBT(nbt, manager);
            this.cropTypeA = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(nbt.getString("CA")));
            this.cropTypeB = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(nbt.getString("CB")));
        }

        private Block getRandomCropType(RandomSource rand)
        {
            return this.structureType == 2 ? block("terraberry") : block("infected_wheat");
        }

        @SuppressWarnings("deprecation")
        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 4 - 1, 0);
            }

            this.generateBox(world, box, 0, 1, 0, 6, 4, 8, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 1, 0, 1, 2, 0, 7, block("infected_farmland").defaultBlockState(), block("infected_farmland").defaultBlockState(), false);
            this.generateBox(world, box, 4, 0, 1, 5, 0, 7, block("infected_farmland").defaultBlockState(), block("infected_farmland").defaultBlockState(), false);
            this.generateBox(world, box, 0, 0, 0, 0, 0, 8, false, rand, villageLogs);
            this.generateBox(world, box, 6, 0, 0, 6, 0, 8, false, rand, villageLogs);
            this.generateBox(world, box, 1, 0, 0, 5, 0, 0, false, rand, villageLogs);
            this.generateBox(world, box, 1, 0, 8, 5, 0, 8, false, rand, villageLogs);
            this.generateBox(world, box, 3, 0, 1, 3, 0, 7, block("infected_water_fluid_mp").defaultBlockState(), block("infected_water_fluid_mp").defaultBlockState(), false);

            for (int i = 1; i <= 7; ++i)
            {
                int j = ((CropBlock)this.cropTypeA).getMaxAge();
                int k = j / 3;
                this.placeBlock(world, ((CropBlock)this.cropTypeA).getStateForAge(net.minecraft.util.Mth.nextInt(rand, k, j)), 1, 1, i, box);
                this.placeBlock(world, ((CropBlock)this.cropTypeA).getStateForAge(net.minecraft.util.Mth.nextInt(rand, k, j)), 2, 1, i, box);
                int l = ((CropBlock)this.cropTypeB).getMaxAge();
                int i1 = l / 3;
                this.placeBlock(world, ((CropBlock)this.cropTypeB).getStateForAge(net.minecraft.util.Mth.nextInt(rand, i1, l)), 4, 1, i, box);
                this.placeBlock(world, ((CropBlock)this.cropTypeB).getStateForAge(net.minecraft.util.Mth.nextInt(rand, i1, l)), 5, 1, i, box);
            }
            for (int j1 = 0; j1 < 9; ++j1)
            {
                for (int k1 = 0; k1 < 7; ++k1)
                {
                    this.clearCurrentPositionBlocksUpwards(world, k1, 4, j1, box);
                    this.fillColumnDown(world, block("infected_dirt").defaultBlockState(), k1, -1, j1, box);
                }
            }
            return true;
        }
    }

    public static class VillageHall extends Village
    {
        public VillageHall() {}

        public VillageHall(VillageStart start, int type, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 7 - 1, 0);
            }

            BlockState iblockstate = this.getBiomeSpecificBlockState(block("nibiru_cobblestone").defaultBlockState());
            BlockState iblockstate1 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            BlockState iblockstate2 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            BlockState iblockstate3 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            BlockState iblockstate4 = this.getBiomeSpecificBlockState(block("infected_oak_planks").defaultBlockState());
            BlockState iblockstate5 = this.getBiomeSpecificBlockState(block("infected_oak_log").defaultBlockState());
            BlockState iblockstate6 = this.getBiomeSpecificBlockState(block("infected_oak_fence").defaultBlockState());
            this.generateBox(world, box, 1, 1, 1, 7, 4, 4, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 2, 1, 6, 8, 4, 10, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 2, 0, 6, 8, 0, 10, false, rand, villageDirts);
            this.placeBlock(world, iblockstate, 6, 0, 6, box);
            this.generateBox(world, box, 2, 1, 6, 2, 1, 10, iblockstate6, iblockstate6, false);
            this.generateBox(world, box, 8, 1, 6, 8, 1, 10, iblockstate6, iblockstate6, false);
            this.generateBox(world, box, 3, 1, 10, 7, 1, 10, iblockstate6, iblockstate6, false);
            this.generateBox(world, box, 1, 0, 1, 7, 0, 4, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 0, 0, 0, 3, 5, false, rand, villageStones);
            this.generateBox(world, box, 8, 0, 0, 8, 3, 5, false, rand, villageStones);
            this.generateBox(world, box, 1, 0, 0, 7, 1, 0, false, rand, villageStones);
            this.generateBox(world, box, 1, 0, 5, 7, 1, 5, false, rand, villageStones);
            this.generateBox(world, box, 1, 2, 0, 7, 3, 0, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 2, 5, 7, 3, 5, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 4, 1, 8, 4, 1, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 4, 4, 8, 4, 4, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 5, 2, 8, 5, 3, false, rand, villagePlanks);
            this.placeBlock(world, iblockstate4, 0, 4, 2, box);
            this.placeBlock(world, iblockstate4, 0, 4, 3, box);
            this.placeBlock(world, iblockstate4, 8, 4, 2, box);
            this.placeBlock(world, iblockstate4, 8, 4, 3, box);

            for (int i = -1; i <= 2; ++i)
            {
                for (int j = 0; j <= 8; ++j)
                {
                    this.placeBlock(world, iblockstate1, j, 4 + i, i, box);
                    this.placeBlock(world, iblockstate2, j, 4 + i, 5 - i, box);
                }
            }

            this.placeBlock(world, iblockstate5, 0, 2, 1, box);
            this.placeBlock(world, iblockstate5, 0, 2, 4, box);
            this.placeBlock(world, iblockstate5, 8, 2, 1, box);
            this.placeBlock(world, iblockstate5, 8, 2, 4, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 3, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 2, 3, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 2, 5, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 3, 2, 5, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 5, 2, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 6, 2, 5, box);
            this.placeBlock(world, iblockstate6, 2, 1, 3, box);
            this.placeBlock(world, block("infected_oak_pressure_plate").defaultBlockState(), 2, 2, 3, box);
            this.placeBlock(world, iblockstate4, 1, 1, 4, box);
            this.placeBlock(world, iblockstate1, 2, 1, 4, box);
            this.placeBlock(world, iblockstate3, 1, 1, 3, box);
            this.generateBox(world, box, 5, 0, 1, 7, 0, 3, block("infected_stone_bricks_slab").defaultBlockState().setValue(SlabBlock.TYPE,SlabType.DOUBLE), block("infected_stone_bricks_slab").defaultBlockState().setValue(SlabBlock.TYPE,SlabType.DOUBLE), false);
            this.placeBlock(world, block("infected_stone_bricks_slab").defaultBlockState().setValue(SlabBlock.TYPE,SlabType.DOUBLE), 6, 1, 1, box);
            this.placeBlock(world, block("infected_stone_bricks_slab").defaultBlockState().setValue(SlabBlock.TYPE,SlabType.DOUBLE), 6, 1, 2, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 2, 1, 0, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 2, 2, 0, box);
            this.placeTorch(world, Direction.NORTH, 2, 3, 1, box);
            this.createVillageDoor(world, box, rand, 2, 1, 0);

            if (!this.getBlock(world, 2, 0, -1, box).isAir() && this.getBlock(world, 2, -1, -1, box).isAir())
            {
                this.placeBlock(world, iblockstate1, 2, 0, -1, box);

                if (this.getBlock(world, 2, -1, -1, box).getBlock() == block("infected_grass_path"))
                {
                    this.placeBlock(world, block("infected_grass_block").defaultBlockState(), 2, -1, -1, box);
                }
            }

            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 6, 1, 5, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 6, 2, 5, box);
            this.placeTorch(world, Direction.SOUTH, 6, 3, 4, box);
            this.createVillageDoor(world, box, rand, 6, 1, 5);

            for (int k = 0; k < 5; ++k)
            {
                for (int l = 0; l < 9; ++l)
                {
                    this.clearCurrentPositionBlocksUpwards(world, l, 7, k, box);
                    this.fillColumnDown(world, iblockstate, l, -1, k, box);
                }
            }
            this.spawnVillagers(world, box, 4, 1, 2, 2);
            return true;
        }

        @Override
        protected int chooseProfession(int villagersSpawned, int currentVillagerProfession)
        {
            return villagersSpawned == 0 ? this.structureType == 2 ? 4 : 2 : super.chooseProfession(villagersSpawned, currentVillagerProfession);
        }
    }

    public static class VillageHouse1 extends Village
    {
        public VillageHouse1() {}

        public VillageHouse1(VillageStart start, int type, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 9 - 1, 0);
            }

            BlockState iblockstate = this.getBiomeSpecificBlockState(block("nibiru_cobblestone").defaultBlockState());
            BlockState iblockstate1 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            BlockState iblockstate2 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            BlockState iblockstate3 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
            BlockState iblockstate4 = this.getBiomeSpecificBlockState(block("infected_oak_planks").defaultBlockState());
            BlockState iblockstate5 = this.getBiomeSpecificBlockState(block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            BlockState iblockstate6 = this.getBiomeSpecificBlockState(block("infected_oak_fence").defaultBlockState());
            this.generateBox(world, box, 1, 1, 1, 7, 5, 4, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 0, 0, 0, 8, 0, 5, false, rand, villageStones);
            this.generateBox(world, box, 0, 5, 0, 8, 5, 5, false, rand, villageStones);
            this.generateBox(world, box, 0, 6, 1, 8, 6, 4, false, rand, villageStones);
            this.generateBox(world, box, 0, 7, 2, 8, 7, 3, false, rand, villageStones);

            for (int i = -1; i <= 2; ++i)
            {
                for (int j = 0; j <= 8; ++j)
                {
                    this.placeBlock(world, iblockstate1, j, 6 + i, i, box);
                    this.placeBlock(world, iblockstate2, j, 6 + i, 5 - i, box);
                }
            }

            this.generateBox(world, box, 0, 1, 0, 0, 1, 5, false, rand, villageStones);
            this.generateBox(world, box, 1, 1, 5, 8, 1, 5, false, rand, villageStones);
            this.generateBox(world, box, 8, 1, 0, 8, 1, 4, false, rand, villageStones);
            this.generateBox(world, box, 2, 1, 0, 7, 1, 0, false, rand, villageStones);
            this.generateBox(world, box, 0, 2, 0, 0, 4, 0, false, rand, villageStones);
            this.generateBox(world, box, 0, 2, 5, 0, 4, 5, false, rand, villageStones);
            this.generateBox(world, box, 8, 2, 5, 8, 4, 5, false, rand, villageStones);
            this.generateBox(world, box, 8, 2, 0, 8, 4, 0, false, rand, villageStones);
            this.generateBox(world, box, 0, 2, 1, 0, 4, 4, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 2, 5, 7, 4, 5, false, rand, villagePlanks);
            this.generateBox(world, box, 8, 2, 1, 8, 4, 4, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 2, 0, 7, 4, 0, false, rand, villagePlanks);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 4, 2, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 5, 2, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 6, 2, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 4, 3, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 5, 3, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 6, 3, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 3, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 3, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 3, 3, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 2, 3, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 3, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 3, 3, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 2, 5, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 3, 2, 5, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 5, 2, 5, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 6, 2, 5, box);
            this.generateBox(world, box, 1, 4, 1, 7, 4, 1, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 4, 4, 7, 4, 4, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 3, 4, 7, 3, 4, block("infected_oak_bookshelf").defaultBlockState(), block("infected_oak_bookshelf").defaultBlockState(), false);
            this.placeBlock(world, iblockstate4, 7, 1, 4, box);
            this.placeBlock(world, iblockstate3, 7, 1, 3, box);
            this.placeBlock(world, iblockstate1, 6, 1, 4, box);
            this.placeBlock(world, iblockstate1, 5, 1, 4, box);
            this.placeBlock(world, iblockstate1, 4, 1, 4, box);
            this.placeBlock(world, iblockstate1, 3, 1, 4, box);
            this.placeBlock(world, iblockstate6, 6, 1, 3, box);
            this.placeBlock(world, block("infected_oak_pressure_plate").defaultBlockState(), 6, 2, 3, box);
            this.placeBlock(world, iblockstate6, 4, 1, 3, box);
            this.placeBlock(world, block("infected_oak_pressure_plate").defaultBlockState(), 4, 2, 3, box);
            this.placeBlock(world, block("infected_crafting_table").defaultBlockState(), 7, 1, 1, box);
            this.generateChest(world, box, rand, 7, 2, 1, ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_village_library"));
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 1, 1, 0, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 1, 2, 0, box);
            this.createVillageDoor(world, box, rand, 1, 1, 0);

            if (!this.getBlock(world, 1, 0, -1, box).isAir() && this.getBlock(world, 1, -1, -1, box).isAir())
            {
                this.placeBlock(world, iblockstate5, 1, 0, -1, box);

                if (this.getBlock(world, 1, -1, -1, box).getBlock() == block("infected_grass_path"))
                {
                    this.placeBlock(world, block("infected_grass_block").defaultBlockState(), 1, -1, -1, box);
                }
            }
            for (int l = 0; l < 6; ++l)
            {
                for (int k = 0; k < 9; ++k)
                {
                    this.clearCurrentPositionBlocksUpwards(world, k, 9, l, box);
                    this.fillColumnDown(world, iblockstate, k, -1, l, box);
                }
            }
            this.spawnVillagers(world, box, 2, 1, 2, 1);
            return true;
        }

        @Override
        protected int chooseProfession(int villagersSpawned, int currentVillagerProfession)
        {
            return this.structureType == 2 ? 4 : 1;
        }
    }

    public static class VillageHouse2 extends Village
    {
        private boolean hasMadeChest;

        public VillageHouse2() {}

        public VillageHouse2(VillageStart start, int type, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            super.writeStructureToNBT(nbt);
            nbt.putBoolean("Chest", this.hasMadeChest);
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            super.readStructureFromNBT(nbt, manager);
            this.hasMadeChest = nbt.getBoolean("Chest");
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 6 - 1, 0);
            }

            BlockState iblockstate = block("nibiru_cobblestone").defaultBlockState();
            BlockState iblockstate1 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            BlockState iblockstate2 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            BlockState iblockstate3 = this.getBiomeSpecificBlockState(block("infected_oak_planks").defaultBlockState());
            BlockState iblockstate4 = this.getBiomeSpecificBlockState(block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            BlockState iblockstate6 = this.getBiomeSpecificBlockState(block("infected_oak_fence").defaultBlockState());
            this.generateBox(world, box, 0, 1, 0, 9, 4, 6, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 0, 0, 0, 9, 0, 6, false, rand, villageStones);
            this.generateBox(world, box, 0, 4, 0, 9, 4, 6, false, rand, villageStones);
            this.generateBox(world, box, 0, 5, 0, 9, 5, 6, block("infected_stone_bricks_slab").defaultBlockState(), block("infected_stone_bricks_slab").defaultBlockState(), false);
            this.generateBox(world, box, 1, 5, 1, 8, 5, 5, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 1, 1, 0, 2, 3, 0, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 1, 0, 0, 4, 0, false, rand, villageLogs);
            this.generateBox(world, box, 3, 1, 0, 3, 4, 0, false, rand, villageLogs);
            this.generateBox(world, box, 0, 1, 6, 0, 4, 6, false, rand, villageLogs);
            this.placeBlock(world, iblockstate3, 3, 3, 1, box);
            this.generateBox(world, box, 3, 1, 2, 3, 3, 2, false, rand, villagePlanks);
            this.generateBox(world, box, 4, 1, 3, 5, 3, 3, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 1, 1, 0, 3, 5, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 1, 6, 5, 3, 6, false, rand, villagePlanks);
            this.generateBox(world, box, 5, 1, 0, 5, 3, 0, iblockstate6, iblockstate6, false);
            this.generateBox(world, box, 9, 1, 0, 9, 3, 0, iblockstate6, iblockstate6, false);
            this.generateBox(world, box, 6, 1, 4, 9, 4, 6, false, rand, villageStones);
            BlockState lava = rand.nextInt(100) == 0 ? block("nuclear_waste_fluid_block").defaultBlockState() : Blocks.LAVA.defaultBlockState();
            this.placeBlock(world, lava, 7, 1, 5, box);
            this.placeBlock(world, lava, 8, 1, 5, box);
            this.placeBlock(world, Blocks.IRON_BARS.defaultBlockState(), 9, 2, 5, box);
            this.placeBlock(world, Blocks.IRON_BARS.defaultBlockState(), 9, 2, 4, box);
            this.generateBox(world, box, 7, 2, 4, 8, 2, 5, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.placeBlock(world, iblockstate, 6, 1, 3, box);
            this.placeBlock(world, block("infected_furnace").defaultBlockState(), 6, 2, 3, box);
            this.placeBlock(world, block("infected_furnace").defaultBlockState(), 6, 3, 3, box);
            this.placeBlock(world, block("infected_stone_bricks_slab").defaultBlockState().setValue(SlabBlock.TYPE,SlabType.DOUBLE), 8, 1, 1, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 4, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 2, 6, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 4, 2, 6, box);
            this.placeBlock(world, iblockstate6, 2, 1, 4, box);
            this.placeBlock(world, block("infected_oak_pressure_plate").defaultBlockState(), 2, 2, 4, box);
            this.placeBlock(world, iblockstate3, 1, 1, 5, box);
            this.placeBlock(world, iblockstate1, 2, 1, 5, box);
            this.placeBlock(world, iblockstate2, 1, 1, 4, box);

            if (!this.hasMadeChest && box.isInside(new BlockPos(this.getWorldX(5, 5), this.getWorldY(1), this.getWorldZ(5, 5))))
            {
                this.hasMadeChest = true;
                this.generateChest(world, box, rand, 5, 1, 5, ResourceLocation.fromNamespaceAndPath("moreplanets","chests/nibiru_village_blacksmith"));
            }
            for (int i = 6; i <= 8; ++i)
            {
                if (!this.getBlock(world, i, 0, -1, box).isAir() && this.getBlock(world, i, -1, -1, box).isAir())
                {
                    this.placeBlock(world, iblockstate4, i, 0, -1, box);

                    if (this.getBlock(world, i, -1, -1, box).getBlock() == block("infected_grass_path"))
                    {
                        this.placeBlock(world, block("infected_grass_block").defaultBlockState(), i, -1, -1, box);
                    }
                }
            }
            for (int k = 0; k < 7; ++k)
            {
                for (int j = 0; j < 10; ++j)
                {
                    this.clearCurrentPositionBlocksUpwards(world, j, 6, k, box);
                    this.fillColumnDown(world, iblockstate, j, -1, k, box);
                }
            }
            this.spawnVillagers(world, box, 7, 1, 1, 1);
            return true;
        }

        @Override
        protected int chooseProfession(int villagersSpawned, int currentVillagerProfession)
        {
            return this.structureType == 2 ? 3 : 0;
        }
    }

    public static class VillageHouse3 extends Village
    {
        public VillageHouse3() {}

        public VillageHouse3(VillageStart start, int type, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 7 - 1, 0);
            }

            BlockState iblockstate = this.getBiomeSpecificBlockState(block("nibiru_cobblestone").defaultBlockState());
            BlockState iblockstate1 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            BlockState iblockstate2 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH));
            BlockState iblockstate3 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.EAST));
            BlockState iblockstate4 = this.getBiomeSpecificBlockState(block("infected_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.WEST));
            BlockState iblockstate5 = this.getBiomeSpecificBlockState(block("infected_oak_planks").defaultBlockState());
            BlockState iblockstate6 = this.getBiomeSpecificBlockState(block("infected_oak_log").defaultBlockState());
            this.generateBox(world, box, 1, 1, 1, 7, 4, 4, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 2, 1, 6, 8, 4, 10, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 2, 0, 5, 8, 0, 10, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 0, 1, 7, 0, 4, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 0, 0, 0, 3, 5, false, rand, villageStones);
            this.generateBox(world, box, 8, 0, 0, 8, 3, 10, false, rand, villageStones);
            this.generateBox(world, box, 1, 0, 0, 7, 2, 0, false, rand, villageStones);
            this.generateBox(world, box, 1, 0, 5, 2, 1, 5, false, rand, villageStones);
            this.generateBox(world, box, 2, 0, 6, 2, 3, 10, false, rand, villageStones);
            this.generateBox(world, box, 3, 0, 10, 7, 3, 10, false, rand, villageStones);
            this.generateBox(world, box, 1, 2, 0, 7, 3, 0, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 2, 5, 2, 3, 5, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 4, 1, 8, 4, 1, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 4, 4, 3, 4, 4, false, rand, villagePlanks);
            this.generateBox(world, box, 0, 5, 2, 8, 5, 3, false, rand, villagePlanks);
            this.placeBlock(world, iblockstate5, 0, 4, 2, box);
            this.placeBlock(world, iblockstate5, 0, 4, 3, box);
            this.placeBlock(world, iblockstate5, 8, 4, 2, box);
            this.placeBlock(world, iblockstate5, 8, 4, 3, box);
            this.placeBlock(world, iblockstate5, 8, 4, 4, box);

            for (int i = -1; i <= 2; ++i)
            {
                for (int j = 0; j <= 8; ++j)
                {
                    this.placeBlock(world, iblockstate1, j, 4 + i, i, box);

                    if ((i > -1 || j <= 1) && (i > 0 || j <= 3) && (i > 1 || j != 5))
                    {
                        this.placeBlock(world, iblockstate2, j, 4 + i, 5 - i, box);
                    }
                }
            }

            this.generateBox(world, box, 3, 4, 5, 3, 4, 10, false, rand, villagePlanks);
            this.generateBox(world, box, 7, 4, 2, 7, 4, 10, false, rand, villagePlanks);
            this.generateBox(world, box, 4, 5, 4, 4, 5, 10, false, rand, villagePlanks);
            this.generateBox(world, box, 6, 5, 4, 6, 5, 10, false, rand, villagePlanks);
            this.generateBox(world, box, 5, 6, 3, 5, 6, 10, false, rand, villagePlanks);

            for (int k = 4; k >= 1; --k)
            {
                this.placeBlock(world, iblockstate5, k, 2 + k, 7 - k, box);

                for (int k1 = 8 - k; k1 <= 10; ++k1)
                {
                    this.placeBlock(world, iblockstate3, k, 2 + k, k1, box);
                }
            }

            this.placeBlock(world, iblockstate5, 6, 6, 3, box);
            this.placeBlock(world, iblockstate5, 7, 5, 4, box);
            this.placeBlock(world, iblockstate4, 6, 6, 4, box);

            for (int l = 6; l <= 8; ++l)
            {
                for (int l1 = 5; l1 <= 10; ++l1)
                {
                    this.placeBlock(world, iblockstate4, l, 12 - l, l1, box);
                }
            }

            this.placeBlock(world, iblockstate6, 0, 2, 1, box);
            this.placeBlock(world, iblockstate6, 0, 2, 4, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 3, box);
            this.placeBlock(world, iblockstate6, 4, 2, 0, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 5, 2, 0, box);
            this.placeBlock(world, iblockstate6, 6, 2, 0, box);
            this.placeBlock(world, iblockstate6, 8, 2, 1, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 2, 3, box);
            this.placeBlock(world, iblockstate6, 8, 2, 4, box);
            this.placeBlock(world, iblockstate5, 8, 2, 5, box);
            this.placeBlock(world, iblockstate6, 8, 2, 6, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 2, 7, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 8, 2, 8, box);
            this.placeBlock(world, iblockstate6, 8, 2, 9, box);
            this.placeBlock(world, iblockstate6, 2, 2, 6, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 2, 7, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 2, 8, box);
            this.placeBlock(world, iblockstate6, 2, 2, 9, box);
            this.placeBlock(world, iblockstate6, 4, 4, 10, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 5, 4, 10, box);
            this.placeBlock(world, iblockstate6, 6, 4, 10, box);
            this.placeBlock(world, iblockstate5, 5, 5, 10, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 2, 1, 0, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 2, 2, 0, box);
            this.placeTorch(world, Direction.NORTH, 2, 3, 1, box);
            this.createVillageDoor(world, box, rand, 2, 1, 0);
            this.generateBox(world, box, 1, 0, -1, 3, 2, -1, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);

            if (!this.getBlock(world, 2, 0, -1, box).isAir() && this.getBlock(world, 2, -1, -1, box).isAir())
            {
                this.placeBlock(world, iblockstate1, 2, 0, -1, box);

                if (this.getBlock(world, 2, -1, -1, box).getBlock() == block("infected_grass_path"))
                {
                    this.placeBlock(world, block("infected_grass_block").defaultBlockState(), 2, -1, -1, box);
                }
            }
            for (int i1 = 0; i1 < 5; ++i1)
            {
                for (int i2 = 0; i2 < 9; ++i2)
                {
                    this.clearCurrentPositionBlocksUpwards(world, i2, 7, i1, box);
                    this.fillColumnDown(world, iblockstate, i2, -1, i1, box);
                }
            }
            for (int j1 = 5; j1 < 11; ++j1)
            {
                for (int j2 = 2; j2 < 9; ++j2)
                {
                    this.clearCurrentPositionBlocksUpwards(world, j2, 7, j1, box);
                    this.fillColumnDown(world, iblockstate, j2, -1, j1, box);
                }
            }
            this.spawnVillagers(world, box, 4, 1, 2, 2);
            return true;
        }
    }

    public static class VillageHouse4Garden extends Village
    {
        private boolean isRoofAccessible;

        public VillageHouse4Garden() {}

        public VillageHouse4Garden(VillageStart start, int type, RandomSource rand, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
            this.isRoofAccessible = rand.nextBoolean();
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            super.writeStructureToNBT(nbt);
            nbt.putBoolean("Terrace", this.isRoofAccessible);
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            super.readStructureFromNBT(nbt, manager);
            this.isRoofAccessible = nbt.getBoolean("Terrace");
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 6 - 1, 0);
            }

            BlockState iblockstate = this.getBiomeSpecificBlockState(block("nibiru_cobblestone").defaultBlockState());
            BlockState iblockstate1 = this.getBiomeSpecificBlockState(block("infected_oak_planks").defaultBlockState());
            BlockState iblockstate2 = this.getBiomeSpecificBlockState(block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            BlockState iblockstate4 = this.getBiomeSpecificBlockState(block("infected_oak_fence").defaultBlockState());
            this.generateBox(world, box, 0, 0, 0, 4, 0, 4, false, rand, villageStones);
            this.generateBox(world, box, 0, 4, 0, 4, 4, 4, false, rand, villageLogs);
            this.generateBox(world, box, 1, 4, 1, 3, 4, 3, false, rand, villagePlanks);
            this.placeBlock(world, iblockstate, 0, 1, 0, box);
            this.placeBlock(world, iblockstate, 0, 2, 0, box);
            this.placeBlock(world, iblockstate, 0, 3, 0, box);
            this.placeBlock(world, iblockstate, 4, 1, 0, box);
            this.placeBlock(world, iblockstate, 4, 2, 0, box);
            this.placeBlock(world, iblockstate, 4, 3, 0, box);
            this.placeBlock(world, iblockstate, 0, 1, 4, box);
            this.placeBlock(world, iblockstate, 0, 2, 4, box);
            this.placeBlock(world, iblockstate, 0, 3, 4, box);
            this.placeBlock(world, iblockstate, 4, 1, 4, box);
            this.placeBlock(world, iblockstate, 4, 2, 4, box);
            this.placeBlock(world, iblockstate, 4, 3, 4, box);
            this.generateBox(world, box, 0, 1, 1, 0, 3, 3, false, rand, villagePlanks);
            this.generateBox(world, box, 4, 1, 1, 4, 3, 3, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 1, 4, 3, 3, 4, false, rand, villagePlanks);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 2, 2, 4, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 4, 2, 2, box);
            this.placeBlock(world, iblockstate1, 1, 1, 0, box);
            this.placeBlock(world, iblockstate1, 1, 2, 0, box);
            this.placeBlock(world, iblockstate1, 1, 3, 0, box);
            this.placeBlock(world, iblockstate1, 2, 3, 0, box);
            this.placeBlock(world, iblockstate1, 3, 3, 0, box);
            this.placeBlock(world, iblockstate1, 3, 2, 0, box);
            this.placeBlock(world, iblockstate1, 3, 1, 0, box);

            if (!this.getBlock(world, 2, 0, -1, box).isAir() && this.getBlock(world, 2, -1, -1, box).isAir())
            {
                this.placeBlock(world, iblockstate2, 2, 0, -1, box);

                if (this.getBlock(world, 2, -1, -1, box).getBlock() == block("infected_grass_path"))
                {
                    this.placeBlock(world, block("infected_grass_block").defaultBlockState(), 2, -1, -1, box);
                }
            }

            this.generateBox(world, box, 1, 1, 1, 3, 3, 3, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);

            if (this.isRoofAccessible)
            {
                this.placeBlock(world, iblockstate4, 0, 5, 0, box);
                this.placeBlock(world, iblockstate4, 1, 5, 0, box);
                this.placeBlock(world, iblockstate4, 2, 5, 0, box);
                this.placeBlock(world, iblockstate4, 3, 5, 0, box);
                this.placeBlock(world, iblockstate4, 4, 5, 0, box);
                this.placeBlock(world, iblockstate4, 0, 5, 4, box);
                this.placeBlock(world, iblockstate4, 1, 5, 4, box);
                this.placeBlock(world, iblockstate4, 2, 5, 4, box);
                this.placeBlock(world, iblockstate4, 3, 5, 4, box);
                this.placeBlock(world, iblockstate4, 4, 5, 4, box);
                this.placeBlock(world, iblockstate4, 4, 5, 1, box);
                this.placeBlock(world, iblockstate4, 4, 5, 2, box);
                this.placeBlock(world, iblockstate4, 4, 5, 3, box);
                this.placeBlock(world, iblockstate4, 0, 5, 1, box);
                this.placeBlock(world, iblockstate4, 0, 5, 2, box);
                this.placeBlock(world, iblockstate4, 0, 5, 3, box);
            }

            if (this.isRoofAccessible)
            {
                BlockState iblockstate5 = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.SOUTH);
                this.placeBlock(world, iblockstate5, 3, 1, 3, box);
                this.placeBlock(world, iblockstate5, 3, 2, 3, box);
                this.placeBlock(world, iblockstate5, 3, 3, 3, box);
                this.placeBlock(world, iblockstate5, 3, 4, 3, box);
            }

            this.placeTorch(world, Direction.NORTH, 2, 3, 1, box);

            for (int j = 0; j < 5; ++j)
            {
                for (int i = 0; i < 5; ++i)
                {
                    this.clearCurrentPositionBlocksUpwards(world, i, 6, j, box);
                    this.fillColumnDown(world, iblockstate, i, -1, j, box);
                }
            }
            this.spawnVillagers(world, box, 1, 1, 2, 1);
            return true;
        }
    }

    public static class VillagePath extends VillageRoad
    {
        private int length;

        public VillagePath() {}

        public VillagePath(VillageStart start, int type, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
            this.length = Math.max(box.getXSpan(), box.getZSpan());
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            super.writeStructureToNBT(nbt);
            nbt.putInt("Length", this.length);
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            super.readStructureFromNBT(nbt, manager);
            this.length = nbt.getInt("Length");
        }

        @Override
        public void buildComponent(LegacyDungeonPiece component, List<LegacyDungeonPiece> list, RandomSource rand)
        {
            boolean flag = false;

            for (int i = rand.nextInt(5); i < this.length - 8; i += 2 + rand.nextInt(5))
            {
                LegacyDungeonPiece structurecomponent = this.getNextComponentNN((VillageStart)component, list, rand, 0, i);

                if (structurecomponent != null)
                {
                    i += Math.max(structurecomponent.getBoundingBox().getXSpan(), structurecomponent.getBoundingBox().getZSpan());
                    flag = true;
                }
            }

            for (int j = rand.nextInt(5); j < this.length - 8; j += 2 + rand.nextInt(5))
            {
                LegacyDungeonPiece structurecomponent1 = this.getNextComponentPP((VillageStart)component, list, rand, 0, j);

                if (structurecomponent1 != null)
                {
                    j += Math.max(structurecomponent1.getBoundingBox().getXSpan(), structurecomponent1.getBoundingBox().getZSpan());
                    flag = true;
                }
            }

            Direction facing = this.getOrientation();

            if (flag && rand.nextInt(3) > 0 && facing != null)
            {
                switch (facing)
                {
                    case SOUTH:
                        this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY(), this.boundingBox.maxZ() - 2, Direction.WEST, this.getGenDepth());
                        break;
                    case WEST:
                        this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.minX(), this.boundingBox.minY(), this.boundingBox.minZ() - 1, Direction.NORTH, this.getGenDepth());
                        break;
                    case EAST:
                        this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.maxX() - 2, this.boundingBox.minY(), this.boundingBox.minZ() - 1, Direction.NORTH, this.getGenDepth());
                        break;
                    default:
                        this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY(), this.boundingBox.minZ(), Direction.WEST, this.getGenDepth());
                        break;
                }
            }

            if (flag && rand.nextInt(3) > 0 && facing != null)
            {
                switch (facing)
                {
                    case SOUTH:
                        this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY(), this.boundingBox.maxZ() - 2, Direction.EAST, this.getGenDepth());
                        break;
                    case WEST:
                        this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.minX(), this.boundingBox.minY(), this.boundingBox.maxZ() + 1, Direction.SOUTH, this.getGenDepth());
                        break;
                    case EAST:
                        this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.maxX() - 2, this.boundingBox.minY(), this.boundingBox.maxZ() + 1, Direction.SOUTH, this.getGenDepth());
                        break;
                    default:
                        this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY(), this.boundingBox.minZ(), Direction.EAST, this.getGenDepth());
                        break;
                }
            }
        }

        public static BoundingBox findPieceBox(VillageStart start, List<LegacyDungeonPiece> list, RandomSource rand, int x, int y, int z, Direction facing)
        {
            for (int i = 7 * net.minecraft.util.Mth.nextInt(rand, 3, 5); i >= 7; i -= 7)
            {
                BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 3, 3, i, facing);

                if (findIntersecting(list, box) == null)
                {
                    return box;
                }
            }
            return null;
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            BlockState iblockstate = this.getBiomeSpecificBlockState(block("infected_grass_path").defaultBlockState());
            BlockState iblockstate1 = this.getBiomeSpecificBlockState(block("infected_oak_planks").defaultBlockState());

            for (int i = this.boundingBox.minX(); i <= this.boundingBox.maxX(); ++i)
            {
                for (int j = this.boundingBox.minZ(); j <= this.boundingBox.maxZ(); ++j)
                {
                    BlockPos blockpos = new BlockPos(i, 64, j);

                    if (box.isInside(blockpos))
                    {
                        blockpos = world.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,blockpos).below();

                        if (blockpos.getY() < world.getSeaLevel())
                        {
                            blockpos = new BlockPos(blockpos.getX(), world.getSeaLevel() - 1, blockpos.getZ());
                        }

                        while (blockpos.getY() >= world.getSeaLevel() - 1)
                        {
                            BlockState iblockstate4 = world.getBlockState(blockpos);

                            if ((iblockstate4.getBlock() == block("infected_grass_block") || iblockstate4.getBlock() == block("green_vein_grass_block")) && world.isEmptyBlock(blockpos.above()))
                            {
                                world.setBlock(blockpos, iblockstate, 2);
                                break;
                            }
                            if (!iblockstate4.getFluidState().isEmpty())
                            {
                                world.setBlock(blockpos, iblockstate1, 2);
                                break;
                            }
                            blockpos = blockpos.below();
                        }
                    }
                }
            }
            return true;
        }
    }

    public static class PieceWeight
    {
        public final Class<? extends Village> villagePieceClass;
        public final int villagePieceWeight;
        public int villagePiecesSpawned;
        public final int villagePiecesLimit;

        public PieceWeight(Class<? extends Village> clazz, int weight, int limit)
        {
            this.villagePieceClass = clazz;
            this.villagePieceWeight = weight;
            this.villagePiecesLimit = limit;
        }

        public boolean canSpawnMoreVillagePiecesOfType(int type)
        {
            return this.villagePiecesLimit == 0 || this.villagePiecesSpawned < this.villagePiecesLimit;
        }

        public boolean canSpawnMoreVillagePieces()
        {
            return this.villagePiecesLimit == 0 || this.villagePiecesSpawned < this.villagePiecesLimit;
        }
    }

    public abstract static class VillageRoad extends Village
    {
        public VillageRoad() {}

        protected VillageRoad(VillageStart start, int type)
        {
            super(start, type);
        }
    }

    public static class VillageStart extends VillageWell
    {
        
        public int terrainType;
        public PieceWeight structVillagePieceWeight;
        public List<PieceWeight> structureVillageWeightedPieceList;
        public final List<LegacyDungeonPiece> pendingHouses = new ArrayList<>();
        public final List<LegacyDungeonPiece> pendingRoads = new ArrayList<>();
        public String biome;

        public VillageStart() {}

        public VillageStart(String biome, RandomSource rand, int x, int z, List<PieceWeight> list, int type)
        {
            super(null, 0, rand, x, z);
            
            this.structureVillageWeightedPieceList = list;
            this.terrainType = type;
            
            this.biome = biome;
            this.startPiece = this;

            if (biome.equals("infected_desert"))
            {
                this.structureType = 1;
            }
            else if (biome.contains("green_vein"))
            {
                this.structureType = 2;
            }
            this.setVillageType(this.structureType);
        }
    }

    public static class VillageTorch extends Village
    {
        public VillageTorch() {}

        public VillageTorch(VillageStart start, int type, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
        }

        public static BoundingBox findPieceBox(VillageStart start, List<LegacyDungeonPiece> list, int x, int y, int z, Direction facing)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 3, 4, 2, facing);
            return findIntersecting(list, box) != null ? null : box;
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 4 - 1, 0);
            }
            BlockState iblockstate = this.getBiomeSpecificBlockState(block("infected_oak_fence").defaultBlockState());
            this.generateBox(world, box, 0, 0, 0, 2, 3, 1, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.placeBlock(world, iblockstate, 1, 0, 0, box);
            this.placeBlock(world, iblockstate, 1, 1, 0, box);
            this.placeBlock(world, iblockstate, 1, 2, 0, box);
            this.placeBlock(world, block("infected_dark_prismarine").defaultBlockState(), 1, 3, 0, box);
            this.placeTorch(world, Direction.EAST, 2, 3, 0, box);
            this.placeTorch(world, Direction.NORTH, 1, 3, 1, box);
            this.placeTorch(world, Direction.WEST, 0, 3, 0, box);
            this.placeTorch(world, Direction.SOUTH, 1, 3, -1, box);
            return true;
        }
    }

    public abstract static class Village extends LegacyDungeonPiece
    {

        protected void clearCurrentPositionBlocksUpwards(WorldGenLevel level,int x,int y,int z,BoundingBox bounds){BlockPos.MutableBlockPos pos=getWorldPos(x,y,z);if(bounds.isInside(pos))while(pos.getY()<level.getMaxBuildHeight()&&!level.isEmptyBlock(pos)){level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);pos.move(Direction.UP);}}
        protected void generateDoor(WorldGenLevel level,BoundingBox bounds,RandomSource random,int x,int y,int z,Direction facing,DoorBlock door){placeBlock(level,door.defaultBlockState().setValue(DoorBlock.FACING,facing).setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER),x,y,z,bounds);placeBlock(level,door.defaultBlockState().setValue(DoorBlock.FACING,facing).setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),x,y+1,z,bounds);}
        protected int averageGroundLvl = -1;
        private int villagersSpawned;
        protected int structureType;
        protected VillageStart startPiece;

        public Village() {}

        protected Village(VillageStart start, int type)
        {
            super(type);

            if (start != null)
            {
                this.structureType = start.structureType;
                this.startPiece = start;
            }
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            nbt.putInt("HPos", this.averageGroundLvl);
            nbt.putInt("VCount", this.villagersSpawned);
            nbt.putByte("Type", (byte)this.structureType);
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            this.averageGroundLvl = nbt.getInt("HPos");
            this.villagersSpawned = nbt.getInt("VCount");
            this.structureType = nbt.getByte("Type");
        }

        @Override
        protected void placeBlock(WorldGenLevel world, BlockState state, int x, int y, int z, BoundingBox box)
        {
            BlockState iblockstate = this.getBiomeSpecificBlockState(state);
            super.placeBlock(world, iblockstate, x, y, z, box);
        }

        @Override
        protected void generateBox(WorldGenLevel world, BoundingBox box, int xMin, int yMin, int zMin, int xMax, int yMax, int zMax, BlockState boundaryBlockState, BlockState insideBlockState, boolean existingOnly)
        {
            BlockState iblockstate = this.getBiomeSpecificBlockState(boundaryBlockState);
            BlockState iblockstate1 = this.getBiomeSpecificBlockState(insideBlockState);
            super.generateBox(world, box, xMin, yMin, zMin, xMax, yMax, zMax, iblockstate, iblockstate1, existingOnly);
        }

        @Override
        protected void fillColumnDown(WorldGenLevel world, BlockState state, int x, int y, int z, BoundingBox box)
        {
            state=this.getBiomeSpecificBlockState(state);BlockPos.MutableBlockPos pos=this.getWorldPos(x,y,z);
            if(box.isInside(pos))while((world.isEmptyBlock(pos)||world.getBlockState(pos).is(block("infected_water_fluid_mp"))||world.getBlockState(pos).is(block("purified_water_fluid")))&&pos.getY()>world.getMinBuildHeight()+1){world.setBlock(pos,state,2);pos.move(Direction.DOWN);}
        }

        protected boolean generateChest(WorldGenLevel world, BoundingBox box, RandomSource rand, int x, int y, int z, ResourceLocation loot)
        {
            BlockPos pos=getWorldPos(x,y,z);Block chest=block(structureType==2?"alien_berry_chest":"infected_chest");if(!box.isInside(pos)||world.getBlockState(pos).is(chest))return false;
            world.setBlock(pos,StructurePiece.reorient(world,pos,chest.defaultBlockState()),2);if(world.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity be)be.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,loot),rand.nextLong());return true;
        }

        protected LegacyDungeonPiece getNextComponentNN(VillageStart start, List<LegacyDungeonPiece> component, RandomSource rand, int x, int z)
        {
            Direction facing = this.getOrientation();

            if (facing != null)
            {
                switch (facing)
                {
                    case WEST:
                    case EAST:
                        return this.generateAndAddComponent(start, component, rand, this.boundingBox.minX() + z, this.boundingBox.minY() + x, this.boundingBox.minZ() - 1, Direction.NORTH, this.getGenDepth());
                    default:
                        return this.generateAndAddComponent(start, component, rand, this.boundingBox.minX() - 1, this.boundingBox.minY() + x, this.boundingBox.minZ() + z, Direction.WEST, this.getGenDepth());
                }
            }
            else
            {
                return null;
            }
        }

        protected LegacyDungeonPiece getNextComponentPP(VillageStart start, List<LegacyDungeonPiece> component, RandomSource rand, int x, int z)
        {
            Direction facing = this.getOrientation();

            if (facing != null)
            {
                switch (facing)
                {
                    case WEST:
                    case EAST:
                        return this.generateAndAddComponent(start, component, rand, this.boundingBox.minX() + z, this.boundingBox.minY() + x, this.boundingBox.maxZ() + 1, Direction.SOUTH, this.getGenDepth());
                    default:
                        return this.generateAndAddComponent(start, component, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY() + x, this.boundingBox.minZ() + z, Direction.EAST, this.getGenDepth());
                }
            }
            else
            {
                return null;
            }
        }

        protected int getAverageGroundLevel(WorldGenLevel world, BoundingBox box)
        {
            int i = 0;
            int j = 0;
            BlockPos.MutableBlockPos mutableblockpos = new BlockPos.MutableBlockPos();

            for (int k = this.boundingBox.minZ(); k <= this.boundingBox.maxZ(); ++k)
            {
                for (int l = this.boundingBox.minX(); l <= this.boundingBox.maxX(); ++l)
                {
                    mutableblockpos.set(l, 64, k);

                    if (box.isInside(mutableblockpos))
                    {
                        i += Math.max(world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,mutableblockpos.getX(),mutableblockpos.getZ()), world.getSeaLevel()-1);
                        ++j;
                    }
                }
            }
            if (j == 0)
            {
                return -1;
            }
            else
            {
                return i / j;
            }
        }

        protected boolean canVillageGoDeeper(BoundingBox box)
        {
            return box != null && box.minY() > 10;
        }

        protected void spawnVillagers(WorldGenLevel world, BoundingBox box, int x, int y, int z, int count)
        {
            for(int i=villagersSpawned;i<count;i++){BlockPos pos=getWorldPos(x+i,y,z);if(!box.isInside(pos))break;
                var villager=dev.eotp.moreplanets.NibiruVillager.TYPE.get().create(world.getLevel());if(villager==null)break;villager.moveTo(pos.getX()+.5,pos.getY(),pos.getZ()+.5,0,0);villager.finalizeSpawn(world,world.getCurrentDifficultyAt(pos),net.minecraft.world.entity.MobSpawnType.STRUCTURE,null);villager.setLegacyProfession(chooseProfession(i,villager.getLegacyProfession()));world.addFreshEntity(villager);villagersSpawned++;
            }
        }

        protected int chooseProfession(int villagersSpawned, int currentVillagerProfession)
        {
            return currentVillagerProfession;
        }

        protected BlockState getBiomeSpecificBlockState(BlockState state)
        {
            Block block = state.getBlock();

            if (this.structureType == 1)
            {
                if (block == block("nibiru_cobblestone") || block == block("infected_oak_log") || block == block("infected_gravel"))
                {
                    return block("infected_sandstone").defaultBlockState();
                }
                else if (block == block("nibiru_vein_cobblestone"))
                {
                    return block("infected_chiseled_sandstone").defaultBlockState();
                }
                else if (block == block("infected_oak_planks"))
                {
                    return block("infected_cut_sandstone").defaultBlockState();
                }
                else if (block == block("infected_oak_stairs") || block == block("nibiru_cobblestone_stairs"))
                {
                    return block("infected_sandstone_stairs").defaultBlockState().setValue(StairBlock.FACING, state.getValue(StairBlock.FACING));
                }
            }
            else if (this.structureType == 2)
            {
                if (block == block("nibiru_cobblestone") || block == block("nibiru_vein_cobblestone") || block == block("infected_prismarine") || block == block("infected_vines_dirt") || block == block("infected_dark_prismarine"))
                {
                    return block("terrastone").defaultBlockState();
                }
                else if (block == block("infected_oak_pressure_plate"))
                {
                    return block("alien_berry_oak_pressure_plate").defaultBlockState();
                }
                else if (block == block("infected_grass_path"))
                {
                    return block("green_vein_grass_path").defaultBlockState();
                }
                else if (block == block("infected_vines"))
                {
                    return Blocks.AIR.defaultBlockState();
                }
                else if (block == block("infected_oak_log"))
                {
                    return block("alien_berry_oak_log").defaultBlockState();
                }
                else if (block == block("infected_oak_fence"))
                {
                    return block("alien_berry_oak_fence").defaultBlockState();
                }
                else if (block == block("infected_oak_planks"))
                {
                    return block("alien_berry_oak_planks").defaultBlockState();
                }
                else if (block == block("infected_oak_bookshelf"))
                {
                    return block("alien_berry_oak_bookshelf").defaultBlockState();
                }
                else if (block == block("infected_crafting_table"))
                {
                    return block("alien_berry_crafting_table").defaultBlockState();
                }
                else if (block == block("infected_oak_stairs"))
                {
                    return block("alien_berry_oak_stairs").defaultBlockState().setValue(StairBlock.FACING, state.getValue(StairBlock.FACING));
                }
                else if (block == block("nibiru_cobblestone_stairs"))
                {
                    return block("terrastone_stairs").defaultBlockState().setValue(StairBlock.FACING, state.getValue(StairBlock.FACING));
                }
                else if (block == block("infected_water_fluid_mp"))
                {
                    return block("purified_water_fluid").defaultBlockState();
                }
                else if (block == block("infected_gravel"))
                {
                    return block("purified_gravel").defaultBlockState();
                }
                else if (block == block("infected_stone_bricks_slab"))
                {
                    return block("terrastone_slab").defaultBlockState().setValue(SlabBlock.TYPE,state.getValue(SlabBlock.TYPE));
                }
                else if (block == block("infected_stone_bricks_slab") && state.getValue(SlabBlock.TYPE)==SlabType.DOUBLE)
                {
                    return block("terrastone_slab").defaultBlockState().setValue(SlabBlock.TYPE,SlabType.DOUBLE);
                }
                else if (block == block("infected_furnace"))
                {
                    return block("terrastone_furnace").defaultBlockState();
                }
            }
            return state;
        }

        protected DoorBlock getDoor()
        {
            if (this.structureType == 2)
            {
                return (DoorBlock)block("alien_berry_oak_door");
            }
            return (DoorBlock)block("infected_oak_door");
        }

        protected void createVillageDoor(WorldGenLevel world, BoundingBox box, RandomSource rand, int x, int y, int z)
        {
            this.generateDoor(world, box, rand, x, y, z, Direction.NORTH, this.getDoor());
        }

        protected void placeTorch(WorldGenLevel world, Direction facing, int x, int y, int z, BoundingBox box)
        {
            Block torch=structureType==2?Blocks.WALL_TORCH:block("infected_wall_torch");placeBlock(world,torch.defaultBlockState().setValue(WallTorchBlock.FACING,facing),x,y,z,box);
        }

        protected void setVillageType(int type)
        {
            this.structureType = type;
        }

        private int updatePieceWeight(List<PieceWeight> list)
        {
            boolean flag = false;
            int i = 0;

            for (PieceWeight piece : list)
            {
                if (piece.villagePiecesLimit > 0 && piece.villagePiecesSpawned < piece.villagePiecesLimit)
                {
                    flag = true;
                }
                i += piece.villagePieceWeight;
            }
            return flag ? i : -1;
        }

        private Village findAndCreateComponentFactory(VillageStart start, PieceWeight weight, List<LegacyDungeonPiece> component, RandomSource rand, int x, int y, int z, Direction facing, int type)
        {
            Class<? extends Village> oclass = weight.villagePieceClass;
            Village village = null;

            if (oclass == VillageHouse4Garden.class)
            {
                village = this.createHouse4GardenPiece(start, component, rand, x, y, z, facing, type);
            }
            else if (oclass == VillageChurch.class)
            {
                village = this.createChurchPiece(start, component, x, y, z, facing, type);
            }
            else if (oclass == VillageHouse1.class)
            {
                village = this.createHouse1Piece(start, component, x, y, z, facing, type);
            }
            else if (oclass == VillageWoodHut.class)
            {
                village = this.createWoodHutPiece(start, component, rand, x, y, z, facing, type);
            }
            else if (oclass == VillageHall.class)
            {
                village = this.createHallPiece(start, component, x, y, z, facing, type);
            }
            else if (oclass == VillageField1.class)
            {
                village = this.createField1Piece(start, component, rand, x, y, z, facing, type);
            }
            else if (oclass == VillageField2.class)
            {
                village = this.createField2Piece(start, component, rand, x, y, z, facing, type);
            }
            else if (oclass == VillageHouse2.class)
            {
                village = this.createHouse2Piece(start, component, x, y, z, facing, type);
            }
            else if (oclass == VillageHouse3.class)
            {
                village = this.createHouse3Piece(start, component, x, y, z, facing, type);
            }
            return village;
        }

        private Village generateComponent(VillageStart start, List<LegacyDungeonPiece> component, RandomSource rand, int x, int y, int z, Direction facing, int type)
        {
            int i = this.updatePieceWeight(start.structureVillageWeightedPieceList);

            if (i <= 0)
            {
                return null;
            }
            else
            {
                int j = 0;

                while (j < 5)
                {
                    ++j;
                    int k = rand.nextInt(i);

                    for (PieceWeight piece : start.structureVillageWeightedPieceList)
                    {
                        k -= piece.villagePieceWeight;

                        if (k < 0)
                        {
                            if (!piece.canSpawnMoreVillagePiecesOfType(type) || piece == start.structVillagePieceWeight && start.structureVillageWeightedPieceList.size() > 1)
                            {
                                break;
                            }

                            Village village = this.findAndCreateComponentFactory(start, piece, component, rand, x, y, z, facing, type);

                            if (village != null)
                            {
                                ++piece.villagePiecesSpawned;
                                start.structVillagePieceWeight = piece;

                                if (!piece.canSpawnMoreVillagePieces())
                                {
                                    start.structureVillageWeightedPieceList.remove(piece);
                                }
                                return village;
                            }
                        }
                    }
                }

                BoundingBox box = VillageTorch.findPieceBox(start, component, x, y, z, facing);

                if (box != null)
                {
                    return new VillageTorch(start, type, box, facing);
                }
                else
                {
                    return null;
                }
            }
        }

        private LegacyDungeonPiece generateAndAddComponent(VillageStart start, List<LegacyDungeonPiece> component, RandomSource rand, int x, int y, int z, Direction facing, int type)
        {
            if (type > 50)
            {
                return null;
            }
            else if (Math.abs(x - start.getBoundingBox().minX()) <= 112 && Math.abs(z - start.getBoundingBox().minZ()) <= 112)
            {
                LegacyDungeonPiece structurecomponent = this.generateComponent(start, component, rand, x, y, z, facing, type + 1);

                if (structurecomponent != null)
                {
                    component.add(structurecomponent);
                    start.pendingHouses.add(structurecomponent);
                    return structurecomponent;
                }
                else
                {
                    return null;
                }
            }
            else
            {
                return null;
            }
        }

        protected LegacyDungeonPiece generateAndAddRoadPiece(VillageStart start, List<LegacyDungeonPiece> list, RandomSource rand, int x, int y, int z, Direction facing, int type)
        {
            if (type > 3 + start.terrainType)
            {
                return null;
            }
            else if (Math.abs(x - start.getBoundingBox().minX()) <= 112 && Math.abs(z - start.getBoundingBox().minZ()) <= 112)
            {
                BoundingBox box = VillagePath.findPieceBox(start, list, rand, x, y, z, facing);

                if (box != null && box.minY() > 10)
                {
                    LegacyDungeonPiece component = new VillagePath(start, type, box, facing);
                    list.add(component);
                    start.pendingRoads.add(component);
                    return component;
                }
                else
                {
                    return null;
                }
            }
            else
            {
                return null;
            }
        }

        private VillageHouse4Garden createHouse4GardenPiece(VillageStart start, List<LegacyDungeonPiece> list, RandomSource rand, int x, int y, int z, Direction facing, int type)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 5, 6, 5, facing);
            return findIntersecting(list, box) != null ? null : new VillageHouse4Garden(start, type, rand, box, facing);
        }

        private VillageChurch createChurchPiece(VillageStart start, List<LegacyDungeonPiece> list, int x, int y, int z, Direction facing, int type)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 5, 12, 9, facing);
            return this.canVillageGoDeeper(box) && findIntersecting(list, box) == null ? new VillageChurch(start, type, box, facing) : null;
        }

        private VillageHouse1 createHouse1Piece(VillageStart start, List<LegacyDungeonPiece> list, int x, int y, int z, Direction facing, int type)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 9, 9, 6, facing);
            return this.canVillageGoDeeper(box) && findIntersecting(list, box) == null ? new VillageHouse1(start, type, box, facing) : null;
        }

        private VillageWoodHut createWoodHutPiece(VillageStart start, List<LegacyDungeonPiece> list, RandomSource rand, int x, int y, int z, Direction facing, int type)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 4, 6, 5, facing);
            return this.canVillageGoDeeper(box) && findIntersecting(list, box) == null ? new VillageWoodHut(start, type, rand, box, facing) : null;
        }

        private VillageHall createHallPiece(VillageStart start, List<LegacyDungeonPiece> list, int x, int y, int z, Direction facing, int type)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 9, 7, 11, facing);
            return this.canVillageGoDeeper(box) && findIntersecting(list, box) == null ? new VillageHall(start, type, box, facing) : null;
        }

        private VillageField1 createField1Piece(VillageStart start, List<LegacyDungeonPiece> list, RandomSource rand, int x, int y, int z, Direction facing, int type)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 13, 4, 9, facing);
            return this.canVillageGoDeeper(box) && findIntersecting(list, box) == null ? new VillageField1(start, type, rand, box, facing) : null;
        }

        private VillageField2 createField2Piece(VillageStart start, List<LegacyDungeonPiece> list, RandomSource rand, int x, int y, int z, Direction facing, int type)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 7, 4, 9, facing);
            return this.canVillageGoDeeper(box) && findIntersecting(list, box) == null ? new VillageField2(start, type, rand, box, facing) : null;
        }

        private VillageHouse2 createHouse2Piece(VillageStart start, List<LegacyDungeonPiece> list, int x, int y, int z, Direction facing, int type)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 10, 6, 7, facing);
            return this.canVillageGoDeeper(box) && findIntersecting(list, box) == null ? new VillageHouse2(start, type, box, facing) : null;
        }

        private VillageHouse3 createHouse3Piece(VillageStart start, List<LegacyDungeonPiece> list, int x, int y, int z, Direction facing, int type)
        {
            BoundingBox box = BoundingBox.orientBox(x, y, z, 0, 0, 0, 9, 7, 12, facing);
            return this.canVillageGoDeeper(box) && findIntersecting(list, box) == null ? new VillageHouse3(start, type, box, facing) : null;
        }
    }

    public static class VillageWell extends Village
    {
        public VillageWell() {}

        public VillageWell(VillageStart start, int type, RandomSource rand, int x, int z)
        {
            super(start, type);
            this.setOrientation(Direction.Plane.HORIZONTAL.getRandomDirection(rand));
            this.boundingBox = new BoundingBox(x, 64, z, x + 6 - 1, 78, z + 6 - 1);
        }

        @Override
        public void buildComponent(LegacyDungeonPiece component, List<LegacyDungeonPiece> list, RandomSource rand)
        {
            this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.maxY() - 4, this.boundingBox.minZ() + 1, Direction.WEST, this.getGenDepth());
            this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.maxY() - 4, this.boundingBox.minZ() + 1, Direction.EAST, this.getGenDepth());
            this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.maxY() - 4, this.boundingBox.minZ() - 1, Direction.NORTH, this.getGenDepth());
            this.generateAndAddRoadPiece((VillageStart)component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.maxY() - 4, this.boundingBox.maxZ() + 1, Direction.SOUTH, this.getGenDepth());
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 3, 0);
            }

            BlockState iblockstate = this.getBiomeSpecificBlockState(block("nibiru_cobblestone").defaultBlockState());
            BlockState iblockstate1 = this.getBiomeSpecificBlockState(block("infected_oak_fence").defaultBlockState());
            this.generateBox(world, box, 1, 0, 1, 4, 12, 4, iblockstate, block("infected_water_fluid_mp").defaultBlockState(), false);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 2, 12, 2, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 3, 12, 2, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 2, 12, 3, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 3, 12, 3, box);
            this.placeBlock(world, iblockstate1, 1, 13, 1, box);
            this.placeBlock(world, iblockstate1, 1, 14, 1, box);
            this.placeBlock(world, iblockstate1, 4, 13, 1, box);
            this.placeBlock(world, iblockstate1, 4, 14, 1, box);
            this.placeBlock(world, iblockstate1, 1, 13, 4, box);
            this.placeBlock(world, iblockstate1, 1, 14, 4, box);
            this.placeBlock(world, iblockstate1, 4, 13, 4, box);
            this.placeBlock(world, iblockstate1, 4, 14, 4, box);
            this.generateBox(world, box, 1, 15, 1, 4, 15, 4, false, rand, villageStones);

            for (int i = 0; i <= 5; ++i)
            {
                for (int j = 0; j <= 5; ++j)
                {
                    if (j == 0 || j == 5 || i == 0 || i == 5)
                    {
                        this.placeBlock(world, block("nibiru_cobblestone").defaultBlockState(), j, 11, i, box);
                        this.clearCurrentPositionBlocksUpwards(world, j, 12, i, box);
                    }
                }
            }
            return true;
        }
    }

    public static class VillageWoodHut extends Village
    {
        private boolean isTallHouse;
        private int tablePosition;

        public VillageWoodHut() {}

        public VillageWoodHut(VillageStart start, int type, RandomSource rand, BoundingBox box, Direction facing)
        {
            super(start, type);
            this.setOrientation(facing);
            this.boundingBox = box;
            this.isTallHouse = rand.nextBoolean();
            this.tablePosition = rand.nextInt(3);
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            super.writeStructureToNBT(nbt);
            nbt.putInt("T", this.tablePosition);
            nbt.putBoolean("C", this.isTallHouse);
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            super.readStructureFromNBT(nbt, manager);
            this.tablePosition = nbt.getInt("T");
            this.isTallHouse = nbt.getBoolean("C");
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.averageGroundLvl < 0)
            {
                this.averageGroundLvl = this.getAverageGroundLevel(world, box);

                if (this.averageGroundLvl < 0)
                {
                    return true;
                }
                this.boundingBox.move(0, this.averageGroundLvl - this.boundingBox.maxY() + 6 - 1, 0);
            }

            BlockState iblockstate = this.getBiomeSpecificBlockState(block("nibiru_cobblestone").defaultBlockState());
            BlockState iblockstate2 = this.getBiomeSpecificBlockState(block("nibiru_cobblestone_stairs").defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
            BlockState iblockstate3 = this.getBiomeSpecificBlockState(block("infected_oak_log").defaultBlockState());
            BlockState iblockstate4 = this.getBiomeSpecificBlockState(block("infected_oak_fence").defaultBlockState());
            this.generateBox(world, box, 1, 1, 1, 3, 5, 4, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
            this.generateBox(world, box, 0, 0, 0, 3, 0, 4, false, rand, villageStones);
            this.generateBox(world, box, 1, 0, 1, 2, 0, 3, false, rand, villageDirts);

            if (this.isTallHouse)
            {
                this.generateBox(world, box, 1, 4, 1, 2, 4, 3, false, rand, villageLogs);
            }
            else
            {
                this.generateBox(world, box, 1, 5, 1, 2, 5, 3, false, rand, villageLogs);
            }

            this.placeBlock(world, iblockstate3, 1, 4, 0, box);
            this.placeBlock(world, iblockstate3, 2, 4, 0, box);
            this.placeBlock(world, iblockstate3, 1, 4, 4, box);
            this.placeBlock(world, iblockstate3, 2, 4, 4, box);
            this.placeBlock(world, iblockstate3, 0, 4, 1, box);
            this.placeBlock(world, iblockstate3, 0, 4, 2, box);
            this.placeBlock(world, iblockstate3, 0, 4, 3, box);
            this.placeBlock(world, iblockstate3, 3, 4, 1, box);
            this.placeBlock(world, iblockstate3, 3, 4, 2, box);
            this.placeBlock(world, iblockstate3, 3, 4, 3, box);
            this.generateBox(world, box, 0, 1, 0, 0, 3, 0, false, rand, villageLogs);
            this.generateBox(world, box, 3, 1, 0, 3, 3, 0, false, rand, villageLogs);
            this.generateBox(world, box, 0, 1, 4, 0, 3, 4, false, rand, villageLogs);
            this.generateBox(world, box, 3, 1, 4, 3, 3, 4, false, rand, villageLogs);
            this.generateBox(world, box, 0, 1, 1, 0, 3, 3, false, rand, villagePlanks);
            this.generateBox(world, box, 3, 1, 1, 3, 3, 3, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 1, 0, 2, 3, 0, false, rand, villagePlanks);
            this.generateBox(world, box, 1, 1, 4, 2, 3, 4, false, rand, villagePlanks);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 0, 2, 2, box);
            this.placeBlock(world, rand.nextInt(5) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState(), 3, 2, 2, box);

            if (this.tablePosition > 0)
            {
                this.placeBlock(world, iblockstate4, this.tablePosition, 1, 3, box);
                this.placeBlock(world, block("infected_oak_pressure_plate").defaultBlockState(), this.tablePosition, 2, 3, box);
            }

            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 1, 1, 0, box);
            this.placeBlock(world, Blocks.AIR.defaultBlockState(), 1, 2, 0, box);
            this.createVillageDoor(world, box, rand, 1, 1, 0);

            if (!this.getBlock(world, 1, 0, -1, box).isAir() && this.getBlock(world, 1, -1, -1, box).isAir())
            {
                this.placeBlock(world, iblockstate2, 1, 0, -1, box);

                if (this.getBlock(world, 1, -1, -1, box).getBlock() == block("infected_grass_path"))
                {
                    this.placeBlock(world, block("infected_grass_block").defaultBlockState(), 1, -1, -1, box);
                }
            }

            for (int i = 0; i < 5; ++i)
            {
                for (int j = 0; j < 4; ++j)
                {
                    this.clearCurrentPositionBlocksUpwards(world, j, 6, i, box);
                    this.fillColumnDown(world, iblockstate, j, -1, i, box);
                }
            }
            this.spawnVillagers(world, box, 1, 1, 2, 1);
            return true;
        }
    }

    static class Stones extends StructurePiece.BlockSelector
    {
        private Stones() {}

        @SuppressWarnings("deprecation")
        @Override
        public void next(RandomSource rand, int x, int y, int z, boolean wall)
        {
            if (wall)
            {
                float f = rand.nextFloat();

                if (f < 0.05F)
                {
                    this.next = Blocks.COBWEB.defaultBlockState();
                }
                else if (f < 0.1F)
                {
                    this.next = block("infected_vines").defaultBlockState().setValue(VineBlock.NORTH,true).setValue(VineBlock.SOUTH,true).setValue(VineBlock.EAST,true).setValue(VineBlock.WEST,true);
                }
                else if (f < 0.125F)
                {
                    this.next = Blocks.AIR.defaultBlockState();
                }
                else if (f < 0.5F)
                {
                    this.next = block("nibiru_vein_cobblestone").defaultBlockState();
                }
                else
                {
                    this.next = block("nibiru_cobblestone").defaultBlockState();
                }
            }
            else
            {
                this.next = Blocks.AIR.defaultBlockState();
            }
        }
    }

    static class Planks extends StructurePiece.BlockSelector
    {
        private Planks() {}

        @SuppressWarnings("deprecation")
        @Override
        public void next(RandomSource rand, int x, int y, int z, boolean wall)
        {
            if (wall)
            {
                float f = rand.nextFloat();

                if (f < 0.05F)
                {
                    this.next = Blocks.COBWEB.defaultBlockState();
                }
                else if (f < 0.1F)
                {
                    this.next = block("infected_vines").defaultBlockState().setValue(VineBlock.NORTH,true).setValue(VineBlock.SOUTH,true).setValue(VineBlock.EAST,true).setValue(VineBlock.WEST,true);
                }
                else if (f < 0.125F)
                {
                    this.next = Blocks.AIR.defaultBlockState();
                }
                else if (f < 0.5F)
                {
                    this.next = block("infected_oak_planks").defaultBlockState();
                }
                else
                {
                    this.next = block("infected_oak_planks").defaultBlockState();
                }
            }
            else
            {
                this.next = Blocks.AIR.defaultBlockState();
            }
        }
    }

    static class Logs extends StructurePiece.BlockSelector
    {
        private Logs() {}

        @SuppressWarnings("deprecation")
        @Override
        public void next(RandomSource rand, int x, int y, int z, boolean wall)
        {
            if (wall)
            {
                float f = rand.nextFloat();

                if (f < 0.05F)
                {
                    this.next = Blocks.COBWEB.defaultBlockState();
                }
                else if (f < 0.1F)
                {
                    this.next = block("infected_vines").defaultBlockState().setValue(VineBlock.NORTH,true).setValue(VineBlock.SOUTH,true).setValue(VineBlock.EAST,true).setValue(VineBlock.WEST,true);
                }
                else if (f < 0.125F)
                {
                    this.next = Blocks.AIR.defaultBlockState();
                }
                else if (f < 0.5F)
                {
                    this.next = block("infected_oak_log").defaultBlockState();
                }
                else
                {
                    this.next = block("infected_oak_log").defaultBlockState();
                }
            }
            else
            {
                this.next = Blocks.AIR.defaultBlockState();
            }
        }
    }

    static class Dirts extends StructurePiece.BlockSelector
    {
        private Dirts() {}

        @Override
        public void next(RandomSource rand, int x, int y, int z, boolean wall)
        {
            if (wall)
            {
                float f = rand.nextFloat();

                if (f < 0.2F)
                {
                    this.next = block("infected_coarse_dirt").defaultBlockState();
                }
                else if (f < 0.4F)
                {
                    this.next = block("infected_vines_dirt").defaultBlockState();
                }
                else
                {
                    this.next = block("infected_dirt").defaultBlockState();
                }
            }
            else
            {
                this.next = Blocks.AIR.defaultBlockState();
            }
        }
    }
}