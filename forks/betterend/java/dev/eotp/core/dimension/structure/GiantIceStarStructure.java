package dev.eotp.core.dimension.structure;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

public final class GiantIceStarStructure extends FeatureBaseStructure {
    static final MapCodec<GiantIceStarStructure> CODEC=simpleCodec(GiantIceStarStructure::new);
    public GiantIceStarStructure(StructureSettings settings){super(settings);}
    @Override public StructureType<?> type(){return BridgeRegistration.STAR.get();}
    @Override public java.util.Optional<GenerationStub> findGenerationPoint(GenerationContext ctx){return findVoidGenerationPoint(ctx,80);}
    @Override protected void generatePieces(StructurePiecesBuilder pieces,GenerationContext ctx){
        var rng=ctx.random();
        int x=ctx.chunkPos().getBlockX(Mth.nextInt(rng,4,12)),z=ctx.chunkPos().getBlockZ(Mth.nextInt(rng,4,12));
        var center=new BlockPos(x,Mth.nextInt(rng,32,128),z);
        pieces.addPiece(new GiantIceStarPiece(center,Mth.randomBetween(rng,20F,35F),Mth.nextInt(rng,25,40),rng.nextLong()));
    }
}
