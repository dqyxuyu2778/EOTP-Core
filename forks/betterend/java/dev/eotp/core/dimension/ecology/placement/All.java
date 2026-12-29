package dev.eotp.core.dimension.ecology.placement;

import com.mojang.serialization.MapCodec;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import org.jetbrains.annotations.NotNull;

public class All
extends PlacementModifier {
    private static final All INSTANCE = new All();
    public static final MapCodec<All> CODEC = MapCodec.unit(All::new);

    @NotNull
    public Stream<BlockPos> getPositions(PlacementContext placementContext, RandomSource randomSource, BlockPos blockPos) {
        return IntStream.range(0, 256).mapToObj(i -> blockPos.offset(i & 0xF, 0, i >> 4));
    }

    public static PlacementModifier simple() {
        return INSTANCE;
    }

    @NotNull
    public PlacementModifierType<?> type() {
        return Modifiers.ALL.get();
    }
}

