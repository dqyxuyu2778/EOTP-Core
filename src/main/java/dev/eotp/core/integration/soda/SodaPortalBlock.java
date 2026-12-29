package dev.eotp.core.integration.soda;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.BlockUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.Vec3;

final class SodaPortalBlock extends NetherPortalBlock {
    private static final MapCodec<NetherPortalBlock> CODEC = simpleCodec(SodaPortalBlock::new);
    static final IntegerProperty CELL = IntegerProperty.create("cell",0,5);
    SodaPortalBlock(Properties properties) { super(properties); }
    @Override public MapCodec<NetherPortalBlock> codec() { return CODEC; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> states) {
        super.createBlockStateDefinition(states);
        states.add(CELL);
    }
    @Override protected void randomTick(BlockState s, ServerLevel l, BlockPos pos, RandomSource r) {}
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos p) {
        var axis=state.getValue(AXIS);
        if (side.getAxis().isHorizontal() && side.getAxis()!=axis) return state;
        int index=state.getValue(CELL), step=side.getAxisDirection().getStep();
        int u=(index&1)+(side.getAxis().isHorizontal()?step:0);
        int v=(index>>1)+(side.getAxis().isVertical()?step:0);
        boolean ok = u<0 || u>=2 || v<0 || v>=3 ? other.is(SodaRealm.FRAME.get())
                : other.is(this) && other.getValue(AXIS)==axis && other.getValue(CELL)==2*v+u;
        return ok ? state : Blocks.AIR.defaultBlockState();
    }
    @Override public boolean skipRendering(BlockState s, BlockState next, Direction face) {
        return next.is(this) && s.getValue(AXIS)==next.getValue(AXIS) || super.skipRendering(s,next,face);
    }
    @Override public void animateTick(BlockState s,Level l,BlockPos pos,RandomSource r) {
        if (r.nextInt(4)!=0) return;
        boolean x=s.getValue(AXIS)==Direction.Axis.X;
        double u=r.nextDouble(), a=r.nextBoolean()?.135:-.135;
        l.addParticle(r.nextBoolean()?ParticleTypes.END_ROD:ParticleTypes.WAX_ON,
                pos.getX()+(x?u:.5+a),pos.getY()+r.nextDouble(),pos.getZ()+(x?.5+a:u),
                x?0:a*.08,.021+r.nextDouble()*.015,x?a*.08:0);
    }
    @Nullable @Override public DimensionTransition getPortalDestination(ServerLevel from, Entity entity, BlockPos pos) {
        SodaGate entry=SodaGate.read(from,pos);
        if (entry==null) return null;
        SodaRoutes routes=SodaRoutes.of(from);
        var source=new SodaRoutes.Address(from.dimension(),entry.origin());
        var linked=routes.target(source);
        var dest=linked!=null ? linked.dimension() : source.soda()?SodaRealm.FRUIT:SodaRealm.KEY;
        var target=from.getServer().getLevel(dest);
        if (target==null && source.soda()) target=from.getServer().overworld();
        if (target==null || target==from) return null;
        var preferred=linked!=null?linked.pos():entry.origin();
        var near=target.getWorldBorder().clampToBounds(preferred.getX(),preferred.getY(),preferred.getZ());
        var exit=SodaGate.exit(target,near,entry.across(),routes,source,linked!=null);
        if (exit==null) return null;
        // The six sprites have different states. Use the known rectangle rather than an equality flood fill.
        var axis=entry.across().getAxis();
        var relative=entity.getRelativePortalPosition(axis,new BlockUtil.FoundRectangle(entry.origin(),2,3));
        var dims=entity.getDimensions(entity.getPose());
        boolean turn=axis!=exit.across().getAxis();
        var v=entity.getDeltaMovement();
        double u=dims.width()*.5+(2-dims.width())*relative.x;
        double y=(3-dims.height())*relative.y, normal=.5+relative.z;
        boolean alongX=exit.across().getAxis()==Direction.Axis.X;
        Vec3 arrival=Vec3.atLowerCornerOf(exit.origin()).add(alongX?u:normal,y,alongX?normal:u);
        Vec3 safe=PortalShape.findCollisionFreePosition(arrival,target,entity,dims);
        routes.pair(source,new SodaRoutes.Address(target.dimension(),exit.origin()));
        return new DimensionTransition(target,safe,turn?new Vec3(v.z,v.y,-v.x):v,
                entity.getYRot()+(turn?90:0),entity.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }
}
