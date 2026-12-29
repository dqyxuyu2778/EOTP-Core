package dev.eotp.core.dimension.ecology;
import com.google.gson.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.TagKey;
import net.minecraft.util.*;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import dev.eotp.core.dimension.eden.OpenSimplexNoise;
public final class TerrainContext {
    public static final BooleanProperty ACTIVE=BooleanProperty.create("active");
    public static final TagKey<Block> WATER_PLANT=TagKey.create(Registries.BLOCK,ResourceLocation.parse("betterend:betterend/water_plants"));
    public static final ResourceKey<Biome> SPIRES=ResourceKey.create(Registries.BIOME,ResourceLocation.parse("betterend:betterend/blossoming_spires"));
    private static final JsonObject MATERIAL;
    private static final OpenSimplexNoise UMBRA=new OpenSimplexNoise(1512);
    static {
        try(var reader=new InputStreamReader(TerrainContext.class.getResourceAsStream("/dimension_ports/end_materials.json"),StandardCharsets.UTF_8)){
            MATERIAL=JsonParser.parseReader(reader).getAsJsonObject();
        } catch(IOException ex){throw new UncheckedIOException(ex);}
    }
    public static Block umbra(int x,int z){
        double n=UMBRA.eval(x*.03,z*.03)+.3*UMBRA.eval(x*.1,z*.1)+((Mth.getSeed(x,0,z)>>>16)&65535)*.2/65535-.1;
        String id=n>.4?"pallidium_full":n>.15?"pallidium_heavy":n>-.15?"pallidium_thin":n>-.4?"pallidium_tiny":"umbralith";
        return BuiltInRegistries.BLOCK.get(ResourceLocation.parse(MATERIAL.get("block/"+id).getAsString()));
    }
    private static BlockState get(WorldGenLevel w,BlockPos p,String key){
        var id=w.getBiome(p).unwrapKey().orElseThrow().location().toString();
        var row=MATERIAL.getAsJsonObject(id);
        return row==null?Blocks.END_STONE.defaultBlockState():BuiltInRegistries.BLOCK.get(ResourceLocation.parse(row.get(key).getAsString())).defaultBlockState();
    }
    public static BlockState top(Holder<Biome> biome) {
        var row=MATERIAL.getAsJsonObject(biome.unwrapKey().orElseThrow().location().toString());
        return row==null?Blocks.END_STONE.defaultBlockState():BuiltInRegistries.BLOCK.get(ResourceLocation.parse(row.get("top").getAsString())).defaultBlockState();
    }
    public static BlockState top(WorldGenLevel w,BlockPos p){return get(w,p,"top");}
    public static BlockState under(WorldGenLevel w,BlockPos p){return get(w,p,"under");}
    public static void place(WorldGenLevel w,BlockPos p,RandomSource random,String path){
        var f=w.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(ResourceLocation.parse("betterend:betterend/"+path));
        if(f!=null)f.place(w,w.getLevel().getChunkSource().getGenerator(),random,p);
    }
    public static void updateLiquids(WorldGenLevel w,BlockPos a,BlockPos b){
        for(var pos:BlockPos.betweenClosed(a,b)){
            if(!w.ensureCanWrite(pos))continue;
            var f=w.getFluidState(pos);
            if(!f.isEmpty() && (!w.getFluidState(pos.above()).is(f.getType()) || w.isEmptyBlock(pos.below())))
                w.getChunk(pos).markPosForPostprocessing(pos.immutable());
        }
    }
}
