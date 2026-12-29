package dev.eotp.core.dimension.end;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;


import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
public final class CrashedShipFeature extends Feature<NoneFeatureConfiguration> {
    private static final StructureProcessor REPLACER;
    public CrashedShipFeature() { super(NoneFeatureConfiguration.CODEC); }

    private static BlockPos getGround(WorldGenLevel level, BlockPos pos) {
        int x = pos.getX(), z = pos.getZ();
        var height = Heightmap.Types.WORLD_SURFACE_WG;
        int y = level.getHeight(height,x,z);
        for (int dx : new int[]{-2,2}) for (int dz : new int[]{-2,2}) y += level.getHeight(height,x+dx,z+dz);
        return new BlockPos(x,y/5,z);
    }
    private static boolean canSpawn(WorldGenLevel world, BlockPos pos, RandomSource random) {
        long x = pos.getX() >> 4, z = pos.getZ() >> 4;
        return x*x + z*z >= 3600 && pos.getY() > 5 && world.getBlockState(pos.below()).is(ShipErosion.END_STONES);
    }
    private static BoundingBox makeBox(BlockPos center) {
        int x = (center.getX() & ~15)-16, z = (center.getZ() & ~15)-16;
        return new BoundingBox(x,0,z,x+47,255,z+47);
    }
    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> featureConfig) {
        final RandomSource random = featureConfig.random();
        BlockPos center = featureConfig.origin();
        final WorldGenLevel world = featureConfig.level();
        center = new BlockPos(((center.getX() >> 4) << 4) | 8, 128, ((center.getZ() >> 4) << 4) | 8);
        center = getGround(world, center);
        BoundingBox bounds = makeBox(center);

        if (!canSpawn(world, center, random)) {
            return false;
        }

        StructureTemplate structure = world.getLevel().getStructureManager().getOrCreate(ResourceLocation.withDefaultNamespace("end_city/ship"));
        Rotation rotation = Rotation.getRandom(random);
        Mirror mirror = Mirror.values()[random.nextInt(3)];
        BlockPos offset = StructureTemplate.transform(
                new BlockPos(structure.getSize()),
                mirror,
                rotation,
                BlockPos.ZERO
        );
        center = center.offset(0, (int) (-net.minecraft.util.Mth.nextInt(random, structure.getSize().getY() >> 3, structure.getSize().getY() >> 2) + 0.5), 0);
        StructurePlaceSettings placementData = new StructurePlaceSettings().setRotation(rotation).setMirror(mirror);
        center = center.offset((int) (-offset.getX() * 0.5), 0, (int) (-offset.getZ() * 0.5));

        BoundingBox structB = structure.getBoundingBox(placementData, center);
        bounds = new BoundingBox(Math.max(bounds.minX(), structB.minX()), Math.max(bounds.minY(), structB.minY()), Math.max(bounds.minZ(), structB.minZ()), Math.min(bounds.maxX(), structB.maxX()), Math.min(bounds.maxY(), structB.maxY()), Math.min(bounds.maxZ(), structB.maxZ()));

        addStructureData(placementData);
        structure.placeInWorld(world, center, center, placementData.setBoundingBox(bounds), random, 2);

        ShipErosion.erodeIntense(world, bounds, random);
        // Update exposed vegetation and supports inside the same write bounds as the ruin.
        for (BlockPos pos : BlockPos.betweenClosed(bounds.minX(), bounds.minY(), bounds.minZ(),
                bounds.maxX(), bounds.maxY(), bounds.maxZ())) {
            BlockState state = world.getBlockState(pos);
            if (!state.isAir() && !state.canSurvive(world, pos)) {
                world.setBlock(pos, state.getFluidState().createLegacyBlock(), 2);
            }
        }
        return true;
    }

    private void addStructureData(StructurePlaceSettings data) {
        data.addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR).addProcessor(REPLACER).setIgnoreEntities(true);
    }

    static {
        REPLACER = new StructureProcessor() {
            @Override
            public StructureBlockInfo processBlock(
                    LevelReader worldView,
                    BlockPos pos,
                    BlockPos blockPos,
                    StructureBlockInfo structureBlockInfo,
                    StructureBlockInfo structureBlockInfo2,
                    StructurePlaceSettings structurePlacementData
            ) {
                BlockState state = structureBlockInfo2.state();
                if (state.is(Blocks.SPAWNER) || state.getSoundType() == SoundType.WOOL) {
                    return new StructureBlockInfo(structureBlockInfo2.pos(), Blocks.AIR.defaultBlockState(), null);
                }
                return structureBlockInfo2;
            }

            @Override
            protected StructureProcessorType<?> getType() {
                return StructureProcessorType.NOP;
            }
        };
    }
}
