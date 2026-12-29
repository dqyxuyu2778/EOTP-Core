package dev.eotp.core.dimension.end;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class CrystalGrassFeature extends Feature<NoneFeatureConfiguration> {
    private final java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> vegetation;
    private final float maxRadius;
    public CrystalGrassFeature() { this(CrystalMountainBlocks.GRASS, 8); }
    public CrystalGrassFeature(java.util.function.Supplier<? extends net.minecraft.world.level.block.Block> vegetation, float maxRadius) {
        super(NoneFeatureConfiguration.CODEC);
        this.vegetation = vegetation;
        this.maxRadius = maxRadius;
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        var world=ctx.level();
        var random=ctx.random();
        var center=ctx.origin();
        if(!world.isEmptyBlock(center) || !CrystalMountainBlocks.isEndStone(world.getBlockState(center.below())))
            center=world.getHeightmapPos(Heightmap.Types.WORLD_SURFACE,center);
        if(center.getY()<5 || !CrystalMountainBlocks.isEndStone(world.getBlockState(center.below()))) return false;
        float radius=Mth.randomBetween(random,maxRadius * 0.5F,maxRadius);
        int attempts=Mth.floor(radius*radius*Mth.randomBetween(random,1.5F,3F));
        var plant=vegetation.get().defaultBlockState();
        var pos=new BlockPos.MutableBlockPos();
        boolean placed=false;
        for(int i=0;i<attempts;i++) {
            float spread=radius*Mth.sqrt(random.nextFloat());
            float angle=random.nextFloat()*Mth.TWO_PI;
            pos.set(center.getX()+spread*Mth.cos(angle),center.getY()+5,center.getZ()+spread*Mth.sin(angle));
            int steps=0;
            while(steps<11 && world.isEmptyBlock(pos.below())) { pos.move(Direction.DOWN); steps++; }
            if(steps<=10 && world.isEmptyBlock(pos) && plant.canSurvive(world,pos)) placed |= world.setBlock(pos,plant,2);
        }
        return placed;
    }
}
