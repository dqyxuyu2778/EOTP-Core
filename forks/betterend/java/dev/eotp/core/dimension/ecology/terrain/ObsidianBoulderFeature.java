package dev.eotp.core.dimension.ecology.terrain;
import dev.eotp.core.dimension.ecology.*;

import dev.eotp.core.dimension.ecology.sdf.SDF;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFDisplacement;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFScale3D;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFSphere;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.eden.OpenSimplexNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;


public class ObsidianBoulderFeature extends DefaultFeature {
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final RandomSource random = featureConfig.random();
        BlockPos pos = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        pos = getPosOnSurface(
                world,
                new BlockPos(pos.getX() + random.nextInt(16), pos.getY(), pos.getZ() + random.nextInt(16))
        );
        if (!world.getBlockState(pos.below()).is(BlocksHelper.END_STONES)) {
            return false;
        }

        int count = MHelper.randRange(1, 5, random);
        for (int i = 0; i < count; i++) {
            BlockPos p = getPosOnSurface(
                    world,
                    new BlockPos(pos.getX() + random.nextInt(16) - 8, pos.getY(), pos.getZ() + random.nextInt(16) - 8)
            );
            makeBoulder(world, p, random);
        }

        return true;
    }

    private void makeBoulder(WorldGenLevel world, BlockPos pos, RandomSource random) {
        if (!world.getBlockState(pos.below()).is(BlocksHelper.END_STONES)) {
            return;
        }

        float radius = MHelper.randRange(1F, 5F, random);
        SDF sphere = new SDFSphere().setRadius(radius).setBlock(Blocks.OBSIDIAN);
        float sx = MHelper.randRange(0.7F, 1.3F, random);
        float sy = MHelper.randRange(0.7F, 1.3F, random);
        float sz = MHelper.randRange(0.7F, 1.3F, random);
        sphere = new SDFScale3D().setScale(sx, sy, sz).setSource(sphere);
        OpenSimplexNoise noise = new OpenSimplexNoise(random.nextLong());
        sphere = new SDFDisplacement().setFunction((vec) -> {
            return (float) (noise.eval(vec.x() * 0.2, vec.y() * 0.2, vec.z() * 0.2) * 1.5F);
        }).setSource(sphere);

        BlockState mossy = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/mossy_obsidian")).defaultBlockState();
        sphere.addPostProcess((info) -> {
            if (info.getStateUp().isAir() && random.nextFloat() > 0.1F) {
                return mossy;
            }
            return info.getState();
        }).setReplaceFunction((state) -> {
            return state.is(BlocksHelper.END_STONES) || BlocksHelper.replaceableOrPlant(state);
        }).fillRecursive(world, pos);
    }
}
