package dev.eotp.core.dimension.end;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.feature.*;
public final class IceStarFeature extends Feature<IceStarFeatureConfig> {
    public IceStarFeature() {super(IceStarFeatureConfig.CODEC);}
    @Override public boolean place(FeaturePlaceContext<IceStarFeatureConfig> ctx) {
        var r = ctx.random();
        var config = ctx.config();
        var size = Mth.randomBetween(r,config.minSize,config.maxSize);
        int count = Mth.nextInt(r,config.minCount,config.maxCount);
        int x = ctx.origin().getX() & ~15, z = ctx.origin().getZ() & ~15;
        var center = new BlockPos(x+r.nextInt(16),Mth.nextInt(r,32,128),z+r.nextInt(16));
        var bounds = new net.minecraft.world.level.levelgen.structure.BoundingBox(x-16,ctx.level().getMinBuildHeight(),z-16,x+31,ctx.level().getMaxBuildHeight()-1,z+31);
        return IceStar.generate(ctx.level(),center,size,count,r.nextLong(),bounds);
    }
}
