package dev.eotp.core.integration.fruit;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.PortalShape;
import javax.annotation.Nullable;

/** The corners may be omitted. Origin is the bottom, western or northern interior cell. */
record AppleFrame(BlockPos origin, Direction across, int width, int height) {
    private static final int MAX_W=PortalShape.MAX_WIDTH, MAX_H=PortalShape.MAX_HEIGHT;
    private static final int FILL_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SEARCH=32;
    private BlockPos cell(int u,int v) { return origin.relative(across,u).above(v); }
    private static boolean apple(ServerLevel level,BlockPos p) {
        return level.hasChunkAt(p) && level.getBlockState(p).is(FruitRealm.APPLES.get());
    }
    private static boolean open(ServerLevel level,BlockPos p) {
        return !level.isOutsideBuildHeight(p) && level.hasChunkAt(p)
                && level.getWorldBorder().isWithinBounds(p) && level.isEmptyBlock(p);
    }

    static boolean ignite(ServerLevel level,BlockPos pos) {
        if (!level.dimension().equals(FruitRealm.TWILIGHT) || !open(level,pos)) return false;
        BlockPos base=pos;
        for(int n=1;n<MAX_H && open(level,base.below());n++) base=base.below();
        if (!apple(level,base.below())) return false;
        AppleFrame frame=findEmpty(level,base,Direction.EAST);
        if(frame==null) frame=findEmpty(level,base,Direction.SOUTH);
        if (frame==null || !frame.fill(level)) return false;
        level.playSound(null,pos,SoundEvents.END_PORTAL_SPAWN,SoundSource.BLOCKS,.43f,1.45f);
        level.sendParticles(ParticleTypes.CHERRY_LEAVES,pos.getX()+.5,pos.getY()+.7,pos.getZ()+.5,14,.45,.45,.45,.03);
        return true;
    }
    @Nullable private static AppleFrame findEmpty(ServerLevel level,BlockPos base,Direction along) {
        BlockPos start=base;
        for(int i=1;i<MAX_W && open(level,start.relative(along,-1));i++) start=start.relative(along,-1);
        if(!apple(level,start.relative(along,-1))) return null;
        int w=0;
        while (w<MAX_W && open(level,start.relative(along,w))) {
            if(!apple(level,start.relative(along,w).below())) return null;
            w++;
        }
        if(w<2 || !apple(level,start.relative(along,w))) return null;
        for(int h=1;h<=MAX_H;h++) {
            var row=start.above(h);
            if(apple(level,row)) {
                if(h<3) return null;
                for(int x=1;x<w;x++) if(!apple(level,row.relative(along,x))) return null;
                return new AppleFrame(start,along,w,h);
            }
            if(!apple(level,row.relative(along,-1)) || !apple(level,row.relative(along,w))) return null;
            for(int x=0;x<w;x++) if(!open(level,row.relative(along,x))) return null;
        }
        return null;
    }
    private boolean fill(ServerLevel level) {
        var tile=FruitRealm.PORTAL.get().defaultBlockState().setValue(NetherPortalBlock.AXIS,across.getAxis());
        for(int v=0;v<height;v++) for(int u=0;u<width;u++) {
            if(!level.setBlock(cell(u,v),tile,FILL_FLAGS)) {
                // No partial portals if a particular placement is refused.
                for(int i=0;i<v*width+u;i++) {
                    BlockPos p=cell(i%width,i/width);
                    if(level.getBlockState(p).is(tile.getBlock())) level.setBlock(p,Blocks.AIR.defaultBlockState(),FILL_FLAGS);
                }
                return false;
            }
        }
        return true;
    }
    private static int surfaceY(ServerLevel target, Heightmap.Types type, int x, int z) {
        // Level#getHeight reports minBuildHeight for an unloaded destination. POI lookup alone
        // only requests EMPTY chunks, so read the actual heightmap of each sampled chunk.
        // No forced chunks or persistent tickets. The normal portal ticket covers arrival.
        return target.getChunk(x >> 4, z >> 4).getHeight(type, x & 15, z & 15) + 1;
    }
    @Nullable static BlockPos exit(ServerLevel target,BlockPos near,Direction.Axis axis) {
        var pois=target.getPoiManager();
        pois.ensureLoadedAndValid(target,near,SEARCH);
        var known=pois.getInSquare(h->h.is(FruitRealm.GATE),near,SEARCH,PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos).filter(target.getWorldBorder()::isWithinBounds)
                .filter(p->target.getBlockState(p).is(FruitRealm.PORTAL.get()))
                .min(Comparator.<BlockPos>comparingDouble(p->p.distSqr(near)).thenComparingInt(BlockPos::getY));
        if(known.isPresent()) return known.get();
        Direction along=axis==Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        // Prefer a level, dry landing, then try the perpendicular orientation before moving further.
        for(BlockPos cursor:BlockPos.spiralAround(near,12,Direction.EAST,Direction.SOUTH)) {
            if(!target.getWorldBorder().isWithinBounds(cursor)) continue;
            int y=surfaceY(target,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,cursor.getX(),cursor.getZ());
            if(y<=target.getMinBuildHeight() || y+5>=target.getMaxBuildHeight()) continue;
            var root=new BlockPos(cursor.getX(),y+1,cursor.getZ());
            var a=new AppleFrame(root,along,2,3);
            if(a.fits(target) && a.place(target,false)) return root;
            var b=new AppleFrame(root,along==Direction.EAST?Direction.SOUTH:Direction.EAST,2,3);
            if(b.fits(target) && b.place(target,false)) return root;
        }
        // Lakes and dense canopies: create a small landing above the highest existing block.
        // Never carve into a base or replace a block with an inventory.
        var edge=target.getWorldBorder();
        if (edge.getMaxX()-edge.getMinX()<8 || edge.getMaxZ()-edge.getMinZ()<8) return null;
        double cx=Math.clamp(near.getX()+.5,edge.getMinX()+4,edge.getMaxX()-4);
        double cz=Math.clamp(near.getZ()+.5,edge.getMinZ()+4,edge.getMaxZ()-4);
        var center=BlockPos.containing(cx,near.getY(),cz);
        int top=target.getMinBuildHeight()+1;
        for(int x=-2;x<=3;x++) for(int z=-2;z<=3;z++)
            top=Math.max(top,surfaceY(target,Heightmap.Types.WORLD_SURFACE,center.getX()+x,center.getZ()+z));
        if(top+5>=target.getMaxBuildHeight()) return null;
        var frame=new AppleFrame(new BlockPos(center.getX(),top+1,center.getZ()),along,2,3);
        return frame.place(target,true) ? frame.origin : null;
    }
    private boolean fits(ServerLevel level) {
        for(int u=-1;u<=width;u++) for(int depth=-1;depth<=1;depth++) {
            var p=cell(u,-1).relative(across.getClockWise(),depth);
            if(!level.getWorldBorder().isWithinBounds(p)) return false;
            var ground=level.getBlockState(p.below());
            if(!ground.isFaceSturdy(level,p.below(),Direction.UP) || !ground.getFluidState().isEmpty()) return false;
            for(int i=0;i<=(depth==0?height+1:3);i++) {
                var state=level.getBlockState(p.above(i));
                if (!state.isAir() && !state.is(Blocks.SHORT_GRASS) && !state.is(Blocks.FERN)
                        && !state.is(Blocks.TALL_GRASS) && !state.is(Blocks.SNOW)) return false;
            }
        }
        return true;
    }
    private boolean place(ServerLevel level,boolean deck) {
        Direction outward=across.getClockWise();
        int margin=deck?2:1;
        for(int u=-margin;u<width+margin;u++) for(int d=-margin;d<=margin;d++){
            BlockPos p=cell(u,-1).relative(outward,d);
            if(!level.getWorldBorder().isWithinBounds(p)) return false;
            if (deck && !level.isEmptyBlock(p)) return false;
        }
        // Keep a walkable strip on both sides of the exit. Fill only verified open space.
        for(int u=-margin;u<width+margin;u++) for(int d=-margin;d<=margin;d++) {
            var p=cell(u,-1).relative(outward,d);
            if(d!=0 || u< -1 || u>width)
                level.setBlock(p,Blocks.OAK_PLANKS.defaultBlockState(),Block.UPDATE_ALL);
        }
        for(int u=-1;u<=width;u++) for(int v=-1;v<=height;v++){
            var p=cell(u,v);
            if(u==-1 || u==width || v==-1 || v==height) level.setBlock(p,FruitRealm.APPLES.get().defaultBlockState(),Block.UPDATE_ALL);
            else if(!level.isEmptyBlock(p)) level.setBlock(p,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        }
        return fill(level);
    }
}
