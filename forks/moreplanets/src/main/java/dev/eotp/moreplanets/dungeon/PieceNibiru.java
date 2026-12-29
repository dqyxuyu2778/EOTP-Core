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
public abstract class PieceNibiru extends LegacyDungeonPiece
{
    protected DungeonConfigurationMP configuration;

    public PieceNibiru() {}

    public PieceNibiru(DungeonConfigurationMP configuration)
    {
        this.configuration = configuration;
    }

    @Override
    protected void writeStructureToNBT(CompoundTag tagCompound)
    {
        this.configuration.writeToNBT(tagCompound);
    }

    @Override
    protected void readStructureFromNBT(CompoundTag tagCompound, StructureTemplateManager manager)
    {
        if (this.configuration == null)
        {
            this.configuration = new DungeonConfigurationMP();
            this.configuration.readFromNBT(tagCompound);
        }
    }

    protected BoundingBox getExtension(Direction direction, int length, int width)
    {
        int blockX, blockZ, sizeX, sizeZ;

        switch (direction)
        {
        case NORTH:
            sizeX = width;
            sizeZ = length;
            blockX = this.boundingBox.minX() + (this.boundingBox.maxX() - this.boundingBox.minX()) / 2 - sizeX / 2;
            blockZ = this.boundingBox.minZ() - sizeZ;
            break;
        case EAST:
            sizeX = length;
            sizeZ = width;
            blockX = this.boundingBox.maxX();
            blockZ = this.boundingBox.minZ() + (this.boundingBox.maxZ() - this.boundingBox.minZ()) / 2 - sizeZ / 2;
            break;
        case SOUTH:
            sizeX = width;
            sizeZ = length;
            blockX = this.boundingBox.minX() + (this.boundingBox.maxX() - this.boundingBox.minX()) / 2 - sizeX / 2;
            blockZ = this.boundingBox.maxZ();
            break;
        case WEST:
        default:
            sizeX = length;
            sizeZ = width;
            blockX = this.boundingBox.minX() - sizeX;
            blockZ = this.boundingBox.minZ() + (this.boundingBox.maxZ() - this.boundingBox.minZ()) / 2 - sizeZ / 2;
            break;
        }
        return new BoundingBox(blockX, this.configuration.getYPosition(), blockZ, blockX + sizeX, this.configuration.getYPosition() + this.configuration.getHallwayHeight(), blockZ + sizeZ);
    }

    protected PieceNibiru getNextPiece(DungeonStartNibiru startPiece, RandomSource rand)
    {
        return null;
    }
}