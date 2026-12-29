package dev.eotp.core.dimension.ecology;

import dev.eotp.core.dimension.eden.OpenSimplexNoise;
import dev.eotp.core.dimension.eden.MHelper;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Round and tunnel fields taken from BetterEnd. Writes biome cells only where a cavity opened. */
public final class EndCavity extends DefaultFeature {
    public static final List<String> TYPES=List.of("empty_end_cave","empty_aurora_cave","empty_smaragdant_cave","jade_cave","lush_aurora_cave","lush_smaragdant_cave");
    private static final TagKey<Biome> ALLOW = TagKey.create(Registries.BIOME,ResourceLocation.parse("betterend:betterend/has_caves"));
    private final boolean tunnel;
    public EndCavity(boolean tunnel) { this.tunnel=tunnel; }
    public static int caveType(long seed,int x,int z) {
        long best=Long.MAX_VALUE; int selected=0;
        int cx=Math.floorDiv(x,96),cz=Math.floorDiv(z,96);
        for(int dx=-1;dx<=1;dx++) for(int dz=-1;dz<=1;dz++) {
            int gx=cx+dx,gz=cz+dz;
            var rand=RandomSource.create(seed^Mth.getSeed(gx,42,gz));
            long px=(long)gx*96+rand.nextInt(96)-x,pz=(long)gz*96+rand.nextInt(96)-z;
            long distance=px*px+pz*pz;
            if(distance<best){best=distance;selected=rand.nextInt(TYPES.size());}
        }
        return selected;
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        var w=ctx.level();var start=ctx.origin();var random=ctx.random();
        int ox=start.getX(),oz=start.getZ(),radius=10+random.nextInt(21);
        if ((long)ox*ox+(long)oz*oz<=2500 || !w.getBiome(start).is(ALLOW)) return false;
        int top=w.getHeight(Heightmap.Types.WORLD_SURFACE_WG,ox,oz)-1,cy=top;
        if (!tunnel) {
            while(cy>w.getMinBuildHeight() && !w.getBlockState(new BlockPos(ox,cy,oz)).is(BlocksHelper.END_STONES)) cy--;
            int ceiling=cy-(int)(radius*1.3+5);
            while(cy>w.getMinBuildHeight() && w.getBlockState(new BlockPos(ox,cy,oz)).is(BlocksHelper.END_STONES)) cy--;
            int bottom=cy+(int)(radius*1.3+5);
            if(ceiling<=bottom)return false;
            cy=random.nextIntBetweenInclusive(bottom,ceiling);
        }
        var seed=RandomSource.create(w.getSeed());
        var horizontal=new OpenSimplexNoise(tunnel?seed.nextInt():MHelper.getSeed(534,ox,oz));
        var vertical=new OpenSimplexNoise(seed.nextInt());var detail=new OpenSimplexNoise(seed.nextInt());
        int minX=tunnel?(ox&~15):ox-radius, minZ=tunnel?(oz&~15):oz-radius, size=tunnel?16:radius*2+1;
        Set<BlockPos> cells=new LinkedHashSet<>();List<BlockPos> carved=new ArrayList<>();
        for(int x=minX;x<minX+size;x++) for(int z=minZ;z<minZ+size;z++) {
            if (!w.ensureCanWrite(new BlockPos(x,Math.max(cy,w.getMinBuildHeight()),z)))continue;
            int roof=w.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x,z)-1;
            int ymin=tunnel?Math.max(0,w.getMinBuildHeight()):cy-radius, ymax=tunnel?roof-5:Math.min(cy+radius,roof-3);
            double phase=vertical.eval(x*.01,z*.01)*20;
            for(int y=ymin;y<=ymax;y++){
                var pos=new BlockPos(x,y,z);
                if(!w.getBlockState(pos).is(BlocksHelper.END_STONES))continue;
                if(tunnel){
                    double v=Math.sin((y+phase)*.1)*.9;
                    if(Math.abs(horizontal.eval(x*.02,y*.01,z*.02))+v*v+detail.eval(x*.1,y*.1,z*.1)*.12+1-Mth.clamp((roof-y)*.1,0,1)>=.15)continue;
                }else{
                    double r=radius*(.75+.25*horizontal.eval(x*.1,y*.1,z*.1));
                    if(Mth.square(x-ox)+Mth.square(z-oz)+Mth.square((y-cy)*1.6)>=r*r)continue;
                }
                boolean wet=false;
                for(Direction dir:Direction.values())if(!w.getFluidState(pos.relative(dir)).isEmpty()){wet=true;break;}
                if(wet)continue;
                w.setBlock(pos,Blocks.CAVE_AIR.defaultBlockState(),2);
                carved.add(pos);cells.add(new BlockPos(x>>2,y>>2,z>>2));
            }
        }
        var registry=w.registryAccess().registryOrThrow(Registries.BIOME);
        for(var cell:cells){
            int x=cell.getX(),y=cell.getY(),z=cell.getZ();
            var chunk=w.getChunk(x>>2,z>>2);var palette=chunk.getSection(chunk.getSectionIndex(y<<2)).getBiomes();
            if(palette instanceof PalettedContainer<Holder<Biome>> writable){
                String name=TYPES.get(caveType(w.getSeed(),x<<2,z<<2));
                var id=ResourceKey.create(Registries.BIOME,ResourceLocation.parse("betterend:betterend/"+name));
                writable.getAndSet(x&3,y&3,z&3,registry.getHolderOrThrow(id));chunk.setUnsaved(true);
            }
        }
        CaveDecoration.decorate(ctx,carved);
        return !carved.isEmpty();
    }
}
