package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.*;
/** Original Chalos spore growth; natural flowers remain ornamental until replanted. */
public final class ChalosPlants {
 public static void register(){MorePlanets.block("cheese_grass",()->new Grass());MorePlanets.block("cheese_tall_grass",()->new DoublePlantBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS)){
 @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return soil(state);}});MorePlanets.block("cheese_spore_flower",Flower::new);MorePlanets.ITEMS.register("cheese_spore_item",()->new Item(new Item.Properties()){
  @Override public InteractionResult useOn(UseOnContext context){Level level=context.getLevel();BlockPos pos=context.getClickedPos();var player=context.getPlayer();if(player!=null&&!player.mayUseItemAt(pos.relative(context.getClickedFace()),context.getClickedFace(),context.getItemInHand()))return InteractionResult.FAIL;
   if(!level.getBlockState(pos).is(MorePlanets.CONTENT.get("cheese_grass_block").get())&&!level.getBlockState(pos.above()).is(MorePlanets.CONTENT.get("cheese_spore_flower").get()))return InteractionResult.PASS;
   if(!level.isClientSide){BlockPos base=pos.above();for(int i=0;i<128;i++){if(i/16==0&&level.isEmptyBlock(base)){if(level.random.nextInt(5)==0){BlockState flower=MorePlanets.CONTENT.get("cheese_spore_flower").get().defaultBlockState();if(flower.canSurvive(level,base)){level.levelEvent(2005,base,0);level.setBlock(base,flower,3);}}else level.levelEvent(2005,pos,0);}BlockPos sample=base.offset(level.random.nextInt(3)-1,(level.random.nextInt(3)-1)*level.random.nextInt(3)/2,level.random.nextInt(3)-1);if(!level.getBlockState(sample.below()).is(MorePlanets.CONTENT.get("cheese_grass_block").get())||level.getBlockState(sample).isRedstoneConductor(level,sample))break;}context.getItemInHand().consume(1,player);}
   return InteractionResult.sidedSuccess(level.isClientSide);
  }});
 }
 private static boolean soil(BlockState state){return state.is(MorePlanets.CONTENT.get("cheese_grass_block").get())||state.is(MorePlanets.CONTENT.get("cheese_dirt").get())||state.is(MorePlanets.CONTENT.get("cheese_coarse_dirt").get())||state.is(MorePlanets.CONTENT.get("cheese_farmland").get());}
 public static final class Grass extends TallGrassBlock {
  public Grass(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS));}
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return soil(state);}
  @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){if(level.isEmptyBlock(pos.above()))DoublePlantBlock.placeAt(level,MorePlanets.CONTENT.get("cheese_tall_grass").get().defaultBlockState(),pos,3);}
 }
 public static final class Flower extends SaplingBlock {
  public static final BooleanProperty NATURAL=BooleanProperty.create("natural_gen");
  public Flower(){super(ForestryContent.grower("cheese_spore"),BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING).offsetType(BlockBehaviour.OffsetType.XYZ));registerDefaultState(defaultBlockState().setValue(NATURAL,false));}
  @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(NATURAL);}
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return state.is(MorePlanets.CONTENT.get("cheese_grass_block").get())||state.is(MorePlanets.CONTENT.get("cheese_dirt").get())||state.is(MorePlanets.CONTENT.get("cheese_coarse_dirt").get())||state.is(MorePlanets.CONTENT.get("cheese_farmland").get());}
  @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){var offset=state.getOffset(level,pos);return Block.box(4.8,0,4.8,11.2,9.6,11.2).move(offset.x,offset.y,offset.z);}
  @Override public void advanceTree(ServerLevel level,BlockPos pos,BlockState state,RandomSource random){if(!state.getValue(NATURAL))super.advanceTree(level,pos,state,random);}
  @Override public boolean isBonemealSuccess(Level level,RandomSource random,BlockPos pos,BlockState state){return random.nextFloat()<.25F;}
 }
}
