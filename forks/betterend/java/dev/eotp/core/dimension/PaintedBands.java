package dev.eotp.core.dimension;
import dev.eotp.core.dimension.eden.mixin.common.SurfaceNoiseAccessor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import java.util.List;
/** BetterEnd's VerticalBandNoiseCondition, sampled directly from the world's clay-band noise. */
public final class PaintedBands extends SurfaceRules implements SurfaceRules.RuleSource {
    static final PaintedBands INSTANCE = new PaintedBands();
    private PaintedBands() {}
    static final KeyDispatchDataCodec<PaintedBands> CODEC = KeyDispatchDataCodec.of(com.mojang.serialization.MapCodec.unit(INSTANCE));
    public KeyDispatchDataCodec<PaintedBands> codec() {return CODEC;}
    public SurfaceRules.SurfaceRule apply(SurfaceRules.Context context) {
        var noise = ((SurfaceNoiseAccessor)(Object)context).eotp$randomState().getOrCreateNoise(Noises.CLAY_BANDS_OFFSET);
        var bands = List.of("flavolite","violecite","virid_jadestone","azure_jadestone","sandy_jadestone").stream()
            .map(name -> BuiltInRegistries.BLOCK.get(ResourceLocation.parse("betterend:betterend/basic/" + name)).defaultBlockState()).toArray(BlockState[]::new);
        return (x,y,z) -> bands[Math.floorMod((int)(y/5.0 + noise.getValue(x*6.0,y*13.0,z*6.0)*1.5),bands.length)];
    }
}
