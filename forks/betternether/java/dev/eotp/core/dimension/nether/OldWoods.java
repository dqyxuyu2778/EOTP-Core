package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.ForkContent;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;

public final class OldWoods {
    public static final DeferredBlock<Mycelium> MYCELIUM = ForkContent.BLOCKS.register("betternether/nether_mycelium", Mycelium::new);
    public static final DeferredBlock<Vine> BLACK = ForkContent.BLOCKS.register("betternether/black_vine", () -> new Vine(0, 27));
    public static final DeferredBlock<Vine> GOLD = ForkContent.BLOCKS.register("betternether/golden_vine", () -> new Vine(15, 29));

    public static final class Mycelium extends Block {
        public static final BooleanProperty BLUE = BooleanProperty.create("blue");
        Mycelium() {
            super(Properties.ofFullCopy(Blocks.NETHERRACK));
            registerDefaultState(defaultBlockState().setValue(BLUE, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(BLUE); }
        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            level.addParticle(ParticleTypes.MYCELIUM, pos.getX()+random.nextDouble(), pos.getY()+1.1, pos.getZ()+random.nextDouble(), 0, 0, 0);
        }
    }

    public static final class Vine extends Block implements BonemealableBlock {
        private static final BooleanProperty BOTTOM = BooleanProperty.create("bottom");
        private final int maximum;
        Vine(int light, int maximum) {
            super(Properties.ofFullCopy(Blocks.WEEPING_VINES).randomTicks().lightLevel(s -> light));
            this.maximum = maximum;
            registerDefaultState(defaultBlockState().setValue(BOTTOM, true));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(BOTTOM); }
        @Override protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
            var above = level.getBlockState(pos.above());
            return above.is(this) || above.isFaceSturdy(level, pos.above(), Direction.DOWN);
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(BOTTOM, !ctx.getLevel().getBlockState(ctx.getClickedPos().below()).is(this));
        }
        @Override protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos next) {
            if (dir == Direction.UP && !canSurvive(state, level, pos)) return Blocks.AIR.defaultBlockState();
            return dir == Direction.DOWN ? state.setValue(BOTTOM, !neighbor.is(this)) : state;
        }
        private BlockPos nextGrowth(LevelReader level, BlockPos pos) {
            BlockPos tip = pos;
            while (level.getBlockState(tip.below()).is(this)) tip = tip.below();
            if (!level.isEmptyBlock(tip.below()) || level.isOutsideBuildHeight(tip.below())) return null;
            BlockPos above = tip;
            for (int length = 0; length < maximum; length++, above = above.above())
                if (!level.getBlockState(above).is(this)) return tip.below();
            return null;
        }
        @Override public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) { return nextGrowth(level, pos) != null; }
        @Override public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) { return true; }
        @Override public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
            var next = nextGrowth(level,pos);
            if (next != null) level.setBlockAndUpdate(next, defaultBlockState());
        }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(BOTTOM) && random.nextInt(8) == 0) performBonemeal(level,random,pos,state);
        }
    }

    public static void register(IEventBus bus) {
        List.of(MYCELIUM,BLACK,GOLD).forEach(ForkContent.ITEMS::registerSimpleBlockItem);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS)
                List.of(MYCELIUM,BLACK,GOLD).forEach(block -> e.accept(block.get()));
        });
    }
}
