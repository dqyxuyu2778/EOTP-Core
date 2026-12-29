package dev.eotp.moreplanets;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Original Fronos harvest/soil/jelly behaviors adapted to native block lifecycles. */
public final class FronosHarvest {
    private FronosHarvest() {}
    private static final String[] JELLIES = {"grape", "raspberry", "strawberry", "berry", "lime", "orange", "green", "lemon"};
    private static final int[] COLORS = {0xE64DC9, 0xFA4470, 0xF76667, 0x7A2FC6, 0xC5FE88, 0xFF9020, 0x2F972F, 0xB7DD43};
    private static final String[] CANDIES = {"red", "green", "blue", "orange", "pink", "yellow", "purple", "rainbow"};
    public static void register(IEventBus bus) {
        MorePlanets.block("fronos_farmland", () -> new FronosFarmland(BlockBehaviour.Properties.ofFullCopy(Blocks.FARMLAND)));
        MorePlanets.block("large_wheat", () -> new LargeWheat(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS)));
        var lily = MorePlanets.BLOCKS.<Block>register("fronos_lily_pad", () -> new WaterlilyBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.LILY_PAD).sound(PlanetSounds.LILY)));
        MorePlanets.CONTENT.put("fronos_lily_pad", lily);
        MorePlanets.ITEMS.register("fronos_lily_pad", () -> new PlaceOnWaterBlockItem(lily.get(), new Item.Properties()));
        for (int i = 0; i < JELLIES.length; i++) {
            final int color = COLORS[i];
            MorePlanets.block(JELLIES[i] + "_jelly_block", () -> new JellyBlock(color, BlockBehaviour.Properties.ofFullCopy(Blocks.SLIME_BLOCK).sound(PlanetSounds.JELLY)));
        }
        for (String color : CANDIES) {
            MorePlanets.block(color + "_candy_cane", () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHITE_WOOL).strength(.55F, 3F)));
        }
        NeoForge.EVENT_BUS.addListener(FronosHarvest::till);
        bus.addListener(FronosHarvest::setup);
    }
    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            FireBlock fire = (FireBlock) Blocks.FIRE;
            fire.setFlammable(MorePlanets.CONTENT.get("large_wheat").get(), 60, 100);
            for (String color : CANDIES) fire.setFlammable(MorePlanets.CONTENT.get(color + "_candy_cane").get(), 60, 100);
        });
    }
    private static void till(BlockEvent.BlockToolModificationEvent event) {
        var context = event.getContext();
        if (event.getItemAbility() != ItemAbilities.HOE_TILL || !context.getItemInHand().canPerformAction(ItemAbilities.HOE_TILL)
                || context.getClickedFace() == Direction.DOWN || !context.getLevel().isEmptyBlock(context.getClickedPos().above())) return;
        var state = event.getState();
        if (state.is(MorePlanets.CONTENT.get("fronos_coarse_dirt").get())) event.setFinalState(MorePlanets.CONTENT.get("fronos_dirt").get().defaultBlockState());
        else if (state.is(MorePlanets.CONTENT.get("fronos_grass_block").get()) || state.is(MorePlanets.CONTENT.get("fronos_dirt").get()))
            event.setFinalState(MorePlanets.CONTENT.get("fronos_farmland").get().defaultBlockState());
    }
    public static final class FronosFarmland extends FarmBlock {
        public static final MapCodec<FarmBlock> CODEC = simpleCodec(FronosFarmland::new);
        public FronosFarmland(Properties props) { super(props); }
        @Override public MapCodec<FarmBlock> codec() { return CODEC; }
        private BlockState dirt() { return MorePlanets.CONTENT.get("fronos_dirt").get().defaultBlockState(); }
        private void revert(Entity entity, BlockState state, Level level, BlockPos pos) {
            var replacement = Block.pushEntitiesUp(state, dirt(), level, pos);
            level.setBlockAndUpdate(pos, replacement);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, replacement));
        }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? defaultBlockState() : dirt();
        }
        @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!state.canSurvive(level, pos)) revert(null, state, level, pos);
        }
        @Override protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!level.isAreaLoaded(pos, 4)) return;
            boolean wet = level.isRainingAt(pos.above()) || FarmlandWaterManager.hasBlockWaterTicket(level, pos);
            if (!wet) for (BlockPos water : BlockPos.betweenClosed(pos.offset(-4,0,-4),pos.offset(4,1,4))) {
                if (state.canBeHydrated(level, pos, level.getFluidState(water), water)) { wet = true; break; }
            }
            // Original moisture was binary. Use the native property's endpoints for crop compatibility.
            if (wet) {
                if (state.getValue(MOISTURE) != MAX_MOISTURE) level.setBlock(pos,state.setValue(MOISTURE,MAX_MOISTURE),2);
            } else if (state.getValue(MOISTURE) > 0) level.setBlock(pos,state.setValue(MOISTURE,0),2);
            else if (!(level.getBlockState(pos.above()).getBlock() instanceof BushBlock) && !level.getBlockState(pos.above()).is(BlockTags.MAINTAINS_FARMLAND)) revert(null,state,level,pos);
        }
        @Override public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
            if (!level.isClientSide && CommonHooks.onFarmlandTrample(level,pos,dirt(),distance,entity)) revert(entity,state,level,pos);
            entity.causeFallDamage(distance,1F,level.damageSources().fall());
        }
    }
    public static final class LargeWheat extends DoublePlantBlock {
        public static final MapCodec<DoublePlantBlock> CODEC = simpleCodec(LargeWheat::new);
        public LargeWheat(Properties props) { super(props); }
        @Override public MapCodec<DoublePlantBlock> codec() { return CODEC; }
        @Override protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) { return state.is(ForestryContent.FRONOS_SOIL); }
    }
    public static final class JellyBlock extends SlimeBlock {
        public static final MapCodec<SlimeBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.INT.fieldOf("color").forGetter(block -> ((JellyBlock) block).color), propertiesCodec()).apply(instance,JellyBlock::new));
        private final int color;
        public JellyBlock(int color, Properties props) { super(props); this.color = color; }
        @Override public MapCodec<SlimeBlock> codec() { return CODEC; }
        @Override public Integer getBeaconColorMultiplier(BlockState state, LevelReader level, BlockPos pos, BlockPos beaconPos) { return 0xFF000000 | color; }
        @Override public boolean isStickyBlock(BlockState state) { return true; }
        @Override public boolean canStickTo(BlockState state, BlockState other) { return !other.is(Blocks.HONEY_BLOCK); }
    }
}
