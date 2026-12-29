package dev.eotp.core.dimension.structure;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import java.util.Optional;
/** Hang the hive from a cave ceiling with enough open vertical space for its full template. */
public final class GhastHiveStructure extends Structure {
    static final ResourceLocation TEMPLATE = ResourceLocation.parse("betternether:betternether/ghast_hive");
    static final MapCodec<GhastHiveStructure> CODEC = simpleCodec(GhastHiveStructure::new);
    GhastHiveStructure(StructureSettings settings) {super(settings);}
    @Override public StructureType<?> type() {return BridgeRegistration.HIVE.get();}
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        var template = ctx.structureTemplateManager().get(TEMPLATE);
        if(template.isEmpty())return Optional.empty();
        int x=ctx.chunkPos().getMiddleBlockX(),z=ctx.chunkPos().getMiddleBlockZ();
        var size=template.get().getSize();
        var column=ctx.chunkGenerator().getBaseColumn(x,z,ctx.heightAccessor(),ctx.randomState());
        int bottom=ctx.heightAccessor().getMinBuildHeight();
        int top=Math.min(ctx.heightAccessor().getMaxBuildHeight()-1,bottom+ctx.chunkGenerator().getGenDepth()-1);
        var ceilings=new java.util.ArrayList<Integer>();
        int clear=0;
        for(int y=bottom;y<=top;y++) {
            var state=column.getBlock(y);
            if(state.isAir())clear++;
            else {
                if(clear>=size.getY() && state.getFluidState().isEmpty())ceilings.add(y);
                clear=0;
            }
        }
        if(ceilings.isEmpty())return Optional.empty();
        int y=ceilings.get(ctx.random().nextInt(ceilings.size()))-size.getY()+1;
        var rotation=Rotation.getRandom(ctx.random());
        var origin=new BlockPos(x-size.getX()/2,y,z-size.getZ()/2);
        return Optional.of(new GenerationStub(new BlockPos(x,y,z), pieces->pieces.addPiece(new GhastHivePiece(ctx.structureTemplateManager(),origin,rotation))));
    }
}
