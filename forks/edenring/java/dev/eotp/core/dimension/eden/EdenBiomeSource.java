package dev.eotp.core.dimension.eden;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.*;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.*;

public final class EdenBiomeSource extends BiomeSource {
    public static final MapCodec<EdenBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Biome.CODEC.listOf(1, 256).fieldOf("land").forGetter(s -> s.land),
        Biome.CODEC.listOf(1, 256).fieldOf("void").forGetter(s -> s.ocean),
        Biome.CODEC.listOf(1, 256).fieldOf("cave").forGetter(s -> s.caves)
    ).apply(i, EdenBiomeSource::new));
    private final List<Holder<Biome>> land, ocean, caves;
    private volatile Maps maps;
    private record Maps(HexBiomeMap land, HexBiomeMap ocean, HexBiomeMap cave, ThreadLocal<Cell> cells) {}
    private static final class Cell {
        final TerrainGenerator terrain;
        ChunkPos chunk;
        InterpolationCell grid;
        Cell(long seed) {terrain = new TerrainGenerator(seed);}
        InterpolationCell at(int x, int z) {
            var next = new ChunkPos(x >> 4, z >> 4);
            if (!next.equals(chunk)) {
                chunk = next;
                grid = new InterpolationCell(terrain, 3, 33, 8, 8, new BlockPos(chunk.getMinBlockX(), 0, chunk.getMinBlockZ()));
            }
            return grid;
        }
    }
    public EdenBiomeSource(List<Holder<Biome>> land, List<Holder<Biome>> ocean, List<Holder<Biome>> caves) {
        this.land = List.copyOf(land); this.ocean = List.copyOf(ocean); this.caves = List.copyOf(caves);
        setSeed(0);
    }
    void setSeed(long seed) {
        maps = new Maps(new HexBiomeMap(seed,256,land.size()), new HexBiomeMap(seed,256,ocean.size()),
            new HexBiomeMap(seed,128,caves.size()), ThreadLocal.withInitial(() -> new Cell(seed)));
    }
    @Override protected MapCodec<EdenBiomeSource> codec() {return CODEC;}
    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() {return Stream.of(land,ocean,caves).flatMap(List::stream);}
    @Override public Holder<Biome> getNoiseBiome(int x,int y,int z,Climate.Sampler sampler) {
        int px = (x << 2) | 2, py = (y << 2) | 2, pz = (z << 2) | 2;
        var current = maps;
        var cell = current.cells.get().at(px,pz);
        var pos = new MutableBlockPos(px,0,pz);
        if (!isLand(cell,pos)) return ocean.get(current.ocean.biome(px,pz));
        if (isCave(cell,pos.setY(py))) return caves.get(current.cave.biome(px,pz));
        return land.get(current.land.biome(px,pz));
    }
	private boolean isLand(InterpolationCell cell, MutableBlockPos pos) {
		for (short py = 0; py < 256; py += 8) {
			if (cell.get(pos.setY(py), false) > -0.05F) {
				return true;
			}
		}
		return false;
	}

	private boolean isCave(InterpolationCell cell, MutableBlockPos pos) {
		if (pos.getY() < 8 || pos.getY() > 240) return false;
		boolean v1 = cell.get(pos, false) > 0.0F;
		boolean v2 = cell.get(pos.setY(pos.getY() + 12), false) > 0.0F;
		boolean v3 = cell.get(pos.setY(pos.getY() - 16), false) > 0.0F;
		return v1 && v2 && v3;
	}

}
