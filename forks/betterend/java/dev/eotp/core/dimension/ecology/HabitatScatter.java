package dev.eotp.core.dimension.ecology;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** WorldWeaver's facing-block placement samples once and tries adjacent cells in recipe order. */
public final class HabitatScatter extends Feature<HabitatScatter.Settings> {
    public record Settings(BlockStateProvider state,List<Direction> directions) implements FeatureConfiguration {
        public static final Codec<Settings> CODEC=RecordCodecBuilder.create(i->i.group(
            BlockStateProvider.CODEC.fieldOf("entries").forGetter(Settings::state),
            ExtraCodecs.nonEmptyList(Direction.CODEC.listOf()).optionalFieldOf("dir",List.of(Direction.NORTH)).forGetter(Settings::directions)
        ).apply(i,Settings::new));
    }
    public HabitatScatter(){super(Settings.CODEC);}
    @Override public boolean place(FeaturePlaceContext<Settings> ctx){
        var origin=ctx.origin();
        var state=ctx.config().state().getState(ctx.random(),origin);
        var prop=BlockStateProperties.HORIZONTAL_FACING;
        if (!state.hasProperty(prop)) return false;
        for (var direction:ctx.config().directions()) {
            if (!prop.getPossibleValues().contains(direction)) continue;
            var pos=origin.relative(direction);
            var facing=state.setValue(prop,direction);
            if(ctx.level().isEmptyBlock(pos) && facing.canSurvive(ctx.level(),pos)){
                BlocksHelper.setWithoutUpdate(ctx.level(),pos,facing);
                return true;
            }
        }
        return false;
    }
}
