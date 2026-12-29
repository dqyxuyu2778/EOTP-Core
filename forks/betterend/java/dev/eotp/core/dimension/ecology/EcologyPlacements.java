package dev.eotp.core.dimension.ecology;
import dev.eotp.core.dimension.ForkContent;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class EcologyPlacements {
    private static final ForkContent.RegistryGroup<PlacementModifierType<?>> REG=ForkContent.create(Registries.PLACEMENT_MODIFIER_TYPE);
    private static final DeferredHolder<PlacementModifierType<?>,PlacementModifierType<Wall>> WALL=REG.register("ecology/solid_in_dir",()->()->Wall.CODEC);
    public static void register(IEventBus bus){REG.register(bus);dev.eotp.core.dimension.ecology.placement.Modifiers.register(bus);}
    private static final DeferredHolder<PlacementModifierType<?>,PlacementModifierType<City>> CITY=REG.register("ecology/avoid_city",()->()->City.CODEC);
    private static final class City extends PlacementFilter {
        final int reach; final boolean cave;
        static final MapCodec<City> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.INT.optionalFieldOf("reach",8).forGetter((City c)->c.reach),Codec.BOOL.optionalFieldOf("include_cave",true).forGetter((City c)->c.cave)).apply(i,City::new));
        City(int reach,boolean cave){this.reach=reach;this.cave=cave;}
        protected boolean shouldPlace(PlacementContext ctx,RandomSource r,BlockPos p){
            return !dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper.nearCity(ctx.getLevel(),p,reach);
        }
        public PlacementModifierType<?> type(){return CITY.get();}
    }
    private static final class Wall extends PlacementModifier {
        final List<Direction> dirs;final int distance,offset;final boolean random;
        static final MapCodec<Wall> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Direction.CODEC.listOf().optionalFieldOf("dir",List.of(Direction.DOWN)).forGetter((Wall x)->x.dirs),
            Codec.INT.optionalFieldOf("dist",1).forGetter((Wall x)->x.distance),Codec.INT.optionalFieldOf("offset_in_dir",0).forGetter((Wall x)->x.offset),
            Codec.BOOL.optionalFieldOf("random_select",false).forGetter((Wall x)->x.random)).apply(i,Wall::new));
        Wall(List<Direction> dirs,int distance,int offset,boolean random){this.dirs=dirs;this.distance=distance;this.offset=offset;this.random=random;}
        @Override public Stream<BlockPos> getPositions(PlacementContext c,RandomSource rng,BlockPos pos){
            var result=Stream.<BlockPos>builder();
            var active=random?List.of(dirs.get(rng.nextInt(dirs.size()))):dirs;
            for(var dir:active)for(int i=1;i<=distance;i++){var p=pos.relative(dir,i);if(c.getBlockState(p).isSolid()){result.add(p.relative(dir,offset-1));break;}}
            return result.build();
        }
        @Override public PlacementModifierType<?> type(){return WALL.get();}
    }
}
