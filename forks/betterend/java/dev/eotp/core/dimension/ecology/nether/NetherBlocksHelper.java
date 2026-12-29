package dev.eotp.core.dimension.ecology.nether;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import java.util.function.Predicate;
public final class NetherBlocksHelper {
    public static final Direction[] HORIZONTAL=BlocksHelper.HORIZONTAL;
    public static final TagKey<Block> GROUND=TagKey.create(Registries.BLOCK,ResourceLocation.parse("betterend:ecology/wover/surfaces/nether/terrain"));
    public static final TagKey<Block> MYCELIUM=TagKey.create(Registries.BLOCK,ResourceLocation.parse("betterend:ecology/wover/surfaces/mycelium"));
    public static boolean isNetherGround(BlockState s){return s.is(GROUND)||s.is(BlockTags.BASE_STONE_NETHER)||s.is(BlockTags.NYLIUM);}
    public static boolean isNetherrack(BlockState s){return s.is(Blocks.NETHERRACK)||s.is(BlockTags.NYLIUM);}
    public static void setWithUpdate(LevelAccessor w,BlockPos p,BlockState s){ BlocksHelper.setWithoutUpdate(w,p,s); }
    public static void setWithoutUpdate(LevelAccessor w,BlockPos p,BlockState s){ BlocksHelper.setWithoutUpdate(w,p,s); }
    public static void setWithoutUpdate(LevelAccessor w,BlockPos p,Block b){ BlocksHelper.setWithoutUpdate(w,p,b); }
    public static int upRay(LevelAccessor w,BlockPos p,int max){return BlocksHelper.upRay(w,p,max);}
    public static int downRay(LevelAccessor w,BlockPos p,int max){return BlocksHelper.downRay(w,p,max);}
    public static boolean isFree(BlockState s){return s.isAir()||s.canBeReplaced();}
    public static int blockCount(LevelAccessor w,BlockPos p,Direction dir,int max,Predicate<BlockState> filter){
        int i=0;while(i<max && filter.test(w.getBlockState(p.relative(dir,i))))i++;return i;
    }
    public static void cover(LevelAccessor w,BlockPos pos,Block ground,BlockState replacement,int radius,RandomSource r){
        for(int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++){
            if(x*x+z*z>radius*radius || r.nextInt(3)==0)continue;
            for(int y=2;y>=-2;y--){var p=pos.offset(x,y,z);if(w.getBlockState(p).is(ground)&&w.isEmptyBlock(p.above())){setWithoutUpdate(w,p,replacement);break;}}
        }
    }
    public static void setWithUpdate(LevelAccessor w,BlockPos p,BlockState s,net.minecraft.world.level.levelgen.structure.BoundingBox bounds){if(bounds.isInside(p))setWithUpdate(w,p,s);}
    public static void setWithoutUpdate(LevelAccessor w,BlockPos p,BlockState s,net.minecraft.world.level.levelgen.structure.BoundingBox bounds){if(bounds.isInside(p))setWithoutUpdate(w,p,s);}
    public static final int SET_SILENT=Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_CLIENTS;
    public static boolean isSculkLike(BlockState s){return s.is(Blocks.SCULK)||BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().contains("gloomsculk");}
    public static net.minecraft.world.level.levelgen.structure.BoundingBox decorationBounds(LevelAccessor world,BlockPos pos){return decorationBounds(world,pos,world.getMinBuildHeight()+1,world.getMaxBuildHeight()-1);}
    public static net.minecraft.world.level.levelgen.structure.BoundingBox decorationBounds(LevelAccessor world,BlockPos pos,int lo,int hi){
        int x=pos.getX() & ~15,z=pos.getZ() & ~15;
        return new net.minecraft.world.level.levelgen.structure.BoundingBox(x-16,lo,z-16,x+31,hi,z+31);
    }
    public static java.util.Optional<BlockPos> findSurfaceBelow(LevelAccessor w,BlockPos pos,int min,Predicate<BlockState> test){
        for(int y=pos.getY();y>=min;y--){var p=new BlockPos(pos.getX(),y,pos.getZ());if(test.test(w.getBlockState(p)) && isFree(w.getBlockState(p.above())))return java.util.Optional.of(p.above());}
        return java.util.Optional.empty();
    }
    public static boolean nearCity(net.minecraft.world.level.ServerLevelAccessor w,BlockPos pos,int radius){
        var registry=w.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var starts=w.getLevel().structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos(pos),s->{
            var key=registry.getKey(s);return key!=null && key.getPath().contains("nether_city");
        });
        return starts.stream().anyMatch(s->s.getBoundingBox().inflatedBy(radius).isInside(pos));
    }
    public static Block block(String id){return BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse(id)).orElseThrow(()->new IllegalArgumentException(id));}
    @SuppressWarnings("unchecked")
    static Property<String> property(Block block,String name){return (Property<String>)block.getStateDefinition().getProperty(name);}
}
