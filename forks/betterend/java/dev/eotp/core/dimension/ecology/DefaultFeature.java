package dev.eotp.core.dimension.ecology;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
public abstract class DefaultFeature extends Feature<NoneFeatureConfiguration> {
    public static final BlockState WATER = Blocks.WATER.defaultBlockState();
    public static final BlockState AIR = Blocks.AIR.defaultBlockState();
    public static net.minecraft.core.BlockPos getPosOnSurface(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos pos) {
        return level.getHeightmapPos(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,pos);
    }
    public static net.minecraft.core.BlockPos getPosOnSurfaceWG(net.minecraft.world.level.WorldGenLevel level, net.minecraft.core.BlockPos pos) {return getPosOnSurface(level,pos);}
    public static int getYOnSurface(net.minecraft.world.level.WorldGenLevel world,int x,int z){return world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE_WG,x,z);}
    public static net.minecraft.core.BlockPos getPosOnSurfaceRaycast(net.minecraft.world.level.WorldGenLevel world,net.minecraft.core.BlockPos start,int depth){
        var pos=start;
        for(int i=0;i<depth && world.isEmptyBlock(pos);i++)pos=pos.below();
        return pos.above();
    }
    protected DefaultFeature() { super(NoneFeatureConfiguration.CODEC); }
}
