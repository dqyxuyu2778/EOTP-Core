package dev.eotp.core.dimension.structure;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import dev.eotp.core.dimension.eden.EndIslandShape;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

public final class FlowerIslandStructure extends FeatureBaseStructure {
    static final MapCodec<FlowerIslandStructure> CODEC=simpleCodec(FlowerIslandStructure::new);
    public FlowerIslandStructure(StructureSettings settings){super(settings);}
    @Override public StructureType<?> type(){return BridgeRegistration.ISLAND.get();}
    @Override public java.util.Optional<GenerationStub> findGenerationPoint(GenerationContext ctx){return findVoidGenerationPoint(ctx,58);}
    @Override protected void generatePieces(StructurePiecesBuilder pieces, GenerationContext ctx) {
        var random = ctx.random();
        if (random.nextFloat() < 0.25F) return;
        int x = ctx.chunkPos().getBlockX(random.nextIntBetweenInclusive(6, 10));
        int z = ctx.chunkPos().getBlockZ(random.nextIntBetweenInclusive(6, 10));
        var center = new BlockPos(x, random.nextIntBetweenInclusive(48, 68), z);
        var geometry = EndIslandShape.drawGeometry(random, true);
        if (!overlapsNativeLand(ctx, x, z, Math.round(geometry.radius())))
            pieces.addPiece(new FlowerIslandPiece(center, geometry, random.nextInt()));
    }
    private static boolean overlapsNativeLand(GenerationContext context, int blockX, int blockZ, int r) {
        final ChunkGenerator generator = context.chunkGenerator();
        final int minBuildHeight = context.heightAccessor().getMinBuildHeight();
        final int[][] probes = {{0, 0}, {r, 0}, {-r, 0}, {0, r}, {0, -r}};
        for (int[] p : probes) {
            final int surfaceY = generator.getBaseHeight(
                    blockX + p[0],
                    blockZ + p[1],
                    Heightmap.Types.WORLD_SURFACE_WG,
                    context.heightAccessor(),
                    context.randomState()
            );
            if (surfaceY > minBuildHeight) {
                return true;
            }
        }
        return false;
    }

}
