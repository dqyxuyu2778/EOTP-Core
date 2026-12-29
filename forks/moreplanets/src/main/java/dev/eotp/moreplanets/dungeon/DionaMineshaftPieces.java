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
import java.util.*;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.level.block.state.properties.RailShape;
import javax.annotation.Nullable;
/** Original Diona mineshaft corridors, junctions, stairs and loot carts. */
public class DionaMineshaftPieces
{
    public static class DionaCorridor extends Piece
    {
        private boolean hasRails;
        private boolean hasSpiders;
        private boolean spawnerPlaced;
        private int sectionCount;

        public DionaCorridor() {}

        public DionaCorridor(int type, RandomSource rand, BoundingBox box, Direction facing)
        {
            super(type);
            this.setOrientation(facing);
            this.boundingBox = box;
            this.hasRails = rand.nextInt(3) == 0;
            this.hasSpiders = !this.hasRails && rand.nextInt(23) == 0;

            if (this.getOrientation().getAxis() == Direction.Axis.Z)
            {
                this.sectionCount = box.getZSpan() / 5;
            }
            else
            {
                this.sectionCount = box.getXSpan() / 5;
            }
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            nbt.putBoolean("hr", this.hasRails);
            nbt.putBoolean("sc", this.hasSpiders);
            nbt.putBoolean("hps", this.spawnerPlaced);
            nbt.putInt("Num", this.sectionCount);
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            this.hasRails = nbt.getBoolean("hr");
            this.hasSpiders = nbt.getBoolean("sc");
            this.spawnerPlaced = nbt.getBoolean("hps");
            this.sectionCount = nbt.getInt("Num");
        }

        @Override
        public void buildComponent(LegacyDungeonPiece component, List<LegacyDungeonPiece> list, RandomSource rand)
        {
            int i = this.getGenDepth();
            int j = rand.nextInt(4);
            Direction enumfacing = this.getOrientation();

            if (enumfacing != null)
            {
                switch (enumfacing)
                {
                    case SOUTH:
                        if (j <= 1)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.minX(), this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.maxZ() + 1, enumfacing, i);
                        }
                        else if (j == 2)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.maxZ() - 3, Direction.WEST, i);
                        }
                        else
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.maxZ() - 3, Direction.EAST, i);
                        }
                        break;
                    case WEST:
                        if (j <= 1)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.minZ(), enumfacing, i);
                        }
                        else if (j == 2)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.minX(), this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.minZ() - 1, Direction.NORTH, i);
                        }
                        else
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.minX(), this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.maxZ() + 1, Direction.SOUTH, i);
                        }
                        break;
                    case EAST:
                        if (j <= 1)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.minZ(), enumfacing, i);
                        }
                        else if (j == 2)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() - 3, this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.minZ() - 1, Direction.NORTH, i);
                        }
                        else
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() - 3, this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.maxZ() + 1, Direction.SOUTH, i);
                        }
                    case NORTH:
                    default:
                        if (j <= 1)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.minX(), this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.minZ() - 1, enumfacing, i);
                        }
                        else if (j == 2)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.minZ(), Direction.WEST, i);
                        }
                        else
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY() - 1 + rand.nextInt(3), this.boundingBox.minZ(), Direction.EAST, i);
                        }
                        break;
                }
            }

            if (i < 8)
            {
                if (enumfacing != Direction.NORTH && enumfacing != Direction.SOUTH)
                {
                    for (int i1 = this.boundingBox.minX() + 3; i1 + 3 <= this.boundingBox.maxX(); i1 += 5)
                    {
                        int j1 = rand.nextInt(5);

                        if (j1 == 0)
                        {
                            this.generateAndAddPiece(component, list, rand, i1, this.boundingBox.minY(), this.boundingBox.minZ() - 1, Direction.NORTH, i + 1);
                        }
                        else if (j1 == 1)
                        {
                            this.generateAndAddPiece(component, list, rand, i1, this.boundingBox.minY(), this.boundingBox.maxZ() + 1, Direction.SOUTH, i + 1);
                        }
                    }
                }
                else
                {
                    for (int k = this.boundingBox.minZ() + 3; k + 3 <= this.boundingBox.maxZ(); k += 5)
                    {
                        int l = rand.nextInt(5);

                        if (l == 0)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY(), k, Direction.WEST, i + 1);
                        }
                        else if (l == 1)
                        {
                            this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY(), k, Direction.EAST, i + 1);
                        }
                    }
                }
            }
        }

        @Override
        protected boolean createChest(WorldGenLevel world, BoundingBox structurebb, RandomSource rand, int x, int y, int z, ResourceKey<LootTable> loot)
        {
            BlockPos blockpos = new BlockPos(this.getWorldX(x, z), this.getWorldY(y), this.getWorldZ(x, z));

            if (structurebb.isInside(blockpos) && world.getBlockState(blockpos).isAir() && !world.getBlockState(blockpos.below()).isAir())
            {
                BlockState iblockstate = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, rand.nextBoolean() ? RailShape.NORTH_SOUTH : RailShape.EAST_WEST);
                this.setBlockState(world, iblockstate, x, y, z, structurebb);
                dev.eotp.moreplanets.SpaceChestMinecart entityminecartchest = new dev.eotp.moreplanets.SpaceChestMinecart(world.getLevel(), blockpos.getX() + 0.5F, blockpos.getY() + 0.5F, blockpos.getZ() + 0.5F);
                entityminecartchest.setLootTable(loot, rand.nextLong());
                entityminecartchest.setDisplayBlockState(DungeonContent.block("diona_ancient_chest").defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
                entityminecartchest.setDisplayOffset(8);
                world.addFreshEntity(entityminecartchest);
                return true;
            }
            else
            {
                return false;
            }
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.isLiquidInBoundingBox(world, box))
            {
                return false;
            }
            else
            {
                int i1 = this.sectionCount * 5 - 1;
                BlockState iblockstate = this.getPlanks();
                this.generateBox(world, box, 0, 0, 0, 2, 1, i1, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                this.generateMaybeBox(world, box, rand, 0.8F, 0, 2, 0, 2, 2, i1, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false, 0);

                if (this.hasSpiders)
                {
                    this.generateMaybeBox(world, box, rand, 0.6F, 0, 0, 0, 2, 1, i1, DungeonContent.block("infected_purlonite_cobweb").defaultBlockState(), Blocks.AIR.defaultBlockState(), false, 8);
                }

                for (int j1 = 0; j1 < this.sectionCount; ++j1)
                {
                    int k1 = 2 + j1 * 5;
                    this.placeSupport(world, box, 0, 0, k1, 2, 2, rand);
                    this.placeCobWeb(world, box, rand, 0.1F, 0, 2, k1 - 1);
                    this.placeCobWeb(world, box, rand, 0.1F, 2, 2, k1 - 1);
                    this.placeCobWeb(world, box, rand, 0.1F, 0, 2, k1 + 1);
                    this.placeCobWeb(world, box, rand, 0.1F, 2, 2, k1 + 1);
                    this.placeCobWeb(world, box, rand, 0.05F, 0, 2, k1 - 2);
                    this.placeCobWeb(world, box, rand, 0.05F, 2, 2, k1 - 2);
                    this.placeCobWeb(world, box, rand, 0.05F, 0, 2, k1 + 2);
                    this.placeCobWeb(world, box, rand, 0.05F, 2, 2, k1 + 2);

                    if (rand.nextInt(100) == 0)
                    {
                        this.createChest(world, box, rand, 2, 0, k1 - 1, ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","chests/common_space_mineshaft")));
                    }
                    if (this.hasSpiders && !this.spawnerPlaced)
                    {
                        int l1 = this.getWorldY(0);
                        int i2 = k1 - 1 + rand.nextInt(3);
                        int j2 = this.getWorldX(1, i2);
                        int k2 = this.getWorldZ(1, i2);
                        BlockPos blockpos = new BlockPos(j2, l1, k2);

                        if (box.isInside(blockpos) && this.getSkyBrightness(world, 1, 0, i2, box) < 8)
                        {
                            this.spawnerPlaced = true;
                            world.setBlock(blockpos, Blocks.SPAWNER.defaultBlockState(), 2);
                            BlockEntity tileentity = world.getBlockEntity(blockpos);

                            if (tileentity instanceof SpawnerBlockEntity)
                            {
                                ((SpawnerBlockEntity)tileentity).setEntityId(BossContent.PURLONITE_SPIDER.get(),rand);
                            }
                        }
                    }
                }

                for (int l2 = 0; l2 <= 2; ++l2)
                {
                    for (int i3 = 0; i3 <= i1; ++i3)
                    {
                        BlockState iblockstate3 = this.getBlock(world, l2, -1, i3, box);

                        if (iblockstate3.isAir() && this.getSkyBrightness(world, l2, -1, i3, box) < 8)
                        {
                            this.setBlockState(world, iblockstate, l2, -1, i3, box);
                        }
                    }
                }

                if (this.hasRails)
                {
                    BlockState iblockstate1 = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.NORTH_SOUTH);

                    for (int j3 = 0; j3 <= i1; ++j3)
                    {
                        BlockState iblockstate2 = this.getBlock(world, 1, -1, j3, box);

                        if (!iblockstate2.isAir() && iblockstate2.isSolidRender(world,new BlockPos(getWorldX(1,j3),getWorldY(-1),getWorldZ(1,j3))))
                        {
                            float f = this.getSkyBrightness(world, 1, 0, j3, box) > 8 ? 0.9F : 0.7F;
                            this.maybeGenerateBlock(world, box, rand, f, 1, 0, j3, iblockstate1);
                        }
                    }
                }
                return true;
            }
        }

        private void placeSupport(WorldGenLevel world, BoundingBox box, int par3, int par4, int par5, int par6, int par7, RandomSource rand)
        {
            if (this.isSupportingBox(world, box, par3, par7, par6, par5))
            {
                BlockState iblockstate = this.getPlanks();
                BlockState iblockstate1 = this.getFence();
                BlockState iblockstate2 = Blocks.AIR.defaultBlockState();
                this.generateBox(world, box, par3, par4, par5, par3, par6 - 1, par5, iblockstate1, iblockstate2, false);
                this.generateBox(world, box, par7, par4, par5, par7, par6 - 1, par5, iblockstate1, iblockstate2, false);

                if (rand.nextInt(4) == 0)
                {
                    this.generateBox(world, box, par3, par6, par5, par3, par6, par5, iblockstate, iblockstate2, false);
                    this.generateBox(world, box, par7, par6, par5, par7, par6, par5, iblockstate, iblockstate2, false);
                }
                else
                {
                    this.generateBox(world, box, par3, par6, par5, par7, par6, par5, iblockstate, iblockstate2, false);
                    this.maybeGenerateBlock(world, box, rand, 0.05F, par3 + 1, par6, par5 - 1, DungeonContent.block("infected_purlonite_wall_torch").defaultBlockState().setValue(WallTorchBlock.FACING, Direction.NORTH));
                    this.maybeGenerateBlock(world, box, rand, 0.05F, par3 + 1, par6, par5 + 1, DungeonContent.block("infected_purlonite_wall_torch").defaultBlockState().setValue(WallTorchBlock.FACING, Direction.SOUTH));
                }
            }
        }

        private void placeCobWeb(WorldGenLevel world, BoundingBox box, RandomSource rand, float chance, int x, int y, int z)
        {
            if (this.getSkyBrightness(world, x, y, z, box) < 8)
            {
                this.maybeGenerateBlock(world, box, rand, chance, x, y, z, DungeonContent.block("infected_purlonite_cobweb").defaultBlockState());
            }
        }
    }

    public static class DionaCross extends Piece
    {
        private Direction corridorDirection;
        private boolean isMultipleFloors;

        public DionaCross() {}

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            nbt.putBoolean("tf", this.isMultipleFloors);
            nbt.putInt("D", this.corridorDirection.get2DDataValue());
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            this.isMultipleFloors = nbt.getBoolean("tf");
            this.corridorDirection = Direction.from2DDataValue(nbt.getInt("D"));
        }

        public DionaCross(int type, BoundingBox box, @Nullable Direction facing)
        {
            super(type);
            this.corridorDirection = facing;
            this.boundingBox = box;
            this.isMultipleFloors = box.getYSpan() > 3;
        }

        @Override
        public void buildComponent(LegacyDungeonPiece component, List<LegacyDungeonPiece> list, RandomSource rand)
        {
            int i = this.getGenDepth();

            switch (this.corridorDirection)
            {
                case SOUTH:
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.maxZ() + 1, Direction.SOUTH, i);
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY(), this.boundingBox.minZ() + 1, Direction.WEST, i);
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY(), this.boundingBox.minZ() + 1, Direction.EAST, i);
                    break;
                case WEST:
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.minZ() - 1, Direction.NORTH, i);
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.maxZ() + 1, Direction.SOUTH, i);
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY(), this.boundingBox.minZ() + 1, Direction.WEST, i);
                    break;
                case EAST:
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.minZ() - 1, Direction.NORTH, i);
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.maxZ() + 1, Direction.SOUTH, i);
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY(), this.boundingBox.minZ() + 1, Direction.EAST, i);
                case NORTH:
                default:
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.minZ() - 1, Direction.NORTH, i);
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY(), this.boundingBox.minZ() + 1, Direction.WEST, i);
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY(), this.boundingBox.minZ() + 1, Direction.EAST, i);
                    break;
            }

            if (this.isMultipleFloors)
            {
                if (rand.nextBoolean())
                {
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.minY() + 3 + 1, this.boundingBox.minZ() - 1, Direction.NORTH, i);
                }
                if (rand.nextBoolean())
                {
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY() + 3 + 1, this.boundingBox.minZ() + 1, Direction.WEST, i);
                }
                if (rand.nextBoolean())
                {
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY() + 3 + 1, this.boundingBox.minZ() + 1, Direction.EAST, i);
                }
                if (rand.nextBoolean())
                {
                    this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + 1, this.boundingBox.minY() + 3 + 1, this.boundingBox.maxZ() + 1, Direction.SOUTH, i);
                }
            }
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.isLiquidInBoundingBox(world, box))
            {
                return false;
            }
            else
            {
                BlockState iblockstate = this.getPlanks();

                if (this.isMultipleFloors)
                {
                    this.generateBox(world, box, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.minZ(), this.boundingBox.maxX() - 1, this.boundingBox.minY() + 3 - 1, this.boundingBox.maxZ(), Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                    this.generateBox(world, box, this.boundingBox.minX(), this.boundingBox.minY(), this.boundingBox.minZ() + 1, this.boundingBox.maxX(), this.boundingBox.minY() + 3 - 1, this.boundingBox.maxZ() - 1, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                    this.generateBox(world, box, this.boundingBox.minX() + 1, this.boundingBox.maxY() - 2, this.boundingBox.minZ(), this.boundingBox.maxX() - 1, this.boundingBox.maxY(), this.boundingBox.maxZ(), Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                    this.generateBox(world, box, this.boundingBox.minX(), this.boundingBox.maxY() - 2, this.boundingBox.minZ() + 1, this.boundingBox.maxX(), this.boundingBox.maxY(), this.boundingBox.maxZ() - 1, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                    this.generateBox(world, box, this.boundingBox.minX() + 1, this.boundingBox.minY() + 3, this.boundingBox.minZ() + 1, this.boundingBox.maxX() - 1, this.boundingBox.minY() + 3, this.boundingBox.maxZ() - 1, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                }
                else
                {
                    this.generateBox(world, box, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.minZ(), this.boundingBox.maxX() - 1, this.boundingBox.maxY(), this.boundingBox.maxZ(), Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                    this.generateBox(world, box, this.boundingBox.minX(), this.boundingBox.minY(), this.boundingBox.minZ() + 1, this.boundingBox.maxX(), this.boundingBox.maxY(), this.boundingBox.maxZ() - 1, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                }

                this.placeSupportPillar(world, box, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.minZ() + 1, this.boundingBox.maxY());
                this.placeSupportPillar(world, box, this.boundingBox.minX() + 1, this.boundingBox.minY(), this.boundingBox.maxZ() - 1, this.boundingBox.maxY());
                this.placeSupportPillar(world, box, this.boundingBox.maxX() - 1, this.boundingBox.minY(), this.boundingBox.minZ() + 1, this.boundingBox.maxY());
                this.placeSupportPillar(world, box, this.boundingBox.maxX() - 1, this.boundingBox.minY(), this.boundingBox.maxZ() - 1, this.boundingBox.maxY());

                for (int i = this.boundingBox.minX(); i <= this.boundingBox.maxX(); ++i)
                {
                    for (int j = this.boundingBox.minZ(); j <= this.boundingBox.maxZ(); ++j)
                    {
                        if (this.getBlock(world, i, this.boundingBox.minY() - 1, j, box).isAir() && this.getSkyBrightness(world, i, this.boundingBox.minY() - 1, j, box) < 8)
                        {
                            this.setBlockState(world, iblockstate, i, this.boundingBox.minY() - 1, j, box);
                        }
                    }
                }
                return true;
            }
        }

        private void placeSupportPillar(WorldGenLevel world, BoundingBox box, int x, int minY, int z, int maxY)
        {
            if (!this.getBlock(world, x, maxY + 1, z, box).isAir())
            {
                this.generateBox(world, box, x, minY, z, x, maxY, z, this.getPlanks(), Blocks.AIR.defaultBlockState(), false);
            }
        }
    }

    abstract static class Piece extends LegacyDungeonPiece
    {
        protected static LegacyDungeonPiece collision(List<LegacyDungeonPiece> pieces,BoundingBox box){for(var piece:pieces)if(piece.getBoundingBox().intersects(box))return piece;return null;}
        protected static BoundingBox bounds(int[] a){if(a.length!=6)throw new IllegalArgumentException("Invalid mine room entrance bounds");return new BoundingBox(a[0],a[1],a[2],a[3],a[4],a[5]);}
        protected int getSkyBrightness(WorldGenLevel level,int x,int y,int z,BoundingBox bounds){BlockPos p=new BlockPos(getWorldX(x,z),getWorldY(y),getWorldZ(x,z));return bounds.isInside(p)?level.getBrightness(LightLayer.SKY,p):0;}
        protected boolean isLiquidInBoundingBox(WorldGenLevel level,BoundingBox bounds){int x0=Math.max(boundingBox.minX()-1,bounds.minX()),x1=Math.min(boundingBox.maxX()+1,bounds.maxX()),y0=Math.max(boundingBox.minY()-1,bounds.minY()),y1=Math.min(boundingBox.maxY()+1,bounds.maxY()),z0=Math.max(boundingBox.minZ()-1,bounds.minZ()),z1=Math.min(boundingBox.maxZ()+1,bounds.maxZ());for(BlockPos p:BlockPos.betweenClosed(x0,y0,z0,x1,y1,z1))if((p.getX()==x0||p.getX()==x1||p.getY()==y0||p.getY()==y1||p.getZ()==z0||p.getZ()==z1)&&!level.getFluidState(p).isEmpty())return true;return false;}
        protected void generateMaybeBox(WorldGenLevel level,BoundingBox bounds,RandomSource random,float chance,int x0,int y0,int z0,int x1,int y1,int z1,BlockState edge,BlockState inside,boolean onlyExisting,int maxLight){for(int y=y0;y<=y1;y++)for(int x=x0;x<=x1;x++)for(int z=z0;z<=z1;z++)if(random.nextFloat()<=chance&&(!onlyExisting||!getBlock(level,x,y,z,bounds).isAir())&&(maxLight<=0||getSkyBrightness(level,x,y,z,bounds)<maxLight))placeBlock(level,x==x0||x==x1||y==y0||y==y1||z==z0||z==z1?edge:inside,x,y,z,bounds);}

        public Piece() {}

        public Piece(int type)
        {
            super(type);
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt) {}

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager) {}

        protected BlockState getPlanks()
        {
            return DungeonContent.block("infected_purlonite_planks").defaultBlockState();
        }

        protected BlockState getFence()
        {
            return DungeonContent.block("infected_purlonite_fence").defaultBlockState();
        }

        protected boolean isSupportingBox(WorldGenLevel world, BoundingBox box, int xMin, int x, int y, int z)
        {
            for (int i = xMin; i <= x; ++i)
            {
                if (this.getBlock(world, i,y + 1, z, box).isAir())
                {
                    return false;
                }
            }
            return true;
        }

        protected Piece generateAndAddPiece(LegacyDungeonPiece component, List<LegacyDungeonPiece> list, RandomSource rand, int x, int y, int z, Direction facing, int type)
        {
            if (type > 8)
            {
                return null;
            }
            else if (Math.abs(x - component.getBoundingBox().minX()) <= 80 && Math.abs(z - component.getBoundingBox().minZ()) <= 80)
            {
                Piece piece = this.createRandomShaftPiece(list, rand, x, y, z, facing, type + 1);

                if (piece != null)
                {
                    list.add(piece);
                    piece.buildComponent(component, list, rand);
                }
                return piece;
            }
            else
            {
                return null;
            }
        }

        private Piece createRandomShaftPiece(List<LegacyDungeonPiece> component, RandomSource rand, int x, int y, int z, @Nullable Direction facing, int type)
        {
            int i = rand.nextInt(100);

            if (i >= 80)
            {
                BoundingBox box = this.findCrossing(component, rand, x, y, z, facing);

                if (box != null)
                {
                    return new DionaCross(type, box, facing);
                }
            }
            else if (i >= 70)
            {
                BoundingBox box = this.findStairs(component, rand, x, y, z, facing);

                if (box != null)
                {
                    return new DionaStairs(type, box, facing);
                }
            }
            else
            {
                BoundingBox box = this.findCorridorSize(rand, x, y, z, facing);
                return new DionaCorridor(type, rand, box, facing);
            }
            return null;
        }

        private BoundingBox findCorridorSize(RandomSource rand, int x, int y, int z, Direction facing)
        {
            BoundingBox box = new BoundingBox(x, y, z, x, y + 2, z);
            int i;

            for (i = rand.nextInt(3) + 2; i > 0; --i)
            {
                int j = i * 5;

                switch (facing)
                {
                    case SOUTH:
                        box = new BoundingBox(box.minX(), box.minY(), box.minZ(), x + 2, box.maxY(), box.maxZ());
                        box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), z + j - 1);
                        break;
                    case WEST:
                        box = new BoundingBox(x - (j - 1), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
                        box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), z + 2);
                        break;
                    case EAST:
                        box = new BoundingBox(box.minX(), box.minY(), box.minZ(), x + j - 1, box.maxY(), box.maxZ());
                        box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), z + 2);
                    case NORTH:
                    default:
                        box = new BoundingBox(box.minX(), box.minY(), box.minZ(), x + 2, box.maxY(), box.maxZ());
                        box = new BoundingBox(box.minX(), box.minY(), z - (j - 1), box.maxX(), box.maxY(), box.maxZ());
                        break;
                }
            }
            return box;
        }

        private BoundingBox findCrossing(List<LegacyDungeonPiece> list, RandomSource rand, int x, int y, int z, Direction facing)
        {
            BoundingBox box = new BoundingBox(x, y, z, x, y + 2, z);

            if (rand.nextInt(4) == 0)
            {
                box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY() + (4), box.maxZ());
            }

            switch (facing)
            {
                case SOUTH:
                    box = new BoundingBox(x - 1, box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), x + 3, box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), z + 3 + 1);
                    break;
                case WEST:
                    box = new BoundingBox(x - 4, box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), z - 1, box.maxX(), box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), z + 3);
                    break;
                case EAST:
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), x + 3 + 1, box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), z - 1, box.maxX(), box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), z + 3);
                case NORTH:
                default:
                    box = new BoundingBox(x - 1, box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), x + 3, box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), z - 4, box.maxX(), box.maxY(), box.maxZ());
                    break;
            }
            return collision(list, box) != null ? null : box;
        }

        private BoundingBox findStairs(List<LegacyDungeonPiece> list, RandomSource rand, int x, int y, int z, Direction facing)
        {
            BoundingBox box = new BoundingBox(x, y - 5, z, x, y + 2, z);

            switch (facing)
            {
                case SOUTH:
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), x + 2, box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), z + 8);
                    break;
                case WEST:
                    box = new BoundingBox(x - 8, box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), z + 2);
                    break;
                case EAST:
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), x + 8, box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), z + 2);
                    break;
                default:
                    box = new BoundingBox(box.minX(), box.minY(), box.minZ(), x + 2, box.maxY(), box.maxZ());
                    box = new BoundingBox(box.minX(), box.minY(), z - 8, box.maxX(), box.maxY(), box.maxZ());
                    break;
            }
            return collision(list, box) != null ? null : box;
        }
    }

    public static class DionaRoom extends Piece
    {
        private final List<BoundingBox> roomsLinkedToTheRoom = new LinkedList<>();

        public DionaRoom() {}

        public DionaRoom(int type, RandomSource rand, int x, int z)
        {
            super(type);
            this.boundingBox = new BoundingBox(x, 50, z, x + 7 + rand.nextInt(6), 54 + rand.nextInt(6), z + 7 + rand.nextInt(6));
        }

        @Override
        public void buildComponent(LegacyDungeonPiece component, List<LegacyDungeonPiece> list, RandomSource rand)
        {
            int i = this.getGenDepth();
            int k = this.boundingBox.getYSpan() - 3 - 1;
            int l;

            if (k <= 0)
            {
                k = 1;
            }
            for (int j = 0; j < this.boundingBox.getXSpan(); j = l + 4)
            {
                l = j + rand.nextInt(this.boundingBox.getXSpan());

                if (l + 3 > this.boundingBox.getXSpan())
                {
                    break;
                }

                Piece piece = this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + l, this.boundingBox.minY() + rand.nextInt(k) + 1, this.boundingBox.minZ() - 1, Direction.NORTH, i);

                if (piece != null)
                {
                    BoundingBox box = piece.getBoundingBox();
                    this.roomsLinkedToTheRoom.add(new BoundingBox(box.minX(), box.minY(), this.boundingBox.minZ(), box.maxX(), box.maxY(), this.boundingBox.minZ() + 1));
                }
            }

            for (int i1 = 0; i1 < this.boundingBox.getXSpan(); i1 = l + 4)
            {
                l = i1 + rand.nextInt(this.boundingBox.getXSpan());

                if (l + 3 > this.boundingBox.getXSpan())
                {
                    break;
                }

                Piece piece = this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() + l, this.boundingBox.minY() + rand.nextInt(k) + 1, this.boundingBox.maxZ() + 1, Direction.SOUTH, i);

                if (piece != null)
                {
                    BoundingBox box1 = piece.getBoundingBox();
                    this.roomsLinkedToTheRoom.add(new BoundingBox(box1.minX(), box1.minY(), this.boundingBox.maxZ() - 1, box1.maxX(), box1.maxY(), this.boundingBox.maxZ()));
                }
            }

            for (int j1 = 0; j1 < this.boundingBox.getZSpan(); j1 = l + 4)
            {
                l = j1 + rand.nextInt(this.boundingBox.getZSpan());

                if (l + 3 > this.boundingBox.getZSpan())
                {
                    break;
                }

                Piece piece = this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY() + rand.nextInt(k) + 1, this.boundingBox.minZ() + l, Direction.WEST, i);

                if (piece != null)
                {
                    BoundingBox box2 = piece.getBoundingBox();
                    this.roomsLinkedToTheRoom.add(new BoundingBox(this.boundingBox.minX(), box2.minY(), box2.minZ(), this.boundingBox.minX() + 1, box2.maxY(), box2.maxZ()));
                }
            }

            for (int k1 = 0; k1 < this.boundingBox.getZSpan(); k1 = l + 4)
            {
                l = k1 + rand.nextInt(this.boundingBox.getZSpan());

                if (l + 3 > this.boundingBox.getZSpan())
                {
                    break;
                }

                LegacyDungeonPiece structurecomponent = this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY() + rand.nextInt(k) + 1, this.boundingBox.minZ() + l, Direction.EAST, i);

                if (structurecomponent != null)
                {
                    BoundingBox box3 = structurecomponent.getBoundingBox();
                    this.roomsLinkedToTheRoom.add(new BoundingBox(this.boundingBox.maxX() - 1, box3.minY(), box3.minZ(), this.boundingBox.maxX(), box3.maxY(), box3.maxZ()));
                }
            }
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.isLiquidInBoundingBox(world, box))
            {
                return false;
            }
            else
            {
                this.generateBox(world, box, this.boundingBox.minX(), this.boundingBox.minY(), this.boundingBox.minZ(), this.boundingBox.maxX(), this.boundingBox.minY(), this.boundingBox.maxZ(), DungeonContent.block("diona_sub_surface_rock").defaultBlockState(), Blocks.AIR.defaultBlockState(), true);
                this.generateBox(world, box, this.boundingBox.minX(), this.boundingBox.minY() + 1, this.boundingBox.minZ(), this.boundingBox.maxX(), Math.min(this.boundingBox.minY() + 3, this.boundingBox.maxY()), this.boundingBox.maxZ(), Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);

                for (BoundingBox room : this.roomsLinkedToTheRoom)
                {
                    this.generateBox(world, room, room.minX(), room.maxY() - 2, room.minZ(), room.maxX(), room.maxY(), room.maxZ(), Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                }
                this.generateUpperHalfSphere(world, box, this.boundingBox.minX(), this.boundingBox.minY() + 4, this.boundingBox.minZ(), this.boundingBox.maxX(), this.boundingBox.maxY(), this.boundingBox.maxZ(), Blocks.AIR.defaultBlockState(), false);
                return true;
            }
        }

        @Override
        public void move(int x, int y, int z)
        {
            super.move(x, y, z);

            for (BoundingBox box : this.roomsLinkedToTheRoom)
            {
                box.move(x, y, z);
            }
        }

        @Override
        protected void writeStructureToNBT(CompoundTag nbt)
        {
            ListTag nbttaglist = new ListTag();

            for (BoundingBox box : this.roomsLinkedToTheRoom)
            {
                nbttaglist.add(new net.minecraft.nbt.IntArrayTag(new int[]{box.minX(),box.minY(),box.minZ(),box.maxX(),box.maxY(),box.maxZ()}));
            }
            nbt.put("Entrances", nbttaglist);
        }

        @Override
        protected void readStructureFromNBT(CompoundTag nbt, StructureTemplateManager manager)
        {
            ListTag nbttaglist = nbt.getList("Entrances", 11);

            for (int i = 0; i < nbttaglist.size(); ++i)
            {
                this.roomsLinkedToTheRoom.add(bounds(nbttaglist.getIntArray(i)));
            }
        }
    }

    public static class DionaStairs extends Piece
    {
        public DionaStairs() {}

        public DionaStairs(int type, BoundingBox box, Direction facing)
        {
            super(type);
            this.setOrientation(facing);
            this.boundingBox = box;
        }

        @Override
        public void buildComponent(LegacyDungeonPiece component, List<LegacyDungeonPiece> list, RandomSource rand)
        {
            int i = this.getGenDepth();
            Direction enumfacing = this.getOrientation();

            if (enumfacing != null)
            {
                switch (enumfacing)
                {
                    case SOUTH:
                        this.generateAndAddPiece(component, list, rand, this.boundingBox.minX(), this.boundingBox.minY(), this.boundingBox.maxZ() + 1, Direction.SOUTH, i);
                        break;
                    case WEST:
                        this.generateAndAddPiece(component, list, rand, this.boundingBox.minX() - 1, this.boundingBox.minY(), this.boundingBox.minZ(), Direction.WEST, i);
                        break;
                    case EAST:
                        this.generateAndAddPiece(component, list, rand, this.boundingBox.maxX() + 1, this.boundingBox.minY(), this.boundingBox.minZ(), Direction.EAST, i);
                        break;
                    default:
                        this.generateAndAddPiece(component, list, rand, this.boundingBox.minX(), this.boundingBox.minY(), this.boundingBox.minZ() - 1, Direction.NORTH, i);
                        break;
                }
            }
        }

        @Override
        public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
        {
            if (this.isLiquidInBoundingBox(world, box))
            {
                return false;
            }
            else
            {
                this.generateBox(world, box, 0, 5, 0, 2, 7, 1, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                this.generateBox(world, box, 0, 0, 7, 2, 2, 8, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);

                for (int i = 0; i < 5; ++i)
                {
                    this.generateBox(world, box, 0, 5 - i - (i < 4 ? 1 : 0), 2 + i, 2, 7 - i, 2 + i, Blocks.AIR.defaultBlockState(), Blocks.AIR.defaultBlockState(), false);
                }
                return true;
            }
        }
    }
}