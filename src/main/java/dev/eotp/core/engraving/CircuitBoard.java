package dev.eotp.core.engraving;

import com.mojang.serialization.MapCodec;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

final class CircuitBoard extends BaseEntityBlock {
    final CircuitPattern design;
    private final VoxelShape outline;

    CircuitBoard(CircuitPattern design, Properties properties) {
        super(properties);
        this.design = design;
        outline = switch (design.plate()) {
            case SHORT -> box(2, 0, 3.25, 14, 4.25, 12.75);
            case COMPACT -> box(3.5, 0, 3.25, 12.5, 4.25, 12.75);
            case NARROW -> box(3.5, 0, 1.125, 12.5, 4.25, 14.875);
            case STANDARD -> box(2, 0, 1.125, 14, 4.25, 14.875);
        };
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return simpleCodec(p -> new CircuitBoard(design, p)); }
    @Override public Item asItem() { return Circuits.item(design.board()); }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) { return outline; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new CircuitBoardEntity(pos, state); }
    @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }
    @Override protected BlockState updateShape(BlockState state, Direction side, BlockState other,
                                               LevelAccessor level, BlockPos pos, BlockPos neighbor) {
        if (side == Direction.DOWN && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, side, other, level, pos, neighbor);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                         Player player, InteractionHand hand, BlockHitResult hit) {
        // Silicon is intentionally left to Lychee's native block_interacting handler.
        if (!stack.is(Circuits.TOOLS)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!player.mayBuild() || !level.mayInteract(player, pos)) return ItemInteractionResult.FAIL;
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof CircuitBoardEntity board) {
            if (board.trace.complete()) server.displayClientMessage(Circuits.tr("done"), true);
            else EngravingMenu.openBoard(server, hand, board);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** AE2 and add-on circuits are normal items, so only intercept the final unhandled use-on phase.
     * Core-owned printed circuits use ordinary BlockItem placement. */
    static void placeAE(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK || event.getPlayer() == null) return;
        var stack = event.getItemStack();
        var def = Circuits.external(stack);
        if (def == null) return;
        var player = event.getPlayer();
        var ctx = new BlockPlaceContext(event.getUseOnContext());
        var level = ctx.getLevel();
        var pos = ctx.getClickedPos();
        if (!player.mayBuild() || !ctx.canPlace() || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, ctx.getClickedFace(), stack)
                || level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) return;
        var state = Circuits.PLACED.get(def.key()).get().defaultBlockState();
        if (!state.canSurvive(level, pos) || !level.isUnobstructed(state, pos, CollisionContext.of(player))) return;
        if (player instanceof ServerPlayer server) {
            var snapshot = BlockSnapshot.create(level.dimension(), level, pos);
            if (!level.setBlock(pos, state, UPDATE_CLIENTS)) return;
            if (EventHooks.onBlockPlace(server, snapshot, ctx.getClickedFace())) {
                snapshot.restore();
                event.cancelWithResult(ItemInteractionResult.FAIL);
                return;
            }
            level.updateNeighborsAt(pos, state.getBlock());
            level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(server, state));
            var sound = state.getSoundType(level, pos, player);
            level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1) / 2, sound.getPitch() * .8F);
            CriteriaTriggers.PLACED_BLOCK.trigger(server, pos, stack);
            player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
            stack.consume(1, player);
        }
        event.cancelWithResult(ItemInteractionResult.sidedSuccess(level.isClientSide));
    }
}
