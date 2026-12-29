package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;


import dev.eotp.core.dimension.ecology.sdf.SDF;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFDisplacement;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFScale3D;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFSubtraction;
import dev.eotp.core.dimension.ecology.sdf.operator.SDFTranslate;
import dev.eotp.core.dimension.ecology.sdf.primitive.SDFSphere;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.eden.OpenSimplexNoise;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

import com.google.common.collect.Lists;

import java.util.List;
import java.util.function.Function;

public class TenaneaBushFeature extends DefaultFeature {
    private static final Function<BlockState, Boolean> REPLACE;
    private static final Direction[] DIRECTIONS = Direction.values();

    public TenaneaBushFeature() {
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final RandomSource random = featureConfig.random();
        final BlockPos pos = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        if (!world.getBlockState(pos.below()).is(BlocksHelper.END_STONES)) return false;
        // Don't grow a bush whose base sits in water (e.g. on the lake floor).
        if (!world.getFluidState(pos).isEmpty()) return false;

        float radius = MHelper.randRange(1.8F, 3.5F, random);
        OpenSimplexNoise noise = new OpenSimplexNoise(random.nextInt());
        BlockState leaves = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/tenanea_leaves")).defaultBlockState();
        SDF sphere = new SDFSphere().setRadius(radius).setBlock(leaves);
        sphere = new SDFScale3D().setScale(1, 0.75F, 1).setSource(sphere);
        sphere = new SDFDisplacement().setFunction((vec) -> (float) noise.eval(
                vec.x() * 0.2,
                vec.y() * 0.2,
                vec.z() * 0.2
        ) * 3).setSource(sphere);
        sphere = new SDFDisplacement().setFunction((vec) -> MHelper.randRange(-2F, 2F, random)).setSource(sphere);
        sphere = new SDFSubtraction().setSourceA(sphere)
                                     .setSourceB(new SDFTranslate().setTranslate(0, -radius, 0).setSource(sphere));
        sphere.setReplaceFunction(REPLACE);
        final Direction[] directions = DIRECTIONS.clone();
        List<BlockPos> support = Lists.newArrayList();
        sphere.addPostProcess((info) -> {
            if (info.getState().getBlock() instanceof LeavesBlock) {
                int distance = info.getPos().distManhattan(pos);
                if (distance < 7) {
                    if (random.nextInt(4) == 0 && info.getStateDown().isAir()) {
                        BlockPos d = info.getPos().below();
                        support.add(d);
                    }

                    MHelper.shuffle(directions, random);
                    for (Direction d : directions) {
                        if (info.getState(d).isAir()) {
                            info.setBlockPos(
                                    info.getPos().relative(d),
                                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/tenanea_outer_leaves")).defaultBlockState().setValue(BlockStateProperties.FACING, d)
                            );
                        }
                    }

                    return info.getState().setValue(LeavesBlock.DISTANCE, distance);
                } else {
                    return AIR;
                }
            }
            return info.getState();
        });
        sphere.fillRecursive(world, pos);
        BlockState stem = CanopyBlocks.TENANEA.getBark().defaultBlockState();
        BlocksHelper.setWithoutUpdate(world, pos, stem);
        for (Direction d : Direction.values()) {
            BlockPos p = pos.relative(d);
            if (world.isEmptyBlock(p)) {
                BlocksHelper.setWithoutUpdate(world, p, leaves.setValue(LeavesBlock.DISTANCE, 1));
            }
        }

        MutableBlockPos mut = new MutableBlockPos();
        BlockState top = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/tenanea_flowers")).defaultBlockState()
                                                  .setValue(BlocksHelper.SHAPE, "top");
        BlockState middle = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/tenanea_flowers")).defaultBlockState()
                                                     .setValue(BlocksHelper.SHAPE, "middle");
        BlockState bottom = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/tenanea_flowers")).defaultBlockState()
                                                     .setValue(BlocksHelper.SHAPE, "bottom");
        support.forEach((bpos) -> {
            BlockState state = world.getBlockState(bpos);
            if (state.isAir() || state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/tenanea_outer_leaves")))) {
                int count = MHelper.randRange(3, 8, random);
                mut.set(bpos);
                if (world.getBlockState(mut.above()).is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/tenanea_leaves")))) {
                    BlocksHelper.setWithoutUpdate(world, mut, top);
                    for (int i = 1; i < count; i++) {
                        mut.setY(mut.getY() - 1);
                        if (world.isEmptyBlock(mut.below())) {
                            BlocksHelper.setWithoutUpdate(world, mut, middle);
                        } else {
                            break;
                        }
                    }
                    BlocksHelper.setWithoutUpdate(world, mut, bottom);
                }
            }
        });

        // Waterlog leaves/outer-leaves the bush placed into a lake (bushes decorate after the lake carves).
        EndTreeHelper.waterlogSubmerged(world, pos, 12);
        return true;
    }

    static {
        REPLACE = BlocksHelper::replaceableOrPlant;
    }
}
