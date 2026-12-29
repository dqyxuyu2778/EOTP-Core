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
public class RoomTreasureNibiru extends SizedPieceNibiru
{
    public RoomTreasureNibiru() {}

    public RoomTreasureNibiru(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, Direction entranceDir)
    {
        this(configuration, rand, blockPosX, blockPosZ, rand.nextInt(4) + 6, configuration.getRoomHeight(), rand.nextInt(4) + 6, entranceDir);
    }

    public RoomTreasureNibiru(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, int sizeX, int sizeY, int sizeZ, Direction entranceDir)
    {
        super(configuration, sizeX, sizeY, sizeZ, entranceDir.getOpposite());
        this.setOrientation(Direction.SOUTH);
        int yPos = configuration.getYPosition();
        this.boundingBox = new BoundingBox(blockPosX, yPos, blockPosZ, blockPosX + this.sizeX, yPos + this.sizeY, blockPosZ + this.sizeZ);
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
                    if (i == 0 || i == this.sizeX || j == 0 || j == this.sizeY || k == 0 || k == this.sizeZ)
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
                    else if (i == 1 && k == 1 || i == 1 && k == this.sizeZ - 1 || i == this.sizeX - 1 && k == 1 || i == this.sizeX - 1 && k == this.sizeZ - 1)
                    {
                        this.setBlockState(world, this.configuration.getGlowstoneBlock(), i, j, k, boundingBox);
                    }
                    else if (i == this.sizeX / 2 && j == 1 && k == this.sizeZ / 2)
                    {
                        this.setBlockState(world, DungeonContent.block("nibiru_treasure_chest").defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, this.getDirection().getOpposite()), i, j, k, boundingBox);
                        BlockPos blockpos = new BlockPos(this.getWorldX(i, k), this.getWorldY(j), this.getWorldZ(i, k));
                    }
                    else
                    {
                        this.setBlockState(world, Blocks.AIR.defaultBlockState(), i, j, k, boundingBox);
                    }
                }
            }
        }
        return true;
    }

    @Override
    public PieceNibiru getNextPiece(DungeonStartNibiru startPiece, RandomSource rand)
    {
        if (startPiece.attachedComponents.size() > 2)
        {
            LegacyDungeonPiece component = startPiece.attachedComponents.get(startPiece.attachedComponents.size() - 3);

            if (component instanceof RoomBossNibiru)
            {
                BlockPos blockpos = new BlockPos(this.getWorldX(this.sizeX / 2, this.sizeZ / 2), this.getWorldY(1), this.getWorldZ(this.sizeX / 2, this.sizeZ / 2));
                ((RoomBossNibiru) component).setChestPos(blockpos.immutable());
            }
        }
        return null;
    }
}