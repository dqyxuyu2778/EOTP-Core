package dev.eotp.core.dimension.ecology;

import com.mojang.serialization.Codec;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public final class CavePopulation extends Feature<CavePopulation.Config> {
    public record Config(ResourceLocation biome) implements FeatureConfiguration {
        static final Codec<Config> CODEC=ResourceLocation.CODEC.fieldOf("biome").xmap(Config::new,Config::biome).codec();
    }
    public CavePopulation(){super(Config.CODEC);}
    @Override public boolean place(FeaturePlaceContext<Config> ctx){
        var world=ctx.level();
        var key=ResourceKey.create(Registries.BIOME,ctx.config().biome());
        var chunk=world.getChunk(ctx.origin());
        var here=chunk.getPos();
        var cells=new ArrayList<BlockPos>();
        var p=new BlockPos.MutableBlockPos();
        for(int sy=0;sy<chunk.getSectionsCount();sy++){
            var section=chunk.getSection(sy);
            if(section.hasOnlyAir() || !section.getBiomes().maybeHas(b->b.is(key)))continue;
            for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=0;y<16;y++){
                if(!section.getNoiseBiome(x>>2,y>>2,z>>2).is(key))continue;
                p.set(here.getMinBlockX()+x,(chunk.getSectionYFromSectionIndex(sy)<<4)+y,here.getMinBlockZ()+z);
                // Freshly excavated CAVE_AIR is decorated by the carver in the same pass.
                if(chunk.getBlockState(p).is(Blocks.AIR) && (chunk.getBlockState(p.above()).is(BlocksHelper.END_STONES) ||
                        chunk.getBlockState(p.below()).is(BlocksHelper.END_STONES)))cells.add(p.immutable());
            }
        }
        CaveDecoration.decorate(ctx,cells,ctx.config().biome().getPath().substring("betterend/".length()));
        return !cells.isEmpty();
    }
}
