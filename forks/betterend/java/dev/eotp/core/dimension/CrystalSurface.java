package dev.eotp.core.dimension;
import dev.eotp.core.dimension.eden.OpenSimplexNoise;
import dev.eotp.core.dimension.end.CrystalMountainBlocks;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.SurfaceRules;

public final class CrystalSurface extends SurfaceRules implements SurfaceRules.RuleSource {
    static final CrystalSurface INSTANCE = new CrystalSurface();
    static final KeyDispatchDataCodec<CrystalSurface> CODEC = KeyDispatchDataCodec.of(com.mojang.serialization.MapCodec.unit(INSTANCE));
    private static final OpenSimplexNoise NOISE = new OpenSimplexNoise(4141);

    public static double noise(int x,int z,double jitter) {
        long column = Mth.getSeed(x,0,z);
        return NOISE.eval(x*0.1,z*0.1) + jitter * (2.0*((column >>> 16) & 65535)/65535.0-1.0);
    }
    public KeyDispatchDataCodec<CrystalSurface> codec() { return CODEC; }
    public SurfaceRules.SurfaceRule apply(SurfaceRules.Context ctx) {
        var crystal=CrystalMountainBlocks.MOSS.get().defaultBlockState();
        var end=CrystalMountainBlocks.END_MOSS.get().defaultBlockState();
        return (x,y,z) -> noise(x,z,0.4)>0 ? crystal : end;
    }
}
