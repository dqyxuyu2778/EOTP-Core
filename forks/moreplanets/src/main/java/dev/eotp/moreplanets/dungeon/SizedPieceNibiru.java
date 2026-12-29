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
public abstract class SizedPieceNibiru extends DirectionalPieceNibiru
{
    protected int sizeX;
    protected int sizeY;
    protected int sizeZ;

    public SizedPieceNibiru() {}

    public SizedPieceNibiru(DungeonConfigurationMP configuration, int sizeX, int sizeY, int sizeZ, Direction direction)
    {
        super(configuration, direction);
        this.sizeX = sizeX;
        this.sizeY = sizeY;
        this.sizeZ = sizeZ;
    }

    @Override
    protected void writeStructureToNBT(CompoundTag tagCompound)
    {
        super.writeStructureToNBT(tagCompound);
        tagCompound.putInt("SizeX", this.sizeX);
        tagCompound.putInt("SizeY", this.sizeY);
        tagCompound.putInt("SizeZ", this.sizeZ);
    }

    @Override
    protected void readStructureFromNBT(CompoundTag tagCompound, StructureTemplateManager manager)
    {
        super.readStructureFromNBT(tagCompound, manager);
        this.sizeX = tagCompound.getInt("SizeX");
        this.sizeY = tagCompound.getInt("SizeY");
        this.sizeZ = tagCompound.getInt("SizeZ");
    }

    public int getSizeX()
    {
        return this.sizeX;
    }

    public int getSizeY()
    {
        return this.sizeY;
    }

    public int getSizeZ()
    {
        return this.sizeZ;
    }
}