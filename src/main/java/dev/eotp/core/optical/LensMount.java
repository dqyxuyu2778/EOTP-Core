package dev.eotp.core.optical;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.lpcamors.optical.blocks.optical_source.BeamHelper.BeamProperties;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;

public final class LensMount extends BaseEntityBlock implements GenericOpticalSourceBlockEntity.IBeamActivator, IWrenchable {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.AXIS;
    private static final MapCodec<LensMount> CODEC = simpleCodec(LensMount::new);
    private static final VoxelShape X = box(4,0,0,12,16,16);
    private static final VoxelShape Y = box(0,4,0,16,12,16);
    private static final VoxelShape Z = box(0,0,4,16,16,12);

    public LensMount() { this(Properties.ofFullCopy(Blocks.COPPER_BLOCK).noOcclusion().strength(2.5f)); }
    private LensMount(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(AXIS,Direction.Axis.Z));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(AXIS); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var axis = (ctx.isSecondaryUseActive() ? ctx.getClickedFace() : ctx.getNearestLookingDirection()).getAxis();
        return defaultBlockState().setValue(AXIS,axis);
    }
    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return RotatedPillarBlock.rotatePillar(state,rotation);
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch(state.getValue(AXIS)) { case X -> X; case Y -> Y; case Z -> Z; };
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state) { return new LensMountEntity(pos,state); }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (MountedLens.read(stack) == null || !(level.getBlockEntity(pos) instanceof LensMountEntity mount))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide && !ItemStack.isSameItemSameComponents(mount.lens(),stack)) {
            var old = mount.replace(stack.copyWithCount(1));
            stack.consume(1,player);
            giveBack(player,old);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty() || !(level.getBlockEntity(pos) instanceof LensMountEntity mount)
                || mount.lens().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide) giveBack(player,mount.replace(ItemStack.EMPTY));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    private static void giveBack(Player p, ItemStack old) {
        if (old.isEmpty() || (p.isCreative() && p.getInventory().contains(old))) return;
        if(!p.addItem(old)) p.drop(old,false);
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!state.is(next.getBlock()) && !level.isClientSide && level.getBlockEntity(pos) instanceof LensMountEntity mount)
            popResource(level,pos,mount.lens().copy());
        super.onRemove(state,level,pos,next,moving);
    }

    @Override public boolean canReceive(Level level,BlockState state,BlockPos pos,BeamProperties beam) {
        return beam.direction().getAxis() == state.getValue(AXIS);
    }
    @Override public BeamProperties transformProperties(Level level,BlockState state,BlockPos pos,BeamProperties beam,
            GenericOpticalSourceBlockEntity source,int range) {
        if (!canReceive(level,state,pos,beam)) return null;
        var lens = level.getBlockEntity(pos) instanceof LensMountEntity mount ? MountedLens.read(mount.lens()) : null;
        return lens == null ? beam : LensBeam.through(beam, lens);
    }
    @Override public void onReceiveBeam(Level level,BlockState state,BlockPos pos,BeamProperties beam) {}
    @Override public void onUpdateBeam(Level level,BlockState state,BlockPos pos,BeamProperties beam) {}
    @Override public void onRemoveBeam(Level level,BlockState state,BlockPos pos,BeamProperties beam) {}
    @Override public AABB getNonVisibleAABB(Level level,BlockState state,BlockPos pos) { return CENTERED_OFFSET; }
}
