package dev.eotp.moreplanets;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
/** Original Fronos soil spreading and plant growth, using native block lifecycle. */
public final class FronosVegetation {
 private FronosVegetation(){}
 public static void register(){
  MorePlanets.block("fronos_grass_block",()->new GrassSoil(BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).strength(.6F).randomTicks()));
  MorePlanets.block("fronos_grass",()->new GrassPlant(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)));
  MorePlanets.block("fronos_tall_grass",()->new TallPlant(BlockBehaviour.Properties.ofFullCopy(Blocks.TALL_GRASS)));
  for(String id:new String[]{"nemophila","pink_blechnum","purple_bush","fronos_fern"})MorePlanets.block(id,()->new Bush(BlockBehaviour.Properties.ofFullCopy(Blocks.FERN)));
 }
 public static final class Bush extends BushBlock {
  public static final MapCodec<Bush> CODEC=simpleCodec(Bush::new);
  public Bush(Properties p){super(p);}
  @Override public MapCodec<Bush> codec(){return CODEC;}
  @Override protected boolean mayPlaceOn(BlockState s,BlockGetter w,BlockPos p){return s.is(ForestryContent.FRONOS_SOIL);}
 }
 public static final class TallPlant extends DoublePlantBlock {
  public TallPlant(Properties p){super(p);}
  @Override protected boolean mayPlaceOn(BlockState s,BlockGetter w,BlockPos p){return s.is(ForestryContent.FRONOS_SOIL);}
 }
 public static final class GrassPlant extends TallGrassBlock {
  public GrassPlant(Properties p){super(p);}
  @Override protected boolean mayPlaceOn(BlockState s,BlockGetter w,BlockPos p){return s.is(ForestryContent.FRONOS_SOIL);}
  @Override public boolean isValidBonemealTarget(LevelReader w,BlockPos p,BlockState s){return w.isEmptyBlock(p.above());}
  @Override public void performBonemeal(ServerLevel w,RandomSource random,BlockPos p,BlockState s){
   if(w.isEmptyBlock(p.above()))DoublePlantBlock.placeAt(w,MorePlanets.CONTENT.get("fronos_tall_grass").get().defaultBlockState(),p,3);
  }
 }
 public static final class GrassSoil extends GrassBlock {
  public static final MapCodec<GrassBlock> CODEC=simpleCodec(GrassSoil::new);
  public GrassSoil(Properties p){super(p);}
  @Override public MapCodec<GrassBlock> codec(){return CODEC;}
  @Override protected void randomTick(BlockState s,ServerLevel w,BlockPos p,RandomSource random){
   if(!w.isAreaLoaded(p,3))return;
   BlockState above=w.getBlockState(p.above());
   if(w.getMaxLocalRawBrightness(p.above())<4&&above.getLightBlock(w,p.above())>2){w.setBlockAndUpdate(p,MorePlanets.CONTENT.get("fronos_dirt").get().defaultBlockState());return;}
   if(w.getMaxLocalRawBrightness(p.above())>=9){
    for(int i=0;i<4;i++){
     var q=p.offset(random.nextInt(3)-1,random.nextInt(5)-3,random.nextInt(3)-1);
     if(w.getBlockState(q).is(MorePlanets.CONTENT.get("fronos_dirt").get())&&w.getMaxLocalRawBrightness(q.above())>=4&&w.getBlockState(q.above()).getLightBlock(w,q.above())<=2)
      w.setBlockAndUpdate(q,defaultBlockState().setValue(SNOWY,w.getBlockState(q.above()).is(net.minecraft.tags.BlockTags.SNOW)));
    }
   }
  }
  @Override public void performBonemeal(ServerLevel w,RandomSource random,BlockPos p,BlockState state){
   outer:for(int i=0;i<128;i++){
    BlockPos q=p.above();
    for(int j=0;j<i/16;j++){
     q=q.offset(random.nextInt(3)-1,(random.nextInt(3)-1)*random.nextInt(3)/2,random.nextInt(3)-1);
     if(!w.getBlockState(q.below()).is(this)||w.getBlockState(q).isCollisionShapeFullBlock(w,q))continue outer;
    }
    if(w.isEmptyBlock(q)){
     String id=random.nextInt(8)==0?(random.nextInt(3)<2?"nemophila":"pink_blechnum"):"fronos_grass";
     var plant=MorePlanets.CONTENT.get(id).get().defaultBlockState();if(plant.canSurvive(w,q))w.setBlock(q,plant,3);
    }
   }
  }
 }
}
