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
public class RoomBossDiona extends RoomBossMP
{
    public RoomBossDiona() {}

    public RoomBossDiona(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, int sizeX, int sizeY, int sizeZ, Direction entranceDir)
    {
        super(configuration, rand, blockPosX, blockPosZ, sizeX, sizeY, sizeZ, entranceDir);
    }

    public RoomBossDiona(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, Direction entranceDir)
    {
        super(configuration, rand, blockPosX, blockPosZ, 24, 11, 24, entranceDir);
    }

    @Override
    public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox boundingBox)
    {
        for (int i = 0; i <= this.sizeX; i++)
        {
            for (int j = 0; j <= this.sizeY; j++)
            {
                for (int k = 0; k <= this.sizeZ; k++)
                {
                    if (i == 0 || i == this.sizeX || j == 0 || k == 0 || k == this.sizeZ)
                    {
                        boolean placeBlock = true;

                        if (this.getDirection().getAxis() == Direction.Axis.Z)
                        {
                            int start = (this.boundingBox.maxX() - this.boundingBox.minX()) / 2 - 1;
                            int end = (this.boundingBox.maxX() - this.boundingBox.minX()) / 2 + 1;

                            if (i > start && i <= end && j < 3 && j > 0)
                            {
                                if (this.getDirection() == Direction.SOUTH && k == 0)
                                {
                                    placeBlock = false;
                                }
                                else if (this.getDirection() == Direction.NORTH && k == this.sizeZ)
                                {
                                    placeBlock = false;
                                }
                            }
                        }
                        else
                        {
                            int start = (this.boundingBox.maxZ() - this.boundingBox.minZ()) / 2 - 1;
                            int end = (this.boundingBox.maxZ() - this.boundingBox.minZ()) / 2 + 1;

                            if (k > start && k <= end && j < 3 && j > 0)
                            {
                                if (this.getDirection() == Direction.EAST && i == 0)
                                {
                                    placeBlock = false;
                                }
                                else if (this.getDirection() == Direction.WEST && i == this.sizeX)
                                {
                                    placeBlock = false;
                                }
                            }
                        }
                        if (placeBlock)
                        {
                            this.setBlockState(world, this.configuration.getBrickBlock(), i, j, k, boundingBox);
                        }
                        else
                        {
                            this.setBlockState(world, Blocks.AIR.defaultBlockState(), i, j, k, boundingBox);
                        }
                    }
                    else if (j == this.sizeY)
                    {
                        if ((i <= 2 || k <= 2 || i >= this.sizeX - 2 || k >= this.sizeZ - 2) && rand.nextInt(4) == 0)
                        {
                            this.setBlockState(world, this.configuration.getGlowstoneBlock(), i, j, k, boundingBox);
                        }
                        else
                        {
                            this.setBlockState(world, this.configuration.getBrickBlock(), i, j, k, boundingBox);
                        }
                    }
                    else if (j == 1 && (i <= 2 || k <= 2 || i >= this.sizeX - 2 || k >= this.sizeZ - 2))
                    {
                        if (rand.nextInt(4) == 0)
                        {
                            this.setBlockState(world, this.configuration.getGlowstoneBlock(), i, 0, k, boundingBox);
                        }
                        else
                        {
                            this.setBlockState(world, Blocks.AIR.defaultBlockState(), i, j, k, boundingBox);
                        }

                        if (rand.nextInt(6) == 0)
                        {
                            this.setBlockState(world, DungeonContent.block("zelius_egg").defaultBlockState(), i, j, k, boundingBox);
                        }
                        else
                        {
                            this.setBlockState(world, Blocks.AIR.defaultBlockState(), i, j, k, boundingBox);
                        }
                    }
                    else
                    {
                        this.setBlockState(world, Blocks.AIR.defaultBlockState(), i, j, k, boundingBox);
                    }
                }
            }
        }

        int spawnerX = this.sizeX / 2;
        int spawnerY = 1;
        int spawnerZ = this.sizeZ / 2;
        this.setBlockState(world, DungeonContent.block("diona_dungeon_spawner").defaultBlockState(), spawnerX, spawnerY, spawnerZ, boundingBox);
        BlockPos blockpos = new BlockPos(this.getWorldX(spawnerX, spawnerZ), this.getWorldY(spawnerY), this.getWorldZ(spawnerX, spawnerZ));
        DungeonSpawner spawner = boundingBox.isInside(blockpos) && world.getBlockEntity(blockpos) instanceof DungeonSpawner nativeSpawner ? nativeSpawner : null;
        if (spawner == null || !boundingBox.isInside(blockpos)) return true;
        spawner.setRoom(new Vec3(this.boundingBox.minX() + 1, this.boundingBox.minY() + 1, this.boundingBox.minZ() + 1), new Vec3(this.sizeX - 1, this.sizeY - 1, this.sizeZ - 1));
        spawner.setChestPos(this.chestPos);
        return true;
    }

    @Override
    public PieceMP getCorridor(RandomSource rand, DungeonStartMP startPiece, int maxAttempts, boolean small)
    {
        Direction randomDir;
        int blockX;
        int blockZ;
        int sizeX;
        int sizeZ;
        boolean valid;
        int attempts = maxAttempts;

        do
        {
            int randDir = rand.nextInt(4);
            randomDir = Direction.from2DDataValue((randDir == this.getDirection().getOpposite().get2DDataValue() ? randDir + 1 : randDir) % 4);
            BoundingBox extension = this.getExtension(randomDir, this.configuration.getHallwayLengthMin() + rand.nextInt(this.configuration.getHallwayLengthMax() - this.configuration.getHallwayLengthMin()), 3);
            blockX = extension.minX();
            blockZ = extension.minZ();
            sizeX = extension.maxX() - extension.minX();
            sizeZ = extension.maxZ() - extension.minZ();
            valid = !startPiece.checkIntersection(extension);
            attempts--;
        }
        while (!valid && attempts > 0);

        if (!valid)
        {
            return null;
        }
        return new CorridorMP(this.configuration, rand, blockX, blockZ, sizeX, small ? 3 : this.configuration.getHallwayHeight(), sizeZ, randomDir);
    }
}