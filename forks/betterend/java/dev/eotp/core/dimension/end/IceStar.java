package dev.eotp.core.dimension.end;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import it.unimi.dsi.fastutil.longs.Long2FloatOpenHashMap;

/** Union of BetterEnd's rotated capped cones. Sample only each spike's own bounded volume. */
public final class IceStar {
    private static final double GOLDEN_ANGLE = Math.PI*(3-Math.sqrt(5));

    public static boolean generate(WorldGenLevel level, BlockPos center, float size, int count, long seed, BoundingBox clip) {
        var distance = shape(center,size,count,clip);
        BlockState inner=IceStarBlocks.ANCIENT.get().defaultBlockState(),dense=IceStarBlocks.denseIce().defaultBlockState();
        BlockState ice=IceStarBlocks.ICE.get().defaultBlockState(),snow=IceStarBlocks.snow().defaultBlockState();
        boolean placed=false;
        for(var iterator=distance.long2FloatEntrySet().fastIterator();iterator.hasNext();) {
            var cell=iterator.next(); var pos=BlockPos.of(cell.getLongKey());
            if(!level.getBlockState(pos).canBeReplaced())continue;
            long hash=net.minecraft.world.level.levelgen.RandomSupport.mixStafford13(seed ^ cell.getLongKey());
            double d=Math.sqrt(pos.distSqr(center))+cell.getFloatValue()*0.4+((hash>>>40)*0x1.0p-24)*size*0.3;
            var state=d<size*0.7 ? inner : d<size*0.9 ? dense : d<(size<7 ? size*5 : size*1.3) ? ice : snow;
            placed|=level.setBlock(pos,state,2);
        }
        return placed;
    }
    static Long2FloatOpenHashMap shape(BlockPos center,float size,int count,BoundingBox clip) {
        var distance = new Long2FloatOpenHashMap();
        distance.defaultReturnValue(0);
        double length=2*size, radius=3+(size-5)*0.2;
        for (int i=0; i<count; i++) {
            double dy=1-2.0*i/(count-1);
            double horizontal=Math.sqrt(1-dy*dy);
            double dx=-Math.cos(i*GOLDEN_ANGLE)*horizontal, dz=-Math.sin(i*GOLDEN_ANGLE)*horizontal;
            if (i==count-1) dy=1; // Upstream's antipodal rotation uses the Y axis.
            int x0=center.getX(),y0=center.getY(),z0=center.getZ();
            int xMin=Math.max(clip.minX(),Mth.floor(x0+Math.min(0,dx*length)-radius-1));
            int xMax=Math.min(clip.maxX(),Mth.ceil(x0+Math.max(0,dx*length)+radius+1));
            int yMin=Math.max(clip.minY(),Mth.floor(y0+Math.min(0,dy*length)-radius-1));
            int yMax=Math.min(clip.maxY(),Mth.ceil(y0+Math.max(0,dy*length)+radius+1));
            int zMin=Math.max(clip.minZ(),Mth.floor(z0+Math.min(0,dz*length)-radius-1));
            int zMax=Math.min(clip.maxZ(),Mth.ceil(z0+Math.max(0,dz*length)+radius+1));
            for(int x=xMin;x<=xMax;x++) for(int y=yMin;y<=yMax;y++) for(int z=zMin;z<=zMax;z++) {
                double px=x-x0,py=y-y0,pz=z-z0;
                double axis=px*dx+py*dy+pz*dz;
                double t=axis+0.5;
                if(t<=0 || t>=length)continue;
                double radial2=Math.max(0,px*px+py*py+pz*pz-axis*axis);
                double section=radius*(1-t/length);
                if(radial2>=section*section)continue;
                double side=(section-Math.sqrt(radial2))*length/Math.hypot(radius,length);
                float sdf=(float)-Math.min(Math.min(t,length-t),side);
                long id=BlockPos.asLong(x,y,z);
                if(sdf<distance.get(id))distance.put(id,sdf);
            }
        }
        return distance;
    }

}
