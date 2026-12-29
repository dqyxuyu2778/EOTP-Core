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
public class RoomEntranceNibiru extends SizedPieceNibiru
{
    public RoomEntranceNibiru() {}

    public RoomEntranceNibiru(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ)
    {
        super(configuration, rand.nextInt(4) + 6, 12, rand.nextInt(4) + 6, Direction.Plane.HORIZONTAL.getRandomDirection(rand));
        this.setOrientation(Direction.SOUTH);
        int sX = this.sizeX / 2;
        int sZ = this.sizeZ / 2;
        this.boundingBox = new BoundingBox(blockPosX - sX, configuration.getYPosition(), blockPosZ - sZ, blockPosX - sX + this.sizeX, configuration.getYPosition() + this.sizeY, blockPosZ - sZ + this.sizeZ);
        DungeonContent.LOGGER.debug("Generating boss dungeon at {} {} {}", blockPosX, configuration.getYPosition() + 1, blockPosZ);
    }

    @Override
    public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
    {
        for (int i = 0; i <= this.sizeX; i++)
        {
            for (int j = 0; j <= this.sizeY; j++)
            {
                for (int k = 0; k <= this.sizeZ; k++)
                {
                    if (i == 0 || i == this.sizeX || j == 0 || k == 0 || k == this.sizeZ)
                    {
                        this.setBlockState(world, this.configuration.getBrickBlock(), i, j, k, this.boundingBox);
                    }
                    else
                    {
                        this.setBlockState(world, Blocks.AIR.defaultBlockState(), i, j, k, this.boundingBox);
                    }
                }
            }
        }
        return true;
    }

    @Override
    public PieceNibiru getNextPiece(DungeonStartNibiru startPiece, RandomSource rand)
    {
        return this.getCorridor(rand, startPiece, 10, false);
    }
}