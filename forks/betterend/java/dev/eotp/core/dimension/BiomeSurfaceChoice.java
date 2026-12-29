package dev.eotp.core.dimension;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.dimension.eden.OpenSimplexNoise;
import dev.eotp.core.dimension.eden.mixin.common.SurfaceNoiseAccessor;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

/** Coordinate-stable implementation of the BetterX surface selectors. */
public final class BiomeSurfaceChoice extends SurfaceRules implements SurfaceRules.RuleSource {
    private final String selector;
    private final int seed;
    private final double sx;
    private final double sy;
    private final double sz;
    private final double low;
    private final double high;
    private final double threshold;
    private final double upper;
    private final String noise;
    private final List<SurfaceRules.RuleSource> rules;
    private BiomeSurfaceChoice(String selector, int seed, double sx, double sy, double sz, double low, double high, double threshold, double upper, String noise, List<SurfaceRules.RuleSource> rules) {
        this.selector = selector;
        this.seed = seed;
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.low = low;
        this.high = high;
        this.threshold = threshold;
        this.upper = upper;
        this.noise = noise;
        this.rules = rules;
    }
    static final KeyDispatchDataCodec<BiomeSurfaceChoice> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.STRING.fieldOf("selector").forGetter((BiomeSurfaceChoice v) -> v.selector),
        Codec.INT.optionalFieldOf("seed",4141).forGetter((BiomeSurfaceChoice v) -> v.seed),
        Codec.DOUBLE.optionalFieldOf("scale_x",0.1).forGetter((BiomeSurfaceChoice v) -> v.sx),
        Codec.DOUBLE.optionalFieldOf("scale_y",0.0).forGetter((BiomeSurfaceChoice v) -> v.sy),
        Codec.DOUBLE.optionalFieldOf("scale_z",0.1).forGetter((BiomeSurfaceChoice v) -> v.sz),
        Codec.DOUBLE.optionalFieldOf("low",0.0).forGetter((BiomeSurfaceChoice v) -> v.low),
        Codec.DOUBLE.optionalFieldOf("high",0.0).forGetter((BiomeSurfaceChoice v) -> v.high),
        Codec.DOUBLE.optionalFieldOf("threshold",0.0).forGetter((BiomeSurfaceChoice v) -> v.threshold),
        Codec.DOUBLE.optionalFieldOf("upper",Double.MAX_VALUE).forGetter((BiomeSurfaceChoice v) -> v.upper),
        Codec.STRING.optionalFieldOf("noise","minecraft:netherrack").forGetter((BiomeSurfaceChoice v) -> v.noise),
        SurfaceRules.RuleSource.CODEC.listOf().fieldOf("rules").forGetter((BiomeSurfaceChoice v) -> v.rules)
    ).apply(i,BiomeSurfaceChoice::new)));
    @Override public KeyDispatchDataCodec<BiomeSurfaceChoice> codec(){return CODEC;}
    @Override public SurfaceRules.SurfaceRule apply(SurfaceRules.Context context) {
        var choices = rules.stream().map(rule -> rule.apply(context)).toList();
        var source = new OpenSimplexNoise(seed);
        var accessor = (SurfaceNoiseAccessor)(Object)context;
        NormalNoise field = accessor.eotp$randomState().getOrCreateNoise(ResourceKey.create(Registries.NOISE,ResourceLocation.parse(noise)));
        return (x,y,z) -> {
            double u = ((Mth.getSeed(x,y,z) >>> 16) & 65535) / 65536.0;
            double jitter = low+(high-low)*u;
            int index;
            switch(selector) {
                case "split_noise" -> index = source.eval(x*.1,z*.1)+.8*u-.4>0 ? 1 : 0;
                case "umbra_srf", "sulphuric_surf" -> {
                    double v=source.eval(x*.03,z*.03)+.3*source.eval(x*.1,z*.1)+.2*u-.1;
                    index=selector.equals("umbra_srf") ? (v>.4?0:v>.15?1:v>-.15?2:v>-.4?3:4) : (v<-.6?0:v<-.3?1:v<.5?2:3);
                }
                case "nether_mushroom_forrest_edge" -> index=u<.75?0:u<.875?1:2;
                case "nether_grasslands" -> index=accessor.eotp$stoneDepthAbove()<=1?(int)(u*3):accessor.eotp$stoneDepthAbove()<=1+(int)(u*3)?0:2;
                case "nether_noise" -> {
                    double volume=source.eval(x*.1,y*.2,z*.1);
                    long bits=Mth.getSeed(z,x,y);
                    double threshold=.4+.1*((bits>>>20)&65535)/65536.;
                    double roughness=-.1+.3*((bits>>>36)&65535)/65536.;
                    index=(Math.abs(volume)>threshold?2:volume>roughness?0:1)+(u<.05?3:0);
                }
                case "vertical_band" -> index=(int)(y/5.0+field.getValue(x*6,y*13,z*6)*1.5);
                default -> {
                    double value=switch(selector){
                        case "threshold_condition" -> source.eval(x*sx,z*sz);
                        case "volume_threshold_condition" -> source.eval(x*sx,y*sy,z*sz);
                        case "rough_noise_condition" -> field.getValue(x,y,z);
                        default -> throw new IllegalArgumentException(selector);
                    };
                    if(value+jitter<threshold || value+jitter>upper) return null;
                    index=0;
                }
            }
            return choices.get(Math.floorMod(index,choices.size())).tryApply(x,y,z);
        };
    }
}
