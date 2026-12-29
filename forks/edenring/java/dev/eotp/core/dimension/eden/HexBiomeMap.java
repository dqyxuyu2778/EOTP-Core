package dev.eotp.core.dimension.eden;
import java.util.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
// Adapted from the MIT-licensed WorldWeaver hex map for the Eden biome lists.
final class HexBiomeMap {
    private static final float RAD_INNER = (float)Math.sqrt(3.0) * 0.5f;
    private static final float COEF = 0.25f * (float)Math.sqrt(3.0);
    private static final float COEF_HALF = COEF * 0.5f;
    private static final float SIN = (float)Math.sin(0.4);
    private static final float COS = (float)Math.cos(0.4);
    private final Map<ChunkPos, HexBiomeChunk> chunks = new java.util.concurrent.ConcurrentHashMap<>();
    private final int count;
    private final OpenSimplexNoise[] noises = new OpenSimplexNoise[2];
    private final byte noiseIterations;
    private final float scale;
    private final int seed;

    public HexBiomeMap(long seed, int size, int count) {
        this.count = count;
        this.scale = HexBiomeChunk.scaleMap(size);
        Random random = new Random(seed);
        this.noises[0] = new OpenSimplexNoise((long)random.nextInt());
        this.noises[1] = new OpenSimplexNoise((long)random.nextInt());
        this.noiseIterations = (byte)Math.min(Math.ceil(Math.log(this.scale) / Math.log(2.0)), 5.0);
        this.seed = random.nextInt();
    }

    public void clearCache() {
        if (this.chunks.size() > 127) {
            this.chunks.clear();
        }
    }

    private HexBiomeChunk getChunk(int cx, int cz) {
        clearCache();
        ChunkPos pos = new ChunkPos(cx, cz);
        HexBiomeChunk chunk = this.chunks.get(pos);
        if (chunk == null) {
            WorldgenRandom random = new WorldgenRandom(RandomSource.create((long)MHelper.getSeed((int)this.seed, (int)cx, (int)cz)));
            chunk = new HexBiomeChunk(random, this.count);
            this.chunks.put(pos, chunk);
        }
        return chunk;
    }

    int biome(double x, double z) {
        boolean offset;
        double px = x / (double)this.scale * (double)RAD_INNER;
        double pz = z / (double)this.scale;
        double dx = this.rotateX(px, pz);
        double dz = this.rotateZ(px, pz);
        px = dx;
        pz = dz;
        dx = this.getNoise(px, pz, (byte)0) * (double)0.2f;
        dz = this.getNoise(pz, px, (byte)1) * (double)0.2f;
        px += dx;
        int cellZ = (int)Math.floor(pz += dz);
        boolean bl = offset = (cellZ & 1) == 1;
        if (offset) {
            px += 0.5;
        }
        int cellX = (int)Math.floor(px);
        float pointX = (float)(px - (double)cellX - 0.5);
        float pointZ = (float)(pz - (double)cellZ - 0.5);
        if (Math.abs(pointZ) < 0.3333f) {
            return this.getChunkBiome(cellX, cellZ);
        }
        if (this.insideHexagon(pointZ * RAD_INNER, pointX)) {
            return this.getChunkBiome(cellX, cellZ);
        }
        cellX = pointX < 0.0f ? (offset ? cellX - 1 : cellX) : (offset ? cellX : cellX + 1);
        cellZ = pointZ < 0.0f ? cellZ - 1 : cellZ + 1;
        return this.getChunkBiome(cellX, cellZ);
    }

    private int getChunkBiome(int x, int z) {
        int cx = HexBiomeChunk.scaleCoordinate(x);
        int cz = HexBiomeChunk.scaleCoordinate(z);
        if ((z >> 2 & 1) == 0 && HexBiomeChunk.isBorder(x)) {
            x = 0;
            ++cx;
        } else if ((x >> 2 & 1) == 0 && HexBiomeChunk.isBorder(z)) {
            z = 0;
            ++cz;
        }
        return this.getChunk(cx, cz).getBiome(x, z);
    }

    private boolean insideHexagon(float x, float z) {
        double dx = Math.abs(x) / 1.1555f;
        double dy = Math.abs(z) / 1.1555f;
        return dy <= (double)COEF && (double)COEF * dx + 0.25 * dy <= (double)COEF_HALF;
    }

    private double getNoise(double x, double z, byte state) {
        double result = 0.0;
        for (byte i = 1; i <= this.noiseIterations; i = (byte)(i + 1)) {
            OpenSimplexNoise noise = this.noises[state];
            state = (byte)(state + 1 & 1);
            result += noise.eval(x * (double)i, z * (double)i) / (double)i;
        }
        return result;
    }

    private double rotateX(double x, double z) {
        return x * (double)COS - z * (double)SIN;
    }

    private double rotateZ(double x, double z) {
        return x * (double)SIN + z * (double)COS;
    }

}
