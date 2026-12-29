package dev.eotp.core.dimension.ecology;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import dev.eotp.core.dimension.eden.OpenSimplexNoise;

final class CaveDecoration {
    private static final JsonObject TABLE;
    private static final OpenSimplexNoise DEPTH = new OpenSimplexNoise("depth_noise".hashCode()), WALL = new OpenSimplexNoise("jade_cave".hashCode());
    static {
        try (var in=new InputStreamReader(CaveDecoration.class.getResourceAsStream("/dimension_ports/end_cave_ecology.json"), StandardCharsets.UTF_8)) {
            TABLE=JsonParser.parseReader(in).getAsJsonObject();
        } catch(IOException e){throw new UncheckedIOException(e);}
    }
    static void decorate(FeaturePlaceContext<?> ctx,List<BlockPos> carved){decorate(ctx,carved,null);}
    static void decorate(FeaturePlaceContext<?> ctx,List<BlockPos> carved,String fixed) {
        var regions=new java.util.HashMap<Long,String>();
        var w=ctx.level();var r=ctx.random();var registry=w.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        for(var pos:carved){
            if(!w.isEmptyBlock(pos))continue;
            long column=net.minecraft.world.level.ChunkPos.asLong(pos.getX()>>2,pos.getZ()>>2);
            String type=fixed!=null?fixed:regions.computeIfAbsent(column,ignored->EndCavity.TYPES.get(EndCavity.caveType(w.getSeed(),pos.getX() & ~3,pos.getZ() & ~3)));
            var settings=TABLE.getAsJsonObject(type);
            if(type.equals("jade_cave")){
                for(Direction d:Direction.values()){
                    var wall=pos.relative(d);
                    if(!w.getBlockState(wall).is(BlocksHelper.END_STONES))continue;
                    int x=wall.getX(),z=wall.getZ(),y=wall.getY();
                    int i=Math.abs((int)Math.floor((y+WALL.eval(x*.2,z*.2)*1.5)*(.5+.2*DEPTH.eval(x*.02,z*.02))+.5))%3;
                    String name=switch(i){case 0->"virid_jadestone";case 1->"azure_jadestone";default->"sandy_jadestone";};
                    BlocksHelper.setWithoutUpdate(w,wall,BuiltInRegistries.BLOCK.get(ResourceLocation.parse("betterend:betterend/basic/"+name)));
                }
                continue;
            }
            boolean floor=w.getBlockState(pos.below()).is(BlocksHelper.END_STONES);
            boolean ceil=w.getBlockState(pos.above()).is(BlocksHelper.END_STONES);
            if(!floor&&!ceil)continue;
            if(floor && type.startsWith("lush"))BlocksHelper.setWithoutUpdate(w,pos.below(),BuiltInRegistries.BLOCK.get(ResourceLocation.parse(settings.get("surface").getAsString())));
            float rate=floor && type.equals("empty_aurora_cave")?.01f:floor && type.equals("lush_aurora_cave")?.2f:.1f;
            if(r.nextFloat()>rate)continue;
            var rows=settings.getAsJsonArray(floor?"floor":"ceil");
            double sum=0;for(var e:rows)sum+=e.getAsJsonObject().get("weight").getAsDouble();
            double pick=r.nextDouble()*sum;
            for(var entry:rows){
                var e=entry.getAsJsonObject();pick-=e.get("weight").getAsDouble();if(pick>0)continue;
                var f=registry.get(ResourceLocation.parse(e.get("feature").getAsString()));
                if(f!=null)f.place(w,ctx.chunkGenerator(),r,pos);
                break;
            }
        }
    }
}
