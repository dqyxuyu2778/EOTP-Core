package dev.eotp.core.dimension.eden;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/** The original two offset density grids and cave pass, confined to this generator. */
public final class EdenIslandGenerator extends NoiseBasedChunkGenerator {
    public static final MapCodec<EdenIslandGenerator> ISLAND_CODEC = RecordCodecBuilder.mapCodec(instance ->
        instance.group(BiomeSource.CODEC.fieldOf("biome_source").forGetter(EdenIslandGenerator::getBiomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(EdenIslandGenerator::generatorSettings))
            .apply(instance, EdenIslandGenerator::new));

    private volatile ThreadLocal<TerrainGenerator> terrain;
    private volatile CaveGenerator caves;

    public EdenIslandGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings) {
        super(biomes, settings);
    }

    @Override
    protected MapCodec<EdenIslandGenerator> codec() {
        return ISLAND_CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        if (getBiomeSource() instanceof EdenBiomeSource eden) eden.setSeed(seed);
        terrain = ThreadLocal.withInitial(() -> new TerrainGenerator(seed));
        caves = new CaveGenerator(seed);
        return super.createState(sets, random, seed);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random,
            StructureManager structures, ChunkAccess chunk) {
        var local = terrain;
        var carver = caves;
        return CompletableFuture.supplyAsync(() -> {
            TerrainGenerator generator = local.get();
            InterpolationCell grid = TerrainFiller.fill(chunk, generator);
            carver.carve(chunk, grid, generator);
            return chunk;
        }, Util.backgroundExecutor());
    }
}
