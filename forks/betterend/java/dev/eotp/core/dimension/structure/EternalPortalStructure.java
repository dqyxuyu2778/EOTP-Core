package dev.eotp.core.dimension.structure;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import dev.eotp.core.dimension.ForkContent;

public final class EternalPortalStructure extends Structure {
    static final MapCodec<EternalPortalStructure> CODEC=simpleCodec(EternalPortalStructure::new);
    EternalPortalStructure(StructureSettings settings){super(settings);}
    @Override public StructureType<?> type(){return BridgeRegistration.ETERNAL.get();}
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        var chunk=ctx.chunkPos();
        if ((long)chunk.x*chunk.x+(long)chunk.z*chunk.z<1024L) return Optional.empty();
        int x=chunk.getMiddleBlockX(), z=chunk.getMiddleBlockZ();
        int y=ctx.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,ctx.heightAccessor(),ctx.randomState());
        if(y<5 || !ctx.validBiome().test(ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(x),QuartPos.fromBlock(y),QuartPos.fromBlock(z),ctx.randomState().sampler()))) return Optional.empty();
        var id=ForkContent.id("betterend/portal/eternal_portal");
        var template=ctx.structureTemplateManager().get(id);
        if(template.isEmpty()) return Optional.empty();
        var size=template.get().getSize();
        var pos=new BlockPos(x,y-2,z);
        var rot=Rotation.getRandom(ctx.random());var mirror=Mirror.values()[ctx.random().nextInt(3)];
        var pivot=new BlockPos((mirror==Mirror.FRONT_BACK?-1:1)*size.getX()/2,0,(mirror==Mirror.LEFT_RIGHT?-1:1)*size.getZ()/2);
        int erosion=ctx.random().nextInt(5);
        return Optional.of(new GenerationStub(pos,b->b.addPiece(new EternalPortalPiece(ctx.structureTemplateManager(),id,pos,rot,mirror,pivot,erosion,true))));
    }
}
