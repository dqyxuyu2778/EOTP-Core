package dev.eotp.core.dimension.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.*;

public final class NetherTemplateGroup extends Structure {
    record Entry(ResourceLocation location,int offset,float weight) {
        static final Codec<Entry> CODEC=RecordCodecBuilder.create(i->i.group(
                ResourceLocation.CODEC.fieldOf("location").forGetter(Entry::location),
                Codec.INT.fieldOf("offset_y").forGetter(Entry::offset),
                Codec.floatRange(Float.MIN_NORMAL,Float.MAX_VALUE).fieldOf("weight").forGetter(Entry::weight)).apply(i,Entry::new));
    }
    static final MapCodec<NetherTemplateGroup> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            settingsCodec(i), Codec.STRING.fieldOf("placement").forGetter(s->s.placement),
            Codec.BOOL.optionalFieldOf("keep_air",false).forGetter(s->s.keepAir),
            Entry.CODEC.listOf(1,256).fieldOf("templates").forGetter(s->s.templates)).apply(i,NetherTemplateGroup::new));
    private final String placement;
    private final boolean keepAir;
    private final List<Entry> templates;
    NetherTemplateGroup(StructureSettings settings,String placement,boolean keepAir,List<Entry> templates) {
        super(settings);
        this.placement=placement;
        this.keepAir=keepAir;
        this.templates=templates;
    }
    @Override public StructureType<?> type(){return BridgeRegistration.TEMPLATE_GROUP.get();}

    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        var random=ctx.random();
        Rotation rotation=Rotation.getRandom(random);
        Mirror mirror=Mirror.values()[random.nextInt(Mirror.values().length)];
        float point=random.nextFloat()*(float)templates.stream().mapToDouble(Entry::weight).sum();
        Entry choice=templates.getLast();
        for(Entry entry:templates) {
            point-=entry.weight();
            if(point<0){choice=entry;break;}
        }
        var template=ctx.structureTemplateManager().get(choice.location());
        if(template.isEmpty())return Optional.empty();
        var size=template.get().getSize();
        var pivot=new BlockPos((mirror==Mirror.FRONT_BACK?-1:1)*size.getX()/2,0,(mirror==Mirror.LEFT_RIGHT?-1:1)*size.getZ()/2);
        int x=ctx.chunkPos().getMiddleBlockX(),z=ctx.chunkPos().getMiddleBlockZ(),sea=ctx.chunkGenerator().getSeaLevel();
        boolean lava=placement.equals("lava");
        int sampleY=lava?sea:random.nextIntBetweenInclusive(ctx.heightAccessor().getMinBuildHeight(),ctx.heightAccessor().getMaxBuildHeight());
        var biome=ctx.chunkGenerator().getBiomeSource().getNoiseBiome(QuartPos.fromBlock(x),QuartPos.fromBlock(sampleY),QuartPos.fromBlock(z),ctx.randomState().sampler());
        if(!ctx.validBiome().test(biome))return Optional.empty();
        int startY=lava?sea:random.nextIntBetweenInclusive(sea,ctx.chunkGenerator().getGenDepth()-20);
        var box=template.get().getBoundingBox(new BlockPos(x,startY,z),rotation,pivot,mirror);
        int delta=switch(placement) {
            case "nether_surface" -> -1;
            case "nether_surface_flat_0","lava" -> 0;
            case "nether_surface_flat_2" -> 2;
            case "nether_surface_flat_4" -> 4;
            default -> throw new IllegalArgumentException("Unknown Nether placement "+placement);
        };
        int lo=Integer.MAX_VALUE,hi=Integer.MIN_VALUE;
        int[][] columns=delta<0?new int[][]{{x,z}}:new int[][]{{box.minX(),box.minZ()},{box.maxX(),box.minZ()},{box.minX(),box.maxZ()},{box.maxX(),box.maxZ()}};
        for(var corner:columns) {
            var column=ctx.chunkGenerator().getBaseColumn(corner[0],corner[1],ctx.heightAccessor(),ctx.randomState());
            int bottom=lava?sea-2:ctx.heightAccessor().getMinBuildHeight()+4;
            int y=startY-1;
            for(;y>bottom;y--){
                var under=column.getBlock(y);
                if(column.getBlock(y+1).isAir() && (lava?under.is(Blocks.LAVA):!under.isAir()&&!under.liquid()))break;
            }
            if(y<=bottom || (delta>=0&&!lava&&!column.getBlock(y+(int)(box.getYSpan()*.8)).isAir()))return Optional.empty();
            lo=Math.min(lo,y); hi=Math.max(hi,y);
        }
        if(delta>=0&&hi-lo>delta)return Optional.empty();
        var origin=new BlockPos(x,lo,z);var chosen=choice;
        return Optional.of(new GenerationStub(origin,b->b.addPiece(new NetherTemplatePiece(ctx.structureTemplateManager(),chosen.location(),origin.above(chosen.offset()),rotation,mirror,pivot,keepAir))));
    }
}
