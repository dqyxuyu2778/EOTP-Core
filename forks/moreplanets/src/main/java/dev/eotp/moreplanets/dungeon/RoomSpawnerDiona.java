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
public class RoomSpawnerDiona extends RoomEmptyMP
{
    public RoomSpawnerDiona() {}

    public RoomSpawnerDiona(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, int sizeX, int sizeY, int sizeZ, Direction entranceDir)
    {
        super(configuration, rand, blockPosX, blockPosZ, sizeX, sizeY, sizeZ, entranceDir);
    }

    public RoomSpawnerDiona(DungeonConfigurationMP configuration, RandomSource rand, int blockPosX, int blockPosZ, Direction entranceDir)
    {
        super(configuration, rand, blockPosX, blockPosZ, rand.nextInt(4) + 6, configuration.getRoomHeight(), rand.nextInt(4) + 6, entranceDir);
    }

    @Override
    public boolean addComponentParts(WorldGenLevel world, RandomSource rand, BoundingBox boundingBox)
    {
        if (super.addComponentParts(world, rand, boundingBox))
        {
            for (int i = 1; i <= this.sizeX - 1; ++i)
            {
                for (int j = 1; j <= this.sizeY - 1; ++j)
                {
                    for (int k = 1; k <= this.sizeZ - 1; ++k)
                    {
                        if (rand.nextFloat() < 0.025F)
                        {
                            this.setBlockState(world, this.configuration.getWebBlock(), i, j, k, boundingBox);
                        }
                    }
                }
            }

            this.setBlockState(world, Blocks.SPAWNER.defaultBlockState(), 1, 0, 1, boundingBox);
            this.setBlockState(world, Blocks.SPAWNER.defaultBlockState(), this.sizeX - 1, 0, this.sizeZ - 1, boundingBox);
            BlockPos blockpos = new BlockPos(this.getWorldX(1, 1), this.getWorldY(0), this.getWorldZ(1, 1));
            SpawnerBlockEntity spawner = boundingBox.isInside(blockpos) && world.getBlockEntity(blockpos) instanceof SpawnerBlockEntity nativeSpawner ? nativeSpawner : null;

            if (spawner != null)
            {
                spawner.setEntityId(this.getRandomSourceMob(rand), rand);
            }

            blockpos = new BlockPos(this.getWorldX(this.sizeX - 1, this.sizeZ - 1), this.getWorldY(0), this.getWorldZ(this.sizeX - 1, this.sizeZ - 1));
            spawner = boundingBox.isInside(blockpos) && world.getBlockEntity(blockpos) instanceof SpawnerBlockEntity nativeSpawner ? nativeSpawner : null;

            if (spawner != null)
            {
                spawner.setEntityId(this.getRandomSourceMob(rand), rand);
            }
            return true;
        }
        return false;
    }

    private EntityType<?> getRandomSourceMob(RandomSource rand)
    {
        switch (rand.nextInt(6))
        {
            case 1:
                return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("moreplanets:zelius_creeper"));
            case 2:
                return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("moreplanets:zelius_skeleton"));
            case 3:
                return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("minecraft:spider"));
            case 4:
                return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("minecraft:creeper"));
            case 5:
                return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("minecraft:skeleton"));
            case 6:
                return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("minecraft:zombie"));
            case 0:
            default:
                return BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse("moreplanets:zelius_zombie"));
        }
    }
}