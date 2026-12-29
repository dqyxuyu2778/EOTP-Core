package dev.eotp.core.compat.aurora;

import aztech.modern_industrialization.machines.blockentities.multiblocks.DistillationTowerBlockEntity;
import aztech.modern_industrialization.machines.components.IsActiveComponent;
import blusunrize.immersiveengineering.api.multiblocks.blocks.registry.MultiblockBlockEntityMaster;
import dev.eotp.core.EOTPCore;
import flaxbeard.immersivepetroleum.common.blocks.multiblocks.logic.distillation_tower.DistillationTowerLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;

public final class DistillationTowers {
    private static volatile java.util.function.Predicate<BlockEntity> addon = entity -> false;

    public static void bindTower(java.util.function.Predicate<BlockEntity> detector) {
        addon = java.util.Objects.requireNonNull(detector);
    }

    private static final TagKey<Block> CONTROLLERS = TagKey.create(Registries.BLOCK,
        EOTPCore.id("distillation_tower_controllers"));
    private static final boolean MODERN = ModList.get().isLoaded("modern_industrialization");
    private static final boolean PETROLEUM = ModList.get().isLoaded("immersivepetroleum");

    static boolean runningNear(ServerLevel level, BlockPos origin) {
        return NearbyProduction.any(level, origin, entity -> entity.getBlockState().is(CONTROLLERS) && running(entity));
    }

    private static boolean running(BlockEntity entity) {
        if (addon.test(entity)) return true;
        return (MODERN && Modern.running(entity)) || (PETROLEUM && Petroleum.running(entity));
    }

    // Keep optional classes out of the main detector's bytecode. Both checks are read-only.
    private static final class Modern {
        static boolean running(BlockEntity entity) {
            // On the server this is the unfiltered result of CrafterComponent.tickRecipe().
            // An unfinished recipe can remain present while paused or out of power.
            if (!(entity instanceof DistillationTowerBlockEntity tower) || !tower.isShapeValid()) return false;
            var activity = tower.components.getNullable(IsActiveComponent.class);
            return activity != null && activity.isActive;
        }
    }

    private static final class Petroleum {
        static boolean running(BlockEntity entity) {
            // IP sets wasActive only when processor.tickServer actually advances a process.
            // Only the master owns the queue. Never resolve a dummy across a chunk border.
            return entity instanceof MultiblockBlockEntityMaster<?> master
                    && master.getHelper().getState() instanceof DistillationTowerLogic.State state
                    && state.wasActive;
        }
    }

    private DistillationTowers() {}
}
