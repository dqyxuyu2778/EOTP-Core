package dev.eotp.moreplanets.dungeon;

import java.util.*;
import java.lang.reflect.Constructor;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.phys.Vec3;
import dev.eotp.moreplanets.*;

/** More Planets MIT upstream dungeon geometry; native 1.21.1 API adaptation. */
public class CorridorNibiru extends SizedPieceNibiru
{
    public CorridorNibiru() {}

    public CorridorNibiru(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, int sizeX, int sizeY, int sizeZ, Direction direction)
    {
        super(configuration, sizeX, sizeY, sizeZ, direction);
        this.setOrientation(Direction.SOUTH);
        this.boundingBox = new BoundingBox(blockPosX, configuration.getYPosition(), blockPosZ, blockPosX + sizeX, configuration.getYPosition() + sizeY, blockPosZ + sizeZ);
    }

    @Override
    public boolean addComponentParts(WorldGenLevel worldIn, RandomSource randomIn, BoundingBox structureBoundingBoxIn)
    {
        for (int i = 0; i < this.boundingBox.getXSpan(); i++)
        {
            for (int j = 0; j < this.boundingBox.getYSpan(); j++)
            {
                for (int k = 0; k < this.boundingBox.getZSpan(); k++)
                {
                    if (j == 2 && this.getDirection().getAxis() == Direction.Axis.Z && k != this.boundingBox.getZSpan() - 1)
                    {
                        if (i == 0 || i == this.boundingBox.getXSpan() - 1)
                        {
                            this.setBlockState(worldIn, DungeonContent.block("nuclear_waste_fluid_block").defaultBlockState(), i, j, k + 1, structureBoundingBoxIn);
                        }
                        else if (i == 1 || i == this.boundingBox.getXSpan() - 2)
                        {
                            this.setBlockState(worldIn, Blocks.IRON_BARS.defaultBlockState(), i, j, k + 1, structureBoundingBoxIn);
                        }
                        else
                        {
                            this.setBlockState(worldIn, Blocks.AIR.defaultBlockState(), i, j, k, structureBoundingBoxIn);
                        }
                    }
                    else if (j == 2 && this.getDirection().getAxis() == Direction.Axis.X && i != this.boundingBox.getXSpan() - 1)
                    {
                        if (k == 0 || k == this.boundingBox.getZSpan() - 1)
                        {
                            this.setBlockState(worldIn, DungeonContent.block("nuclear_waste_fluid_block").defaultBlockState(), i + 1, j, k, structureBoundingBoxIn);
                        }
                        else if (k == 1 || k == this.boundingBox.getZSpan() - 2)
                        {
                            this.setBlockState(worldIn, Blocks.IRON_BARS.defaultBlockState(), i + 1, j, k, structureBoundingBoxIn);
                        }
                        else
                        {
                            this.setBlockState(worldIn, Blocks.AIR.defaultBlockState(), i, j, k, structureBoundingBoxIn);
                        }
                    }
                    else if (this.getDirection().getAxis() == Direction.Axis.Z && (i == 1 || i == this.boundingBox.getXSpan() - 2) || j == 0 || j == this.boundingBox.getYSpan() - 1 || this.getDirection().getAxis() == Direction.Axis.X && (k == 1 || k == this.boundingBox.getZSpan() - 2))
                    {
                        this.setBlockState(worldIn, j == 0 || j == this.boundingBox.getYSpan() - 1 ? DungeonContent.block("mossy_nibiru_dungeon_brick").defaultBlockState() : this.configuration.getBrickBlock(), i, j, k, structureBoundingBoxIn);
                    }
                    else if (this.getDirection().getAxis() == Direction.Axis.Z && (i == 0 || i == this.boundingBox.getXSpan() - 1) || this.getDirection().getAxis() == Direction.Axis.X && (k == 0 || k == this.boundingBox.getZSpan() - 1))
                    {
                        this.setBlockState(worldIn, j == this.boundingBox.getYSpan() - 1 ? DungeonContent.block("mossy_nibiru_dungeon_brick").defaultBlockState() : this.configuration.getBrickBlock(), i, j, k, structureBoundingBoxIn);
                    }
                    else
                    {
                        this.setBlockState(worldIn, Blocks.AIR.defaultBlockState(), i, j, k, structureBoundingBoxIn);
                    }
                }
            }
        }
        return true;
    }

    @Override
    public PieceNibiru getNextPiece(DungeonStartNibiru startPiece, RandomSource rand)
    {
        int pieceCount = startPiece.attachedComponents.size();

        if (pieceCount > 10 && startPiece.attachedComponents.get(pieceCount - 2) instanceof RoomBossNibiru)
        {
            try
            {
                return this.getRoom(this.configuration.getTreasureRoom(), startPiece, rand);
            }
            catch (Exception e)
            {
                e.printStackTrace();
            }
        }
        else
        {
            int bossRoomChance = Math.max((int) (20.0 / (pieceCount - 10)), 1);
            boolean bossRoom = pieceCount > 25 || pieceCount > 10 && rand.nextInt(bossRoomChance) == 0;

            if (bossRoom)
            {
                try
                {
                    return this.getRoom(this.configuration.getBossRoom(), startPiece, rand);
                }
                catch (Exception e)
                {
                    e.printStackTrace();
                    return null;
                }
            }
            else
            {
                BoundingBox extension = this.getExtension(this.getDirection(), rand.nextInt(4) + 6, rand.nextInt(4) + 6);

                if (startPiece.checkIntersection(extension))
                {
                    return null;
                }

                int sizeX = extension.maxX() - extension.minX();
                int sizeZ = extension.maxZ() - extension.minZ();
                int sizeY = this.configuration.getRoomHeight();
                int blockX = extension.minX();
                int blockZ = extension.minZ();

                if (Math.abs(startPiece.getBoundingBox().maxZ() - this.boundingBox.minZ()) > 200)
                {
                    return null;
                }
                if (Math.abs(startPiece.getBoundingBox().maxX() - this.boundingBox.minX()) > 200)
                {
                    return null;
                }

                PieceNibiru lastPiece = startPiece.attachedComponents.size() <= 2 ? null : (PieceNibiru) startPiece.attachedComponents.get(startPiece.attachedComponents.size() - 2);

                if (!(lastPiece instanceof RoomSpawnerNibiru))
                {
                    return new RoomSpawnerNibiru(this.configuration, rand, blockX, blockZ, sizeX, sizeY, sizeZ, this.getDirection().getOpposite());
                }
                else
                {
                    if (rand.nextInt(2) == 0)
                    {
                        return new RoomEmptyNibiru(this.configuration, rand, blockX, blockZ, sizeX, sizeY, sizeZ, this.getDirection().getOpposite());
                    }
                    else
                    {
                        return new RoomChestNibiru(this.configuration, rand, blockX, blockZ, sizeX, sizeY, sizeZ, this.getDirection().getOpposite());
                    }
                }
            }
        }
        return null;
    }

    
    private <T extends SizedPieceNibiru> T getRoom(Class<?> clazz, DungeonStartNibiru startPiece, RandomSource rand)
    {
        try
        {
            Constructor<?> c0 = clazz.getConstructor(DungeonConfigurationMP.class, RandomSource.class, Integer.TYPE, Integer.TYPE, Direction.class);
            T dummy = (T) c0.newInstance(this.configuration, rand, 0, 0, this.getDirection().getOpposite());
            BoundingBox extension = this.getExtension(this.getDirection(), this.getDirection().getAxis() == Direction.Axis.X ? dummy.getSizeX() : dummy.getSizeZ(), this.getDirection().getAxis() == Direction.Axis.X ? dummy.getSizeZ() : dummy.getSizeX());

            if (startPiece.checkIntersection(extension))
            {
                return null;
            }

            int sizeX = extension.maxX() - extension.minX();
            int sizeZ = extension.maxZ() - extension.minZ();
            int sizeY = dummy.getSizeY();
            int blockX = extension.minX();
            int blockZ = extension.minZ();
            Constructor<?> c1 = clazz.getConstructor(DungeonConfigurationMP.class, RandomSource.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE, Direction.class);
            return (T) c1.newInstance(this.configuration, rand, blockX, blockZ, sizeX, sizeY, sizeZ, this.getDirection().getOpposite());
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
        return null;
    }
}