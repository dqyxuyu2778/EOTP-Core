package dev.eotp.core.dimension.ecology.terrain;
import dev.eotp.core.dimension.ecology.*;

import dev.eotp.core.dimension.ecology.sdf.SDF;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFDisplacement;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFRotation;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFTranslate;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFCappedCone;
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

import org.joml.Vector3f;

public class FallenPillarFeature extends DefaultFeature {
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final RandomSource random = featureConfig.random();
        BlockPos pos = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        pos = getPosOnSurface(
                world,
                new BlockPos(pos.getX() + random.nextInt(16), pos.getY(), pos.getZ() + random.nextInt(16))
        );
        if (!world.getBlockState(pos.below(5)).is(BlocksHelper.END_STONES)
                || !world.getBlockState(pos).isAir()) {
            return false;
        }

        float height = MHelper.randRange(20F, 40F, random);
        float radius = MHelper.randRange(2F, 4F, random);
        SDF pillar = new SDFCappedCone().setRadius1(radius)
                                        .setRadius2(radius)
                                        .setHeight(height * 0.5F)
                                        .setBlock(Blocks.OBSIDIAN);
        pillar = new SDFTranslate().setTranslate(0, radius * 0.5F - 2, 0).setSource(pillar);
        OpenSimplexNoise noise = new OpenSimplexNoise(random.nextLong());
        pillar = new SDFDisplacement().setFunction((vec) -> {
            return (float) (noise.eval(vec.x() * 0.3, vec.y() * 0.3, vec.z() * 0.3) * 0.5F);
        }).setSource(pillar);
        Vector3f vec = BlocksHelper.randomHorizontal(random);
        float angle = (float) random.nextGaussian() * 0.05F + (float) Math.PI;
        pillar = new SDFRotation().setRotation(vec, angle).setSource(pillar);

        BlockState mossy = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/mossy_obsidian")).defaultBlockState();
        pillar.addPostProcess((info) -> {
            if (info.getStateUp().isAir() && random.nextFloat() > 0.1F) {
                return mossy;
            }
            return info.getState();
        }).setReplaceFunction((state) -> {
            return state.is(BlocksHelper.END_STONES) || BlocksHelper.replaceableOrPlant(state);
        }).fillRecursive(world, pos);

        return true;
    }
}
