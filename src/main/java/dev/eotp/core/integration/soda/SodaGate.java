package dev.eotp.core.integration.soda;

import java.util.Comparator;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiRecord;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import static dev.eotp.core.integration.soda.SodaPortalBlock.CELL;

/** A two by three mural. A north/south wall grows east, an east/west wall grows south. */
record SodaGate(BlockPos origin, Direction across) {
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int SEARCH=24;
    SodaGate { origin=origin.immutable(); }
    BlockPos cell(int u,int v) { return origin.relative(across,u).above(v); }
    static boolean rim(int u,int v) { return (u<0 || u>1) != (v<0 || v>2); }
    static BlockPos root(BlockPos pos, Direction dir, int index) {
        return pos.relative(dir,-(index&1)).below(index>>1);
    }
    private boolean inside(ServerLevel level,BlockPos p) {
        return !level.isOutsideBuildHeight(p) && level.getWorldBorder().isWithinBounds(p);
    }
    private boolean formed(ServerLevel level, boolean active) {
        for (int u=-1;u<=2;u++) for (int v=-1;v<=3;v++) {
            boolean frame=rim(u,v);
            if (!frame && (u<0 || u>1)) continue; // corners are decorative
            var p=cell(u,v);
            if (!inside(level,p) || (!active && !level.hasChunkAt(p))) return false;
            var state=level.getBlockState(p);
            if (frame) {
                if (!state.is(SodaRealm.FRAME.get())) return false;
            } else if (active) {
                if (!state.is(SodaRealm.PORTAL.get()) || state.getValue(NetherPortalBlock.AXIS)!=across.getAxis()
                        || state.getValue(CELL)!=2*v+u) return false;
            } else if (!state.isAir() && !(state.getBlock() instanceof BaseFireBlock)) return false;
        }
        return true;
    }
    @Nullable static SodaGate read(ServerLevel level,BlockPos p) {
        var state=level.getBlockState(p);
        if (!state.is(SodaRealm.PORTAL.get())) return null;
        var dir=state.getValue(NetherPortalBlock.AXIS)==Direction.Axis.X?Direction.EAST:Direction.SOUTH;
        var gate=new SodaGate(root(p,dir,state.getValue(CELL)),dir);
        return gate.formed(level,true)?gate:null;
    }
    static boolean ignite(ServerLevel level,BlockPos fire) {
        if (level.getServer().getLevel(SodaRealm.KEY)==null || !(level.getBlockState(fire).getBlock() instanceof BaseFireBlock))
            return false;
        for (Direction d : new Direction[]{Direction.EAST,Direction.SOUTH}) for(int u=0;u<2;u++) {
            var gate=new SodaGate(fire.relative(d,-u),d);
            if (!gate.formed(level,false) || !gate.fill(level)) continue;
            level.playSound(null,fire,SoundEvents.FIRECHARGE_USE,SoundSource.BLOCKS,.78f,1.55f);
            level.playSound(null,fire,SoundEvents.AMETHYST_BLOCK_CHIME,SoundSource.BLOCKS,.95f,1.05f);
            level.sendParticles(ParticleTypes.WAX_ON,fire.getX()+.5,fire.getY()+1.1,fire.getZ()+.5,28,.54,.76,.54,.12);
            return true;
        }
        return false;
    }
    private boolean fill(ServerLevel level) {
        BlockState state=SodaRealm.PORTAL.get().defaultBlockState().setValue(NetherPortalBlock.AXIS,across.getAxis());
        var before=new BlockState[6];
        for (int i=0;i<6;i++) {
            var pos=cell(i&1,i>>1);
            before[i]=level.getBlockState(pos);
            if (level.setBlock(pos,state.setValue(CELL,i),FLAGS)) continue;
            for (int j=i-1;j>=0;j--) level.setBlock(cell(j&1,j>>1),before[j],FLAGS);
            return false;
        }
        return true;
    }

    @Nullable static SodaGate exit(ServerLevel target, BlockPos near, Direction across, SodaRoutes routes,
                                    SodaRoutes.Address source, boolean paired) {
        if (paired) {
            SodaGate exact=read(target,near);
            if (exact!=null && exact.origin().equals(near)) return exact;
        }
        var poi=target.getPoiManager();
        poi.ensureLoadedAndValid(target,near,SEARCH);
        var existing=poi.getInSquare(h->h.is(SodaRealm.GATE),near,SEARCH,PoiManager.Occupancy.ANY)
                .map(PoiRecord::getPos).filter(target.getWorldBorder()::isWithinBounds)
                .filter(pos -> {
                    var state=target.getBlockState(pos);
                    if (!state.is(SodaRealm.PORTAL.get()) || state.getValue(CELL)!=0) return false;
                    var opposite=routes.target(new SodaRoutes.Address(target.dimension(),pos));
                    return opposite==null || opposite.equals(source);
                }).sorted(Comparator.comparingDouble(p->p.distSqr(near)))
                .map(pos->read(target,pos)).filter(java.util.Objects::nonNull).findFirst();
        if (existing.isPresent()) return existing.get();
        Direction alternate=across==Direction.EAST?Direction.SOUTH:Direction.EAST;
        for (BlockPos p:BlockPos.spiralAround(near,12,Direction.EAST,Direction.SOUTH)) {
            if (!target.getWorldBorder().isWithinBounds(p)) continue;
            int floor=surface(target,p,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);
            if (target.dimensionType().hasCeiling()) {
                int roof=target.getMinBuildHeight()+target.dimensionType().logicalHeight();
                for (int y=Math.min(roof-6,near.getY()+12);y>Math.max(target.getMinBuildHeight(),near.getY()-20);y--) {
                    BlockPos at=new BlockPos(p.getX(),y,p.getZ());
                    if (!target.isEmptyBlock(at) || !target.getBlockState(at.below()).isFaceSturdy(target,at.below(),Direction.UP)) continue;
                    floor=y;break;
                }
                if (floor+5>=roof) continue;
            }
            if (floor<=target.getMinBuildHeight() || floor+5>=target.getMaxBuildHeight()) continue;
            var start=new BlockPos(p.getX(),floor+1,p.getZ());
            var a=new SodaGate(start,across);
            if (a.place(target,false)) return a;
            var b=new SodaGate(start,alternate);
            if (b.place(target,false)) return b;
        }
        // Over lakes and steep banks place a dry landing above the entire footprint. Never excavate a base.
        if (target.dimensionType().hasCeiling()) return null;
        var edge=target.getWorldBorder();
        if (edge.getMaxX()-edge.getMinX()<9 || edge.getMaxZ()-edge.getMinZ()<9) return null;
        var center=BlockPos.containing(Math.clamp(near.getX()+.5,edge.getMinX()+4,edge.getMaxX()-4),near.getY(),
                Math.clamp(near.getZ()+.5,edge.getMinZ()+4,edge.getMaxZ()-4));
        int h=target.getMinBuildHeight()+1;
        for (int u=-2;u<=3;u++) for (int d=-2;d<=3;d++)
            h=Math.max(h,surface(target,center.offset(u,0,d),Heightmap.Types.WORLD_SURFACE));
        if (h<=target.getMinBuildHeight()+2) h=Math.clamp(near.getY(),target.getMinBuildHeight()+8,target.getMaxBuildHeight()-7);
        var gate=new SodaGate(new BlockPos(center.getX(),h+1,center.getZ()),across);
        return gate.place(target,true)?gate:null;
    }
    private static int surface(ServerLevel l,BlockPos p,Heightmap.Types type) {
        return l.getChunk(p.getX()>>4,p.getZ()>>4).getHeight(type,p.getX()&15,p.getZ()&15)+1;
    }
    private boolean place(ServerLevel level,boolean deck) {
        var depth=across.getClockWise();
        int margin=deck?2:1;
        for (int u=-margin;u<2+margin;u++) for (int d=-margin;d<=margin;d++) {
            var p=cell(u,-1).relative(depth,d);
            if (!inside(level,p) || !inside(level,p.above(4))) return false;
            if (!deck && (!level.getBlockState(p.below()).isFaceSturdy(level,p.below(),Direction.UP)
                    || !level.getFluidState(p.below()).isEmpty())) return false;
            for(int i=0;i<=(d==0?4:3);i++) {
                var s=level.getBlockState(p.above(i));
                if (!s.isAir() && !s.is(Blocks.SHORT_GRASS) && !s.is(Blocks.TALL_GRASS)
                        && !s.is(Blocks.FERN) && !s.is(Blocks.SNOW) && !(s.getBlock() instanceof SodaRealm.Herb)) return false;
            }
        }
        for(int u=-margin;u<2+margin;u++) for(int d=-margin;d<=margin;d++) {
            if (d!=0 || u< -1 || u>2)
                level.setBlock(cell(u,-1).relative(depth,d),Blocks.SMOOTH_RED_SANDSTONE.defaultBlockState(),Block.UPDATE_ALL);
        }
        for(int u=-1;u<=2;u++) for(int v=-1;v<=3;v++) {
            var p=cell(u,v);
            if (u==-1 || u==2 || v==-1 || v==3)
                level.setBlock(p,SodaRealm.FRAME.get().defaultBlockState(),Block.UPDATE_ALL);
            else if (!level.isEmptyBlock(p)) level.setBlock(p,Blocks.AIR.defaultBlockState(),Block.UPDATE_ALL);
        }
        return formed(level,false) && fill(level);
    }
}
