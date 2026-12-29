package dev.eotp.core.dimension.ecology.placement;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.placement.PlacementModifierType;
import org.jetbrains.annotations.NotNull;

public class Stencil
extends PlacementModifier {
    public static final MapCodec<Stencil> CODEC;
    private static final Boolean[] STENCIL;
    private static final Stencil DEFAULT;
    private static final Stencil DEFAULT4;
    private final List<Boolean> stencil;
    private final int selectOneIn;

    private static List<Boolean> convert(Boolean[] s) {
        return Arrays.stream(s).toList();
    }

    public Stencil(Boolean[] stencil, int selectOneIn) {
        this(Stencil.convert(stencil), selectOneIn);
    }

    private Stencil(List<Boolean> stencil, int selectOneIn) {
        if (stencil.size() != 256) {
            throw new IllegalArgumentException("Stencil must be 16x16");
        }
        this.stencil = stencil;
        this.selectOneIn = selectOneIn;
    }

    public static Stencil all() {
        return DEFAULT;
    }

    public static Stencil oneIn4() {
        return DEFAULT4;
    }

    @NotNull
    public Stream<BlockPos> getPositions(PlacementContext placementContext, RandomSource randomSource, BlockPos blockPos) {
        ArrayList<BlockPos> pos = new ArrayList<BlockPos>(256);
        for (int x = 0; x < 16; ++x) {
            for (int y = 0; y < 16; ++y) {
                if (!this.stencil.get(x << 4 | y).booleanValue() || this.selectOneIn > 1 && randomSource.nextInt(this.selectOneIn) != 0) continue;
                pos.add(blockPos.offset(x, 0, y));
            }
        }
        return pos.stream();
    }

    @NotNull
    public PlacementModifierType<?> type() {
        return Modifiers.STENCIL.get();
    }

    static {
        STENCIL = new Boolean[]{false, true, false, false, false, false, false, true, false, false, false, false, true, true, false, false, false, false, false, false, false, false, false, true, false, false, false, false, true, true, false, false, true, true, true, false, false, false, true, true, false, false, false, true, false, false, true, true, true, false, false, true, true, true, true, false, true, true, true, true, false, false, false, true, true, false, false, true, true, true, false, false, false, false, false, true, false, false, false, false, true, false, false, false, true, false, false, false, false, false, false, false, true, false, false, false, false, false, false, false, true, false, false, false, false, false, false, false, true, true, true, true, true, false, false, false, true, true, true, true, false, false, false, true, true, false, true, true, true, true, true, true, true, false, false, true, true, false, true, true, false, false, false, true, false, false, true, false, false, false, false, false, true, true, true, false, false, false, false, true, false, false, true, false, false, false, false, false, false, true, false, false, false, false, true, false, false, false, true, true, false, false, false, false, false, true, false, false, false, false, true, false, true, false, false, false, true, false, false, false, false, true, false, false, false, false, true, false, true, true, false, false, true, false, false, false, true, true, true, true, true, true, false, true, false, true, true, true, true, true, true, true, false, false, false, false, true, false, false, false, false, true, true, false, false, false, true, false, false, false, false, false, true, true, false, false};
        DEFAULT = new Stencil(STENCIL, 1);
        DEFAULT4 = new Stencil(STENCIL, 4);
        CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(ExtraCodecs.nonEmptyList(Codec.BOOL.listOf()).fieldOf("structures").orElse(Stencil.convert(STENCIL)).forGetter((Stencil a) -> a.stencil), Codec.INT.fieldOf("one_in").orElse(1).forGetter((Stencil a) -> a.selectOneIn)).apply(instance, Stencil::new));
    }
}

