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
public class CorridorMP extends SizedPieceMP
{
    public CorridorMP() {}

    public CorridorMP(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, int sizeX, int sizeY, int sizeZ, Direction direction)
    {
        super(configuration, sizeX, sizeY, sizeZ, direction);
        this.setOrientation(Direction.SOUTH);
        this.boundingBox = new BoundingBox(blockPosX, configuration.getYPosition(), blockPosZ, blockPosX + sizeX, configuration.getYPosition() + sizeY, blockPosZ + sizeZ);
    }

    @Override
    public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox structureBoundingBox)
    {
        for (int i = 0; i < this.boundingBox.getXSpan(); i++)
        {
            for (int j = 0; j < this.boundingBox.getYSpan(); j++)
            {
                for (int k = 0; k < this.boundingBox.getZSpan(); k++)
                {
                    if (this.getDirection().getAxis() == Direction.Axis.Z && (i == 0 || i == this.boundingBox.getXSpan() - 1) || j == 0 || j == this.boundingBox.getYSpan() - 1 || this.getDirection().getAxis() == Direction.Axis.X && (k == 0 || k == this.boundingBox.getZSpan() - 1))
                    {
                        this.setBlockState(world, this.configuration.getBrickBlock(), i, j, k, structureBoundingBox);
                    }
                    else
                    {
                        if (j == this.boundingBox.getYSpan() - 2)
                        {
                            if (this.getDirection().getAxis() == Direction.Axis.Z && (k + 1) % 4 == 0 && (i == 1 || i == this.boundingBox.getXSpan() - 2))
                            {
                                this.setBlockState(world, this.configuration.getTorchBlock().setValue(WallTorchBlock.FACING, i == 1 ? Direction.WEST.getOpposite() : Direction.EAST.getOpposite()), i, j, k, structureBoundingBox);
                                continue;
                            }
                            else if (this.getDirection().getAxis() == Direction.Axis.X && (i + 1) % 4 == 0 && (k == 1 || k == this.boundingBox.getZSpan() - 2))
                            {
                                this.setBlockState(world, this.configuration.getTorchBlock().setValue(WallTorchBlock.FACING, k == 1 ? Direction.SOUTH.getOpposite() : Direction.NORTH.getOpposite()), i, j, k, structureBoundingBox);
                                continue;
                            }
                        }
                        this.setBlockState(world, Blocks.AIR.defaultBlockState(), i, j, k, structureBoundingBox);
                    }
                }
            }
        }
        return true;
    }

    
    private <T extends SizedPieceMP> T getRoom(Class<? extends LegacyDungeonPiece> clazz, DungeonStartMP startPiece, RandomSource rand)
    {
        try
        {
            Constructor<? extends T> c0 = (Constructor<? extends T>) clazz.getConstructor(DungeonConfigurationMP.class, RandomSource.class, Integer.TYPE, Integer.TYPE, Direction.class);
            T dummy = c0.newInstance(this.configuration, rand, 0, 0, this.getDirection().getOpposite());
            BoundingBox extension = this.getExtension(this.getDirection(), this.getDirection().getAxis() == Direction.Axis.X ? dummy.getSizeX() : dummy.getSizeZ(), this.getDirection().getAxis() == Direction.Axis.X ? dummy.getSizeZ() : dummy.getSizeX());

            if (startPiece.checkIntersection(extension))
            {
                return null;
            }
            int sizeX = extension.maxX() - extension.minX();
            int sizeZ = extension.maxZ() - extension.minZ();
            int sizeY = dummy.sizeY;
            int blockX = extension.minX();
            int blockZ = extension.minZ();
            Constructor<? extends T> c1 = (Constructor<? extends T>) clazz.getConstructor(DungeonConfigurationMP.class, RandomSource.class, Integer.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE, Integer.TYPE, Direction.class);
            return c1.newInstance(this.configuration, rand, blockX, blockZ, sizeX, sizeY, sizeZ, this.getDirection().getOpposite());
        }
        catch (Exception e)
        {
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public PieceMP getNextPiece(DungeonStartMP startPiece, RandomSource rand)
    {
        int pieceCount = startPiece.attachedComponents.size();

        if (pieceCount > 10 && startPiece.attachedComponents.get(pieceCount - 2) instanceof RoomBossMP)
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

                switch (rand.nextInt(3))
                {
                case 0:
                    try
                    {
                        return this.getRoom(this.configuration.getSpawnerRoom(), startPiece, rand);
                    }
                    catch (Exception e)
                    {
                        e.printStackTrace();
                    }
                case 1:
                    try
                    {
                        return this.getRoom(this.configuration.getChestRoom(), startPiece, rand);
                    }
                    catch (Exception e)
                    {
                        e.printStackTrace();
                    }
                default:
                    return new RoomEmptyMP(this.configuration, rand, blockX, blockZ, sizeX, sizeY, sizeZ, this.getDirection().getOpposite());
                }
            }
        }
        return null;
    }
}