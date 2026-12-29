package dev.eotp.moreplanets;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.*;
import net.minecraft.sounds.*;
import net.minecraft.core.particles.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.registries.*;
public final class ChalosHarvest {
 public static final DeferredBlock<CropBlock> BERRY=MorePlanets.BLOCKS.register("cheese_spore_berry",()->new CropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CARROTS)){
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return state.is(MorePlanets.CONTENT.get("cheese_farmland").get());}
  @Override protected ItemLike getBaseSeedId(){return SEEDS.get();}
  @Override protected net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,net.minecraft.world.phys.shapes.CollisionContext context){return Block.box(0,0,0,16,2+state.getValue(AGE),16);}
  @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){if(!isMaxAge(state))return InteractionResult.PASS;if(!level.isClientSide){for(int i=0;i<2+level.random.nextInt(2);i++)Block.popResource(level,pos,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets","cheese_spore_berry"))));for(int i=0;i<1+level.random.nextInt(2);i++)Block.popResource(level,pos,new ItemStack(SEEDS.get()));level.setBlock(pos,state.setValue(AGE,0),3);}return InteractionResult.sidedSuccess(level.isClientSide);}
 });
 public static final DeferredItem<ItemNameBlockItem> SEEDS=MorePlanets.ITEMS.register("cheese_spore_seed",()->new ItemNameBlockItem(BERRY.get(),new Item.Properties()));
 public static void register(){MorePlanets.block("cheese_farmland",()->new CheeseFarmland(BlockBehaviour.Properties.ofFullCopy(Blocks.FARMLAND)));NeoForge.EVENT_BUS.addListener(ChalosHarvest::till);}
 private static void till(BlockEvent.BlockToolModificationEvent event){var ctx=event.getContext();if(event.getItemAbility()!=ItemAbilities.HOE_TILL||ctx.getClickedFace()==Direction.DOWN||!ctx.getLevel().isEmptyBlock(ctx.getClickedPos().above()))return;var state=event.getState();if(state.is(MorePlanets.CONTENT.get("cheese_grass_block").get())||state.is(MorePlanets.CONTENT.get("cheese_dirt").get()))event.setFinalState(MorePlanets.CONTENT.get("cheese_farmland").get().defaultBlockState());}
    public static final class CheeseFarmland extends FarmBlock {
        public static final MapCodec<FarmBlock> CODEC = simpleCodec(CheeseFarmland::new);
        public CheeseFarmland(Properties props) { super(props); }
        @Override public MapCodec<FarmBlock> codec() { return CODEC; }
        private BlockState dirt() { return MorePlanets.CONTENT.get("cheese_dirt").get().defaultBlockState(); }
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
                if (level.getFluidState(water).getType().isSame(PlanetFluids.ALL.get("cheese_milk_fluid").source.get())) { wet = true; break; }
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
}
