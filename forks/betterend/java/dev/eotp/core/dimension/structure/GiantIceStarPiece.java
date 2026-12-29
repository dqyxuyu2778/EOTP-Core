package dev.eotp.core.dimension.structure;
import dev.eotp.core.dimension.end.IceStar;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

final class GiantIceStarPiece extends BasePiece {
    private BlockPos center;
    private float size;
    private int count;
    private long seed;
    GiantIceStarPiece(BlockPos center,float size,int count,long seed) {
        super(BridgeRegistration.STAR_PIECE.get(),0,bounds(center,size));
        this.center=center;this.size=size;this.count=count;this.seed=seed;
    }
    private static BoundingBox bounds(BlockPos center,float size) {
        int r=net.minecraft.util.Mth.ceil(size*2+1);
        return BoundingBox.fromCorners(center.offset(-r,-r,-r),center.offset(r,r,r));
    }
    GiantIceStarPiece(StructurePieceSerializationContext ctx,CompoundTag tag){super(BridgeRegistration.STAR_PIECE.get(),tag);}
    @Override protected void addAdditionalSaveData(CompoundTag tag){
        tag.putLong("Center",center.asLong());tag.putFloat("Size",size);tag.putInt("Count",count);tag.putLong("Seed",seed);
    }
    @Override protected void fromNbt(CompoundTag tag){
        center=BlockPos.of(tag.getLong("Center"));size=tag.getFloat("Size");count=tag.getInt("Count");seed=tag.getLong("Seed");
    }
    @Override public void postProcess(WorldGenLevel world,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos anchor){
        IceStar.generate(world,center,size,count,seed,clip);
    }
}
