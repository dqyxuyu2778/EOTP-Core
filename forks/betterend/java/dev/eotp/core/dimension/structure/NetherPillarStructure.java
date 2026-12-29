package dev.eotp.core.dimension.structure;
import dev.eotp.core.dimension.ForkContent;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;
import java.util.ArrayList;
import java.util.Optional;

public final class NetherPillarStructure extends Structure {
    static final MapCodec<NetherPillarStructure> CODEC = simpleCodec(NetherPillarStructure::new);
    NetherPillarStructure(StructureSettings settings) { super(settings); }
    @Override public StructureType<?> type() { return BridgeRegistration.PILLARS.get(); }

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        // BetterNether gives all six templates equal weight and sinks each one block into the floor.
        var id = ForkContent.id( "betternether/pillar_0"+(1+ctx.random().nextInt(6)));
        var template = ctx.structureTemplateManager().get(id);
        if (template.isEmpty()) return Optional.empty();
        var size = template.get().getSize();
        int x=ctx.chunkPos().getMiddleBlockX(), z=ctx.chunkPos().getMiddleBlockZ();
        var column=ctx.chunkGenerator().getBaseColumn(x,z,ctx.heightAccessor(),ctx.randomState());
        int bottom=ctx.heightAccessor().getMinBuildHeight();
        int roof=Math.min(ctx.heightAccessor().getMaxBuildHeight(),bottom+ctx.chunkGenerator().getGenDepth())-1;
        var floors=new ArrayList<Integer>();
        int clearance=0;
        for (int y=roof-1;y>bottom;y--) {
            var state=column.getBlock(y);
            if (state.isAir()) clearance++;
            else {
                if (clearance>=size.getY()-1 && state.getFluidState().isEmpty() && state.blocksMotion()) floors.add(y);
                clearance=0;
            }
        }
        if (floors.isEmpty()) return Optional.empty();
        int y=floors.get(ctx.random().nextInt(floors.size()));
        var rotation=Rotation.getRandom(ctx.random());
        var origin=new BlockPos(x-size.getX()/2,y,z-size.getZ()/2);
        return Optional.of(new GenerationStub(new BlockPos(x,y,z), pieces ->
                pieces.addPiece(new NetherPillarPiece(ctx.structureTemplateManager(),id,origin,rotation))));
    }
}
