package dev.eotp.core.dimension.ecology.terrain;
import dev.eotp.core.dimension.ecology.*;

import dev.eotp.core.dimension.ecology.sdf.SDF;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFDisplacement;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFRotation;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFSubtraction;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFTranslate;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFCappedCone;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFFlatland;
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

public class ObsidianPillarBasementFeature extends DefaultFeature {
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final RandomSource random = featureConfig.random();
        BlockPos pos = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        pos = getPosOnSurface(
                world,
                new BlockPos(pos.getX() + random.nextInt(16), pos.getY(), pos.getZ() + random.nextInt(16))
        );
        if (!world.getBlockState(pos.below(5)).is(BlocksHelper.END_STONES)) {
            return false;
        }

        float height = MHelper.randRange(10F, 35F, random);
        float radius = MHelper.randRange(2F, 5F, random);
        SDF pillar = new SDFCappedCone().setRadius1(radius)
                                        .setRadius2(radius)
                                        .setHeight(height * 0.5F)
                                        .setBlock(Blocks.OBSIDIAN);
        pillar = new SDFTranslate().setTranslate(0, height * 0.5F - 3, 0).setSource(pillar);
        SDF cut = new SDFFlatland().setBlock(Blocks.OBSIDIAN);
        OpenSimplexNoise noise = new OpenSimplexNoise(random.nextLong());
        cut = new SDFDisplacement().setFunction((vec) -> {
            return (float) (noise.eval(vec.x() * 0.2, vec.z() * 0.2) * 3);
        }).setSource(cut);
        Vector3f vec = BlocksHelper.randomHorizontal(random);
        float angle = random.nextFloat() * 0.5F + (float) Math.PI;
        cut = new SDFRotation().setRotation(vec, angle).setSource(cut);
        cut = new SDFTranslate().setTranslate(0, height * 0.7F - 3, 0).setSource(cut);
        pillar = new SDFSubtraction().setSourceA(pillar).setSourceB(cut);
        vec = BlocksHelper.randomHorizontal(random);
        angle = random.nextFloat() * 0.2F;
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
