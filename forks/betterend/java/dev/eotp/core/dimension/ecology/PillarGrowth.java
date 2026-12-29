package dev.eotp.core.dimension.ecology;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Direction;
import net.minecraft.util.valueproviders.IntProvider;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** Minimum clearance and segment transforms used by WorldWeaver's Nether pillars. */
public final class PillarGrowth extends Feature<PillarGrowth.Settings> {
    public record Settings(IntProvider min, IntProvider max, Direction direction, BlockPredicate allowed,
                           BlockStateProvider states, String transform) implements FeatureConfiguration {
        public static final Codec<Settings> CODEC=RecordCodecBuilder.create(i->i.group(
            IntProvider.CODEC.fieldOf("min_height").forGetter(Settings::min), IntProvider.CODEC.fieldOf("max_height").forGetter(Settings::max),
            Direction.CODEC.optionalFieldOf("direction",Direction.UP).forGetter(Settings::direction),
            BlockPredicate.CODEC.fieldOf("allowed_placement").forGetter(Settings::allowed),
            BlockStateProvider.CODEC.fieldOf("state").forGetter(Settings::states),
            Codec.STRING.fieldOf("transform").forGetter(Settings::transform)
        ).apply(i,Settings::new));
    }
    public PillarGrowth(){super(Settings.CODEC);}
    private static <T extends Comparable<T>> BlockState with(BlockState state,Property<T> property,String value){
        return state.setValue(property,property.getValue(value).orElseThrow());
    }
    @Override public boolean place(FeaturePlaceContext<Settings> ctx){
        var cfg=ctx.config(); var world=ctx.level(); var random=ctx.random();
        int height=cfg.max.sample(random),minimum=cfg.min.sample(random);
        var pos=ctx.origin().mutable().move(cfg.direction);
        for(int i=1;i<height;i++){
            if(!cfg.allowed.test(world,pos)){height=i;break;}
            pos.move(cfg.direction);
        }
        if(height<minimum || (cfg.transform.equals("triple_shape_fill") && cfg.allowed.test(world,pos)))return false;
        pos.set(ctx.origin());
        for(int i=0;i<height;i++){
            var state=cfg.states.getState(random,pos);
            String key,value;
            switch(cfg.transform){
                case "size_decrease","size_increase" -> {key="size";value=Integer.toString(Math.clamp(cfg.transform.equals("size_decrease")?height-1-i:i,0,7));}
                case "bottom_grow","bottom" -> {key="bottom";value=Boolean.toString(i==(cfg.transform.equals("bottom")?0:height-1));}
                case "triple_shape_fill" -> {key="shape";value=i==0?"bottom":i==height-1?"top":"middle";}
                default -> throw new IllegalArgumentException("Unknown pillar state transform "+cfg.transform);
            }
            var property=state.getBlock().getStateDefinition().getProperty(key);
            if(property!=null)state=with(state,property,value);
            BlocksHelper.setWithoutUpdate(world,pos,state);
            pos.move(cfg.direction);
        }
        return true;
    }
}
