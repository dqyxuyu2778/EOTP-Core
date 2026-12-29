package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Places wall/attached plants on vertical surfaces. Uses only local state (no instance field for
 * plant state) so it is safe when the same feature instance is used from multiple threads (e.g. C2ME).
 */
public class WallPlantFeature extends WallScatterFeature<WallPlantFeatureConfig> {
    private static final Set<String> WARNED_MISSING_PROPERTIES = ConcurrentHashMap.newKeySet();

    public WallPlantFeature() {
        super(WallPlantFeatureConfig.CODEC);
    }

    @Override
    public boolean canGenerate(
            WallPlantFeatureConfig cfg,
            WorldGenLevel world,
            RandomSource random,
            BlockPos pos,
            Direction dir
    ) {
        return true;
    }

    @Override
    public void generate(
            WallPlantFeatureConfig cfg,
            WorldGenLevel world,
            RandomSource random,
            BlockPos pos,
            Direction dir
    ) {
        BlockState plant = cfg.getPlantState(random, pos);
        Block block = plant.getBlock();
        if (plant.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            if (!plant.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
                logMissingFacingProperty(block, pos, dir, plant, "BaseWallPlantBlock");
                return;
            }
            plant = plant.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
        } else if (plant.hasProperty(BlockStateProperties.FACING)) {
            if (!plant.hasProperty(BlockStateProperties.FACING)) {
                logMissingFacingProperty(block, pos, dir, plant, "BaseAttachedBlock");
                return;
            }
            plant = plant.setValue(BlockStateProperties.FACING, dir);
        }

        if (!plant.canSurvive(world, pos)) {
            return;
        }

        BlocksHelper.setWithoutUpdate(world, pos, plant);
    }

    private static void logMissingFacingProperty(
            Block block,
            BlockPos pos,
            Direction dir,
            BlockState plant,
            String blockType
    ) {
        String blockId = BuiltInRegistries.BLOCK.getKey(block).toString();
        String warnKey = blockType + "|" + blockId;
        if (WARNED_MISSING_PROPERTIES.add(warnKey)) {
            org.slf4j.LoggerFactory.getLogger("EOTP/Worldgen").warn(
                    "WallPlantFeature: block {} ({}) is {} but has no FACING property; samplePos={}, dir={}, state={}. This warning is logged once per block.",
                    blockId,
                    block.getClass().getName(),
                    blockType,
                    pos,
                    dir,
                    plant
            );
        }
    }
}
