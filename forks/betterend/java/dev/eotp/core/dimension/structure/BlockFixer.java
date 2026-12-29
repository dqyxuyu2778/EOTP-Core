package dev.eotp.core.dimension.structure;
import dev.eotp.core.dimension.ForkContent;


import net.minecraft.core.BlockPos;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import com.google.common.collect.Sets;

import java.util.Set;
import java.util.stream.IntStream;

final class BlockFixer {
    private static boolean tagged(BlockState state, String suffix) {
        var id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock());
        return ForkContent.owns(id)
                && id.getPath().startsWith("betterend/") && id.getPath().contains(suffix);
    }
    private static int down(LevelAccessor level, BlockPos start, int limit) {
        int distance=0;
        while (distance<limit && level.getBlockState(start.below(distance+1)).canBeReplaced()) distance++;
        return distance;
    }

    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();

    public static void fixBlocks(LevelAccessor level, BlockPos start, BlockPos end) {
        fixBlocks(level, start, end, null);
    }

    public static void fixBlocks(LevelAccessor level, BlockPos start, BlockPos end, BoundingBox writeBounds) {
        final ResourceLocation dimKey = level.dimensionType().effectsLocation();
        if ("world_blender".equals(dimKey.getNamespace())) {
            return;
        }
        final Set<BlockPos> doubleCheck = Sets.newConcurrentHashSet();
        final int dx = end.getX() - start.getX() + 1;
        final int dz = end.getZ() - start.getZ() + 1;
        final int count = dx * dz;
        final int minY = Math.max(start.getY(), level.getMinBuildHeight());
        final int maxY = Math.min(end.getY(), level.getMaxBuildHeight() - 1);
        IntStream.range(0, count).forEach(index -> {
            MutableBlockPos POS = new MutableBlockPos();
            POS.setX((index % dx) + start.getX());
            POS.setZ((index / dx) + start.getZ());
            BlockState state;
            for (int y = minY; y <= maxY; y++) {
                POS.setY(y);
                state = level.getBlockState(POS);

                if (tagged(state, "_fur")) {
                    doubleCheck.add(POS.immutable());
                }
                // Liquids
                else if (!state.getFluidState().isEmpty()) {
                    if (!state.canSurvive(level, POS)) {
                        setWithoutUpdate(level, POS, WATER);
                        POS.setY(POS.getY() - 1);
                        state = level.getBlockState(POS);
                        while (!state.canSurvive(level, POS)) {
                            state = state.getFluidState().isEmpty() ? AIR : WATER;
                            setWithoutUpdate(level, POS, state);
                            POS.setY(POS.getY() - 1);
                            state = level.getBlockState(POS);
                        }
                    }
                    POS.setY(y - 1);
                    if (level.isEmptyBlock(POS)) {
                        POS.setY(y);
                        while (!level.getFluidState(POS).isEmpty()) {
                            setWithoutUpdate(level, POS, AIR);
                            POS.setY(POS.getY() + 1);
                        }
                        continue;
                    }
                    for (Direction dir : BlocksHelper.HORIZONTAL) {
                        if (level.isEmptyBlock(POS.relative(dir))) {
                            try {
                                level.scheduleTick(POS, state.getFluidState().getType(), 0);
                            } catch (Exception e) {
                            }
                            break;
                        }
                    }
                } else if (state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/smaragdant_crystal"))) || state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/budding_smaragdant_crystal")))) {
                    POS.setY(POS.getY() - 1);
                    if (level.isEmptyBlock(POS)) {
                        POS.setY(POS.getY() + 1);
                        while (state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/smaragdant_crystal"))) || state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/budding_smaragdant_crystal")))) {
                            setWithoutUpdate(level, POS, AIR);
                            POS.setY(POS.getY() + 1);
                            state = level.getBlockState(POS);
                        }
                    }
                } else if (tagged(state, "stalactite")) {
                    if (!state.canSurvive(level, POS)) {
                        if (tagged(level.getBlockState(POS.above()), "stalactite")) {
                            while (tagged(state, "stalactite")) {
                                setWithoutUpdate(level, POS, AIR);
                                POS.setY(POS.getY() + 1);
                                state = level.getBlockState(POS);
                            }
                        } else {
                            while (tagged(state, "stalactite")) {
                                setWithoutUpdate(level, POS, AIR);
                                POS.setY(POS.getY() - 1);
                                state = level.getBlockState(POS);
                            }
                        }
                    }
                } else if (state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/cave_pumpkin")))) {
                    if (!level.getBlockState(POS.above()).is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/cave_pumpkin_seed")))) {
                        setWithoutUpdate(level, POS, AIR);
                    }
                } else if (!state.canSurvive(level, POS)) {
                    // Chorus
                    if (state.is(Blocks.CHORUS_PLANT)) {
                        Set<BlockPos> ends = Sets.newHashSet();
                        Set<BlockPos> add = Sets.newHashSet();
                        ends.add(POS.immutable());

                        for (int i = 0; i < 64 && !ends.isEmpty(); i++) {
                            ends.forEach((pos) -> {
                                if (writeBounds != null && !writeBounds.isInside(pos)) {
                                    return;
                                }
                                setWithoutUpdate(level, pos, AIR);
                                for (Direction dir : BlocksHelper.HORIZONTAL) {
                                    BlockPos p = pos.relative(dir);
                                    if (writeBounds != null && !writeBounds.isInside(p)) {
                                        continue;
                                    }
                                    BlockState st = level.getBlockState(p);
                                    if ((st.is(Blocks.CHORUS_PLANT) || st.is(Blocks.CHORUS_FLOWER)) && !st.canSurvive(
                                            level,
                                            p
                                    )) {
                                        add.add(p);
                                    }
                                }
                                BlockPos p = pos.above();
                                if (writeBounds != null && !writeBounds.isInside(p)) {
                                    return;
                                }
                                BlockState st = level.getBlockState(p);
                                if ((st.is(Blocks.CHORUS_PLANT) || st.is(Blocks.CHORUS_FLOWER)) && !st.canSurvive(
                                        level,
                                        p
                                )) {
                                    add.add(p);
                                }
                            });
                            ends.clear();
                            ends.addAll(add);
                            add.clear();
                        }
                    }
                    // Vines
                    else if (tagged(state, "_vine")) {
                        while (tagged(level.getBlockState(POS), "_vine")) {
                            setWithoutUpdate(level, POS, AIR);
                            POS.setY(POS.getY() - 1);
                        }
                    }
                    // Falling blocks
                    else if (state.getBlock() instanceof FallingBlock) {
                        BlockState falling = state;

                        POS.setY(POS.getY() - 1);
                        state = level.getBlockState(POS);

                        int ray = down(level, POS.immutable(), 64);
                        if (ray > 32) {
                            setWithoutUpdate(level, POS, Blocks.END_STONE.defaultBlockState());
                            if (level.getRandom().nextBoolean()) {
                                POS.setY(POS.getY() - 1);
                                state = level.getBlockState(POS);
                                setWithoutUpdate(level, POS, Blocks.END_STONE.defaultBlockState());
                            }
                        } else {
                            POS.setY(y);
                            BlockState replacement = AIR;
                            for (Direction dir : BlocksHelper.HORIZONTAL) {
                                state = level.getBlockState(POS.relative(dir));
                                if (!state.getFluidState().isEmpty()) {
                                    replacement = state;
                                    break;
                                }
                            }
                            setWithoutUpdate(level, POS, replacement);
                            POS.setY(y - ray);
                            setWithoutUpdate(level, POS, falling);
                        }
                    }
                    // Blocks without support
                    else {
                        // Blue Vine
                        if (tagged(state, "/blue_vine")) {
                            while (state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine"))) || state.is(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine_lantern"))) || state.is(
                                    net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/blue_vine_fur")))) {
                                setWithoutUpdate(level, POS, AIR);
                                POS.setY(POS.getY() + 1);
                                state = level.getBlockState(POS);
                            }
                        }
                        // Double plants
                        if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.DOUBLE_BLOCK_HALF)) {
                            setWithoutUpdate(level, POS, AIR);
                            POS.setY(POS.getY() + 1);
                            setWithoutUpdate(level, POS, AIR);
                        }
                        // Other blocks
                        else {
                            setWithoutUpdate(level, POS, getAirOrFluid(state));
                        }
                    }
                }
            }
        });

        doubleCheck.forEach((pos) -> {
            if (!level.getBlockState(pos).canSurvive(level, pos)) {
                setWithoutUpdate(level, pos, AIR);
            }
        });
    }

    private static BlockState getAirOrFluid(BlockState state) {
        return state.getFluidState().isEmpty() ? AIR : state.getFluidState().createLegacyBlock();
    }

    private static void setWithoutUpdate(LevelAccessor world, BlockPos pos, BlockState state) {
        synchronized (world) {
            BlocksHelper.setWithoutUpdate(world, pos, state);
        }
    }
}
