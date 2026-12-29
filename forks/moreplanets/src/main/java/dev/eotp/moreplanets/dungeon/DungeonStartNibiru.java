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
public class DungeonStartNibiru extends EntranceCraterNibiru
{
    public final List<LegacyDungeonPiece> attachedComponents = new ArrayList<>();
    public final List<BoundingBox> componentBounds = new ArrayList<>();

    public DungeonStartNibiru() {}

    public DungeonStartNibiru(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ)
    {
        super(configuration, rand, blockPosX, blockPosZ);
    }

    @Override
    public void buildComponent(LegacyDungeonPiece component, List<LegacyDungeonPiece> listIn, RandomSource rand)
    {
        boolean validAttempt = false;
        final int maxAttempts = 10;
        int attempts = 0;

        while (!validAttempt && attempts < maxAttempts)
        {
            this.attachedComponents.clear();
            this.componentBounds.clear();
            this.componentBounds.add(this.boundingBox);
            listIn.clear();
            listIn.add(this);
            PieceNibiru next = this.getNextPiece(this, rand);

            while (next != null)
            {
                listIn.add(next);
                this.attachedComponents.add(next);
                this.componentBounds.add(next.getBoundingBox());
                next = next.getNextPiece(this, rand);
            }
            if (this.attachedComponents.size() >= 3 && this.attachedComponents.get(this.attachedComponents.size() - 1) instanceof RoomTreasureNibiru && this.attachedComponents.get(this.attachedComponents.size() - 3) instanceof RoomBossNibiru)
            {
                validAttempt = true;
            }
            attempts++;
        }

        DungeonContent.LOGGER.debug("Dungeon generation took {} attempt(s)", attempts);

        if (!validAttempt)
        {
            int xPos = this.boundingBox.minX() + (this.boundingBox.maxX() - this.boundingBox.minX()) / 2;
            int zPos = this.boundingBox.minZ() + (this.boundingBox.maxZ() - this.boundingBox.minZ()) / 2;
            DungeonContent.LOGGER.error("Could not find valid dungeon layout! This is a bug, please report it, including your world seed (/seed) and dungeon location {} {}", xPos, zPos);
        }
        super.buildComponent(component, listIn, rand);
    }

    public boolean checkIntersection(BoundingBox bounds)
    {
        for (int i = 0; i < this.componentBounds.size() - 1; ++i)
        {
            BoundingBox boundingBox = this.componentBounds.get(i);

            if (boundingBox.intersects(bounds))
            {
                return true;
            }
        }
        return false;
    }
}