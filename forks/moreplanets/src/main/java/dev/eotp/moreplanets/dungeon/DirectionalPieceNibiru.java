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
public abstract class DirectionalPieceNibiru extends PieceNibiru
{
    private Direction direction;

    public DirectionalPieceNibiru() {}

    public DirectionalPieceNibiru(DungeonConfigurationMP configuration, Direction direction)
    {
        super(configuration);
        this.direction = direction;
    }

    @Override
    protected void writeStructureToNBT(CompoundTag tagCompound)
    {
        super.writeStructureToNBT(tagCompound);
        tagCompound.putInt("Direction", this.direction.ordinal());
    }

    @Override
    protected void readStructureFromNBT(CompoundTag tagCompound, StructureTemplateManager manager)
    {
        super.readStructureFromNBT(tagCompound, manager);

        if (tagCompound.contains("Direction"))
        {
            this.direction = Direction.from3DDataValue(tagCompound.getInt("Direction"));
        }
        else
        {
            this.direction = Direction.NORTH;
        }
    }

    public PieceNibiru getCorridor(RandomSource rand, DungeonStartNibiru startPiece, int maxAttempts, boolean small)
    {
        Direction randomDir;
        int blockX;
        int blockZ;
        int sizeX;
        int sizeZ;
        boolean valid;
        int attempts = maxAttempts;
        int randDir = rand.nextInt(3);

        do
        {
            randomDir = Direction.from2DDataValue((this.getDirection().getOpposite().get2DDataValue() + 1 + randDir) % 4);
            BoundingBox extension = this.getExtension(randomDir, this.configuration.getHallwayLengthMin() + rand.nextInt(this.configuration.getHallwayLengthMax() - this.configuration.getHallwayLengthMin()), 5);
            blockX = extension.minX();
            blockZ = extension.minZ();
            sizeX = extension.maxX() - extension.minX();
            sizeZ = extension.maxZ() - extension.minZ();
            valid = !startPiece.checkIntersection(extension);
            attempts--;
            randDir++;
        }
        while (!valid && attempts > 0);

        if (!valid)
        {
            return null;
        }
        return new CorridorNibiru(this.configuration, rand, blockX, blockZ, sizeX, small ? 3 : this.configuration.getHallwayHeight(), sizeZ, randomDir);
    }

    public Direction getDirection()
    {
        return this.direction;
    }

    public void setDirection(Direction direction)
    {
        this.direction = direction;
    }
}