package dev.eotp.core.integration.fruit;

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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.Vec3;

/** Retains vanilla contact, portal delay game rules, cooldown, relative position and portal tickets.
 *  Only the apple border and the dimension pair differ. No nether mobs or shared nether POIs. */
public final class FruitPortalBlock extends NetherPortalBlock {
    private static final MapCodec<NetherPortalBlock> FRUIT_CODEC=simpleCodec(FruitPortalBlock::new);
    FruitPortalBlock(Properties properties) { super(properties); }
    @Override public MapCodec<NetherPortalBlock> codec() { return FRUIT_CODEC; }
    @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random) {}
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState next, LevelAccessor level,
                                                BlockPos pos, BlockPos nextPos) {
        Direction.Axis axis=state.getValue(AXIS);
        if(side.getAxis().isHorizontal() && side.getAxis()!=axis) return state;
        // A hole in a vertical edge, top, bottom or interior propagates to the rest of the sheet.
        return next.is(FruitRealm.APPLES.get()) || (next.is(this) && next.getValue(AXIS)==axis)
                ? state : Blocks.AIR.defaultBlockState();
    }
    @Override public boolean skipRendering(BlockState state, BlockState neighbor, Direction face) {
        return neighbor.is(this) && state.getValue(AXIS)==neighbor.getValue(AXIS) || super.skipRendering(state,neighbor,face);
    }
    @Override public void animateTick(BlockState state,Level level,BlockPos pos,RandomSource random) {
        if(random.nextInt(5)!=0) return;
        boolean alongX = state.getValue(AXIS)==Direction.Axis.X;
        double u=random.nextDouble(), side=random.nextBoolean()?.09:-.09;
        level.addParticle(random.nextInt(5)==0?ParticleTypes.CHERRY_LEAVES:ParticleTypes.END_ROD,
                pos.getX()+(alongX?u:.5+side),pos.getY()+random.nextDouble(),pos.getZ()+(alongX?.5+side:u),
                alongX?0:side*.27,.014+random.nextDouble()*.024,alongX?side*.27:0);
    }
    private static BlockUtil.FoundRectangle bounds(ServerLevel level,BlockPos pos,BlockState state) {
        return BlockUtil.getLargestRectangleAround(pos,state.getValue(AXIS),PortalShape.MAX_WIDTH,
                Direction.Axis.Y,PortalShape.MAX_HEIGHT,p->level.getBlockState(p)==state);
    }
    @Nullable @Override public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        if(!level.dimension().equals(FruitRealm.TWILIGHT) && !level.dimension().equals(FruitRealm.FRUIT)) return null;
        var to=level.getServer().getLevel(level.dimension().equals(FruitRealm.TWILIGHT)?FruitRealm.FRUIT:FruitRealm.TWILIGHT);
        if(to==null) return null;
        var source=level.getBlockState(pos);
        if(!source.is(this)) return null;
        var axis=source.getValue(AXIS);
        var relative=entity.getRelativePortalPosition(axis,bounds(level,pos,source));
        var near=to.getWorldBorder().clampToBounds(entity.getX(),entity.getY(),entity.getZ());
        var exit=AppleFrame.exit(to,near,axis);
        if(exit==null) return null;
        var out=to.getBlockState(exit);
        if(!out.is(this)) return null;
        var rect=bounds(to,exit,out);
        var outAxis=out.getValue(AXIS);
        var dims=entity.getDimensions(entity.getPose());
        var v=entity.getDeltaMovement();
        boolean turn=axis!=outAxis;
        var velocity=turn?new Vec3(v.z,v.y,-v.x):v;
        double u=dims.width()*.5+(rect.axis1Size-dims.width())*relative.x;
        double y=(rect.axis2Size-dims.height())*relative.y, normal=.5+relative.z;
        Vec3 arrival=Vec3.atLowerCornerOf(rect.minCorner).add(outAxis==Direction.Axis.X?u:normal,y,
                outAxis==Direction.Axis.X?normal:u);
        Vec3 safe=PortalShape.findCollisionFreePosition(arrival,to,entity,dims);
        return new DimensionTransition(to,safe,velocity,entity.getYRot()+(turn?90:0),entity.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND.then(DimensionTransition.PLACE_PORTAL_TICKET));
    }
}
