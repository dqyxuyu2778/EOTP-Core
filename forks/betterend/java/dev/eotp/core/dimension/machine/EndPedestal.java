package dev.eotp.core.dimension.machine;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

public class EndPedestal extends Block implements EntityBlock, BlockUIMenuType.BlockUI {
    static final EnumProperty<PedestalState> STATE = EnumProperty.create("state", PedestalState.class);
    final boolean center;
    private static final VoxelShape SHAPE_DEFAULT, SHAPE_COLUMN, SHAPE_PILLAR, SHAPE_PEDESTAL_TOP, SHAPE_COLUMN_TOP, SHAPE_BOTTOM;
    private static final VoxelShape EYE_BOTTOM = Shapes.or(box(0,0,0,16,3,16),box(2,3,2,14,4,14),box(3,4,3,13,13,13),box(1,13,1,15,15,15),box(4,15,4,12,16,12));
    private static final VoxelShape EYE_TOP = Shapes.or(box(3,0,3,13,9,13),box(1,9,1,15,11,15),box(4,11,4,12,12,12));

    EndPedestal(Block parent, boolean center) {
        super(Properties.ofFullCopy(parent).noOcclusion());
        this.center = center;
        registerDefaultState(defaultBlockState().setValue(STATE, PedestalState.DEFAULT));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(STATE); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new EndPedestalEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !center || type != EndPedestals.ENTITY.get()) return null;
        return (world,pos,block,entity) -> ((EndPedestalEntity)entity).tickRitual();
    }

    private BlockState layout(BlockState state, LevelAccessor world, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState upper = world.getBlockState(above);
        boolean over = upper.getBlock() instanceof EndPedestal;
        boolean under = world.getBlockState(pos.below()).getBlock() instanceof EndPedestal;
        boolean capped = upper.isFaceSturdy(world, above, Direction.DOWN) || upper.is(BlockTags.WALLS);
        PedestalState shape;
        if (over) shape = under ? PedestalState.PILLAR : PedestalState.BOTTOM;
        else if (capped) shape = under ? PedestalState.COLUMN_TOP : PedestalState.COLUMN;
        else shape = under ? PedestalState.PEDESTAL_TOP : PedestalState.DEFAULT;
        return state.setValue(STATE, shape);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) { return layout(defaultBlockState(), ctx.getLevel(), ctx.getClickedPos()); }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other, LevelAccessor level, BlockPos pos, BlockPos next) {
        return side.getAxis() == Direction.Axis.Y ? layout(state, level, pos) : state;
    }
    static boolean open(BlockState state) {
        return state.getBlock() instanceof EndPedestal && (state.getValue(STATE) == PedestalState.DEFAULT || state.getValue(STATE) == PedestalState.PEDESTAL_TOP);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && (!next.is(this) || open(state) && !open(next))
                && level.getBlockEntity(pos) instanceof EndPedestalEntity pedestal && !pedestal.item().isEmpty()) {
            ItemStack old = pedestal.item();
            pedestal.store(ItemStack.EMPTY);
            popResource(level, pos.above(), old);
        }
        super.onRemove(state,level,pos,next,moving);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level world, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!open(state) || !(world.getBlockEntity(pos) instanceof EndPedestalEntity be)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (held.isEmpty() || (center && player.isSecondaryUseActive())) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!world.isClientSide) {
            if (!be.item().isEmpty()) return retrieve(be, player) ? ItemInteractionResult.CONSUME : ItemInteractionResult.FAIL;
            be.store(held.copyWithCount(1));
            held.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(world.isClientSide);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!open(state) || !(level.getBlockEntity(pos) instanceof EndPedestalEntity be)) return InteractionResult.PASS;
        if (!level.isClientSide) {
            if (center && (be.item().isEmpty() || player.isSecondaryUseActive())) BlockUIMenuType.openUI((ServerPlayer)player, pos);
            else if (!retrieve(be, player)) return InteractionResult.FAIL;
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static boolean retrieve(EndPedestalEntity be, Player player) {
        if (be.item().isEmpty() || !player.addItem(be.item().copy())) return false;
        be.store(ItemStack.EMPTY);
        return true;
    }

    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState state, Level world, BlockPos pos) {
        return world.getBlockEntity(pos) instanceof EndPedestalEntity be && !be.item().isEmpty() ? 15 : 0;
    }
    @Override public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) { return InfusionBook.create(holder); }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(STATE)) {
            case DEFAULT -> center ? EYE_BOTTOM : SHAPE_DEFAULT;
            case PEDESTAL_TOP -> center ? EYE_TOP : SHAPE_PEDESTAL_TOP;
            case COLUMN -> SHAPE_COLUMN;
            case COLUMN_TOP -> SHAPE_COLUMN_TOP;
            case BOTTOM -> SHAPE_BOTTOM;
            case PILLAR -> SHAPE_PILLAR;
        };
    }
    public enum PedestalState implements StringRepresentable {
        PEDESTAL_TOP("pedestal_top"),
        COLUMN_TOP("column_top"),
        BOTTOM("bottom"),
        PILLAR("pillar"),
        COLUMN("column"),
        DEFAULT("default");

        private final String name;

        PedestalState(String name) {
            this.name = name;
        }

        @Override
        public String getSerializedName() {
            return this.name;
        }

        @Override
        public String toString() {
            return this.name;
        }
    }
    static {
        VoxelShape basinUp = Block.box(2, 3, 2, 14, 4, 14);
        VoxelShape basinDown = Block.box(0, 0, 0, 16, 3, 16);
        VoxelShape columnTopUp = Block.box(1, 14, 1, 15, 16, 15);
        VoxelShape columnTopDown = Block.box(2, 13, 2, 14, 14, 14);
        VoxelShape pedestalTop = Block.box(1, 8, 1, 15, 10, 15);
        VoxelShape pedestalDefault = Block.box(1, 12, 1, 15, 14, 15);
        VoxelShape pillar = Block.box(3, 0, 3, 13, 8, 13);
        VoxelShape pillarDefault = Block.box(3, 0, 3, 13, 12, 13);
        VoxelShape columnTop = Shapes.or(columnTopDown, columnTopUp);
        VoxelShape basin = Shapes.or(basinDown, basinUp);
        SHAPE_PILLAR = Block.box(3, 0, 3, 13, 16, 13);
        SHAPE_DEFAULT = Shapes.or(basin, pillarDefault, pedestalDefault);
        SHAPE_PEDESTAL_TOP = Shapes.or(pillar, pedestalTop);
        SHAPE_COLUMN_TOP = Shapes.or(SHAPE_PILLAR, columnTop);
        SHAPE_COLUMN = Shapes.or(basin, SHAPE_PILLAR, columnTop);
        SHAPE_BOTTOM = Shapes.or(basin, SHAPE_PILLAR);
    }

}
