package dev.eotp.core.dimension.ecology.terrain;
import dev.eotp.core.dimension.ecology.*;

import dev.eotp.core.dimension.ecology.sdf.SDF;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFRotation;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFHexPrism;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import org.joml.Vector3f;

public class BigAuroraCrystalFeature extends DefaultFeature {
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final RandomSource random = featureConfig.random();
        BlockPos pos = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        int maxY = pos.getY() + BlocksHelper.upRay(world, pos, 16);
        int minY = pos.getY() - BlocksHelper.downRay(world, pos, 16);

        if (maxY - minY < 10) {
            return false;
        }

        int y = MHelper.randRange(minY, maxY, random);
        pos = new BlockPos(pos.getX(), y, pos.getZ());
        int height = MHelper.randRange(5, 25, random);
        SDF prism = new SDFHexPrism().setHeight(height)
                                     .setRadius(MHelper.randRange(1.7F, 3F, random))
                                     .setBlock(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/aurora_crystal")));
        Vector3f vec = BlocksHelper.randomHorizontal(random);
        prism = new SDFRotation().setRotation(vec, random.nextFloat()).setSource(prism);
        prism.setReplaceFunction((bState) -> {
            return bState.is(BlocksHelper.END_STONES)
                    || BlocksHelper.replaceableOrPlant(bState)
                    || bState.is(net.minecraft.tags.BlockTags.LEAVES);
        });
        prism.fillRecursive(world, pos);
        BlocksHelper.setWithoutUpdate(world, pos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/aurora_crystal")));

        return true;
    }
}
