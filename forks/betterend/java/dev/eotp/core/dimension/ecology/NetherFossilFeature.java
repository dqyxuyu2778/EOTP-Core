package dev.eotp.core.dimension.ecology;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

public final class NetherFossilFeature extends Feature<NetherFossilFeature.Config>{
    record Entry(ResourceLocation id,int offset,float weight){
        static final Codec<Entry> CODEC=RecordCodecBuilder.create(i->i.group(
          ResourceLocation.CODEC.fieldOf("template").forGetter(Entry::id),
          Codec.INT.fieldOf("offset").forGetter(Entry::offset),
          Codec.floatRange(.0001F,Float.MAX_VALUE).fieldOf("weight").forGetter(Entry::weight)).apply(i,Entry::new));
    }
    record Config(List<Entry> entries) implements FeatureConfiguration{
        static final Codec<Config> CODEC=ExtraCodecs.nonEmptyList(Entry.CODEC.listOf()).fieldOf("entries").xmap(Config::new,Config::entries).codec();
    }
    public NetherFossilFeature(){super(Config.CODEC);}
    @Override public boolean place(FeaturePlaceContext<Config> ctx){
        var entries=ctx.config().entries();var random=ctx.random();var level=ctx.level();
        double pick=random.nextDouble()*entries.stream().mapToDouble(Entry::weight).sum();var entry=entries.getLast();
        for(var candidate:entries){if((pick-=candidate.weight())<0){entry=candidate;break;}}
        var t=level.getLevel().getStructureManager().get(entry.id()).orElseThrow();var size=t.getSize();
        var rotation=Rotation.getRandom(random);var mirror=Mirror.values()[random.nextInt(3)];
        var pivot=new BlockPos(size.getX()/2,0,size.getZ()/2);
        var at=ctx.origin().above(entry.offset()).subtract(pivot);
        var settings=new StructurePlaceSettings().setMirror(mirror).setRotation(rotation).setRotationPivot(pivot)
            .setIgnoreEntities(true).addProcessor(BlockIgnoreProcessor.STRUCTURE_AND_AIR);
        var bounds=t.getBoundingBox(settings,at);
        if(bounds.minY()<level.getMinBuildHeight() || bounds.maxY()>=level.getMaxBuildHeight() ||
          !level.ensureCanWrite(new BlockPos(bounds.minX(),bounds.minY(),bounds.minZ())) ||
          !level.ensureCanWrite(new BlockPos(bounds.maxX(),bounds.minY(),bounds.maxZ())))return false;
        if(!level.getBlockState(ctx.origin().below()).isSolid())return false;
        return t.placeInWorld(level,at,at,settings,random,Block.UPDATE_CLIENTS);
    }
}
