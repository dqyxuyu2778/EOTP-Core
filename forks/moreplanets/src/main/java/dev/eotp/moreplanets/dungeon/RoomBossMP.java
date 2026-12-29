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
public class RoomBossMP extends SizedPieceMP
{
    protected BlockPos chestPos = BlockPos.ZERO;

    public RoomBossMP() {}

    public RoomBossMP(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, Direction entranceDir)
    {
        this(configuration, rand, blockPosX, blockPosZ, rand.nextInt(6) + 14, rand.nextInt(2) + 8, rand.nextInt(6) + 14, entranceDir);
    }

    public RoomBossMP(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, int sizeX, int sizeY, int sizeZ, Direction entranceDir)
    {
        super(configuration, sizeX, sizeY, sizeZ, entranceDir.getOpposite());
        this.setOrientation(Direction.SOUTH);
        this.sizeX = sizeX;
        this.sizeZ = sizeZ;
        this.sizeY = sizeY;
        int yPos = configuration.getYPosition();
        this.boundingBox = new BoundingBox(blockPosX, yPos, blockPosZ, blockPosX + this.sizeX, yPos + this.sizeY, blockPosZ + this.sizeZ);
    }

    @Override
    public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox boundingBox)
    {
        return false;
    }

    @Override
    public PieceMP getNextPiece(DungeonStartMP startPiece, RandomSource rand)
    {
        return this.getCorridor(rand, startPiece, 10, true);
    }

    @Override
    protected void writeStructureToNBT(CompoundTag tagCompound)
    {
        super.writeStructureToNBT(tagCompound);
        tagCompound.putInt("chestX", this.chestPos.getX());
        tagCompound.putInt("chestY", this.chestPos.getY());
        tagCompound.putInt("chestZ", this.chestPos.getZ());
    }

    @Override
    protected void readStructureFromNBT(CompoundTag tagCompound, StructureTemplateManager manager)
    {
        super.readStructureFromNBT(tagCompound, manager);
        this.chestPos = new BlockPos(tagCompound.getInt("chestX"), tagCompound.getInt("chestY"), tagCompound.getInt("chestZ"));
    }

    public void setChestPos(BlockPos chestPos)
    {
        this.chestPos = chestPos;
    }
}