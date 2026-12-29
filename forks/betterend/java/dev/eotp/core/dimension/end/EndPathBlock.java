package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DirtPathBlock;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent.BlockToolModificationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;

/** A BetterEnd path that reverts to the terrain block from which it was made. */
public class EndPathBlock extends DirtPathBlock {
    private static final Map<ResourceLocation, DeferredBlock<EndPathBlock>> PATHS = new LinkedHashMap<>();
    private final ResourceLocation source;
    public static void register() {
        for (String name : "end_mycelium end_moss chorus_nylium cave_moss crystal_moss shadow_grass pink_moss amber_moss jungle_moss sangnum rutiscus".split(" ")) {
            String prefix = switch (name) {
                case "end_moss","crystal_moss","sangnum","rutiscus" -> "betterend/";
                default -> "betterend/basic/";
            };
            var soil=ForkContent.id(prefix+name);
            var path = ForkContent.BLOCKS.register("betterend/"+name+"_path", () -> new EndPathBlock(soil));
            ForkContent.ITEMS.registerSimpleBlockItem(path);
            PATHS.put(soil, path);
        }
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(EndPathBlock::flatten);
    }

    private static void flatten(BlockToolModificationEvent event) {
        if (event.getItemAbility() != ItemAbilities.SHOVEL_FLATTEN || event.getFinalState() != null ||
                event.getContext().getClickedFace() == Direction.DOWN) return;
        var target = PATHS.get(BuiltInRegistries.BLOCK.getKey(event.getState().getBlock()));
        if (target != null && event.getLevel().isEmptyBlock(event.getPos().above()))
            event.setFinalState(target.get().defaultBlockState());
    }

    public EndPathBlock(ResourceLocation source) {
        super(Properties.ofFullCopy(Blocks.END_STONE).isViewBlocking((s,l,pos) -> false));
        this.source = source;
    }

    private BlockState revertedState() {
        return BuiltInRegistries.BLOCK.get(source).defaultBlockState();
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return !above.isSolid() || above.getBlock() instanceof FenceGateBlock;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return !defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos())
                ? Block.pushEntitiesUp(defaultBlockState(), revertedState(), context.getLevel(), context.getClickedPos())
                : super.getStateForPlacement(context);
    }

    @Override
    public BlockState updateShape(
            BlockState state,
            Direction direction,
            BlockState neighbour,
            LevelAccessor level,
            BlockPos pos,
            BlockPos neighbourPos
    ) {
        if (direction == Direction.UP && !state.canSurvive(level, pos)) {
            level.scheduleTick(pos, this, 1);
        }
        return super.updateShape(state, direction, neighbour, level, pos, neighbourPos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState reverted = Block.pushEntitiesUp(state, revertedState(), level, pos);
        level.setBlockAndUpdate(pos, reverted);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(null, reverted));
    }
}
