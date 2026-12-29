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
public class EntranceCraterNibiru extends SizedPieceNibiru
{
    private final int range = 16;

    public EntranceCraterNibiru() {}

    public EntranceCraterNibiru(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ)
    {
        super(configuration, rand.nextInt(4) + 6, 12, rand.nextInt(4) + 6, Direction.Plane.HORIZONTAL.getRandomDirection(rand));
        this.setOrientation(Direction.SOUTH);
        this.boundingBox = new BoundingBox(blockPosX - this.range, configuration.getYPosition() + 11, blockPosZ - this.range, blockPosX + this.range, 150, blockPosZ + this.range);
    }

    @Override
    public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox box)
    {
        int maxLevel = 0;

        for (int i = -this.range; i <= this.range; i++)
        {
            for (int k = -this.range; k <= this.range; k++)
            {
                int j = 150;
                int x = this.getWorldX(i + this.range, k + this.range);
                int z = this.getWorldZ(i + this.range, k + this.range);

                while (j >= 0)
                {
                    j--;

                    int y = this.getWorldY(j);
                    BlockPos blockpos = new BlockPos(x, y, z);
                    Block block = world.getBlockState(blockpos).getBlock();

                    if (Blocks.AIR != block)
                    {
                        break;
                    }
                }
                maxLevel = Math.max(maxLevel, j + 3);
            }
        }

        Mirror mirror = Mirror.NONE;
        Rotation rotation = Rotation.NONE;

        if (this.getOrientation() != null)
        {
            switch (this.getOrientation())
            {
            case SOUTH:
                mirror = Mirror.LEFT_RIGHT;
                break;
            case WEST:
                mirror = Mirror.LEFT_RIGHT;
                rotation = Rotation.CLOCKWISE_90;
                break;
            case EAST:
                rotation = Rotation.CLOCKWISE_90;
                break;
            default:
                break;
            }
        }

        for (int i = -this.range; i < this.range; i++)
        {
            for (int k = -this.range; k < this.range; k++)
            {
                double xDev = i / 20D;
                double zDev = k / 20D;
                double distance = xDev * xDev + zDev * zDev;
                int depth = (int) Math.abs(0.5 / (distance + .00001D));
                int helper = 0;

                for (int j = maxLevel; j > 1 && helper <= depth; j--)
                {
                    BlockPos blockpos = new BlockPos(this.getWorldX(i + this.range, k + this.range), this.getWorldY(j), this.getWorldZ(i + this.range, k + this.range));
                    BlockState state = Blocks.AIR.defaultBlockState();

                    if (mirror != Mirror.NONE)
                    {
                        state = state.mirror(mirror);
                    }
                    if (rotation != Rotation.NONE)
                    {
                        state = state.rotate(rotation);
                    }
                    if (box.isInside(blockpos)) world.setBlock(blockpos, state, 2);
                    helper++;
                }
            }
        }
        return true;
    }

    @Override
    public PieceNibiru getNextPiece(DungeonStartNibiru startPiece, RandomSource rand)
    {
        return new RoomEntranceNibiru(this.configuration, rand, this.boundingBox.minX() + this.boundingBox.getXSpan() / 2, this.boundingBox.minZ() + this.boundingBox.getZSpan() / 2);
    }
}