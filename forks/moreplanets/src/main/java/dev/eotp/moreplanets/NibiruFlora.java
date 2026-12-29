package dev.eotp.moreplanets;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.*;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
/** Nibiru native plant lifecycles with the original soils, light, harvest and bonemeal rules. */
public final class NibiruFlora {
 private static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,"moreplanets");
 public static final DeferredBlock<CropBlock> BERRY=MorePlanets.BLOCKS.register("terraberry",Berry::new);
 private static Block block(String name){return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("moreplanets",name));}
 private static boolean is(BlockState state,String... names){for(String name:names)if(state.is(block(name)))return true;return false;}
 private static boolean soil(BlockState state,boolean green){return is(state,green?"green_vein_grass_block":"infected_grass_block","infected_dirt","infected_coarse_dirt","infected_farmland");}
 public static void register(IEventBus bus){FEATURES.register("terrashroom",TerrashroomFeature::new);FEATURES.register("nibiru_plants",NibiruPlantDecorations::new);FEATURES.register(bus);
  MorePlanets.block("infected_podzol",()->new SnowyDirtBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.PODZOL)));
  MorePlanets.block("purified_gravel",()->new ColoredFallingBlock(new net.minecraft.util.ColorRGBA(0xff92989d),BlockBehaviour.Properties.ofFullCopy(Blocks.GRAVEL)));
  for(String name:java.util.List.of("infected_grass","green_vein_grass","infected_fern"))MorePlanets.block(name,()->new ShortPlant(name));
  for(String name:java.util.List.of("infected_tall_grass","green_vein_tall_grass","infected_large_fern","infected_orange_rose_bush"))MorePlanets.block(name,()->new TallPlant(name));
  for(String name:java.util.List.of("pure_herb","terrapuff_herb","batasia_dandelion","pyolonia","philipy","white_tail","vealium_vines"))MorePlanets.block(name,()->new Plant(name,BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION).offsetType(BlockBehaviour.OffsetType.XZ).lightLevel(s->name.equals("pure_herb")?2:name.equals("terrapuff_herb")||name.equals("vealium_vines")?4:0)));
  MorePlanets.block("infected_seaweed",Seaweed::new);MorePlanets.block("terrashroom",Terrashroom::new);MorePlanets.block("huge_terrashroom_block",HugeTerrashroom::new);
  MorePlanets.block("infected_cactus",Cactus::new);MorePlanets.block("infected_sugar_cane",Cane::new);
  DeferredBlock<Block> lily=MorePlanets.BLOCKS.register("sporelily",Lily::new);MorePlanets.CONTENT.put("sporelily",lily);MorePlanets.ITEMS.register("sporelily",()->new PlaceOnWaterBlockItem(lily.get(),new Item.Properties()));
  MorePlanets.ITEMS.register("terraberry",()->new ItemNameBlockItem(BERRY.get(),new Item.Properties().food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(6).saturationModifier(1.5F).build())){ @Override public int getUseDuration(ItemStack stack,net.minecraft.world.entity.LivingEntity entity){return 18;} });
 }
 public static final class Plant extends BushBlock{
  public static final MapCodec<Plant> CODEC=RecordCodecBuilder.mapCodec(i->i.group(Codec.STRING.fieldOf("kind").forGetter(p->p.kind),propertiesCodec()).apply(i,Plant::new));
  private final String kind;Plant(String kind,Properties properties){super(properties);this.kind=kind;}
  @Override public MapCodec<Plant> codec(){return CODEC;}
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return kind.equals("batasia_dandelion")?is(state,"infected_sand"):soil(state,kind.equals("terrapuff_herb"));}
  @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){return kind.equals("vealium_vines")?is(level.getBlockState(pos.above()),"infected_jungle_leaves","vealium_vines"):super.canSurvive(state,level,pos);}
  @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){double min=kind.equals("philipy")||kind.equals("white_tail")||kind.equals("vealium_vines")?4:4.8,height=kind.equals("pure_herb")||kind.equals("philipy")?9.6:kind.equals("white_tail")?14.4:kind.equals("vealium_vines")?16:12.8;Vec3 offset=state.getOffset(level,pos);return Block.box(min,0,min,16-min,height,16-min).move(offset.x,offset.y,offset.z);}
  @Override public int getFlammability(BlockState s,BlockGetter l,BlockPos p,Direction f){return 100;}
  @Override public int getFireSpreadSpeed(BlockState s,BlockGetter l,BlockPos p,Direction f){return 60;}
 }
 public static final class ShortPlant extends TallGrassBlock{
  private final String kind;ShortPlant(String name){super(BlockBehaviour.Properties.ofFullCopy(name.endsWith("fern")?Blocks.FERN:Blocks.SHORT_GRASS));kind=name;}
  private String tall(){return kind.equals("infected_fern")?"infected_large_fern":kind.equals("green_vein_grass")?"green_vein_tall_grass":"infected_tall_grass";}
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return soil(state,kind.startsWith("green_vein"));}
  @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){DoublePlantBlock plant=(DoublePlantBlock)block(tall());if(level.isEmptyBlock(pos.above())&&plant.defaultBlockState().canSurvive(level,pos))DoublePlantBlock.placeAt(level,plant.defaultBlockState(),pos,2);}
 }
 public static final class TallPlant extends DoublePlantBlock implements BonemealableBlock{
  private final String kind;TallPlant(String name){super(BlockBehaviour.Properties.ofFullCopy(name.endsWith("rose_bush")?Blocks.ROSE_BUSH:name.endsWith("fern")?Blocks.LARGE_FERN:Blocks.TALL_GRASS));kind=name;}
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return soil(state,kind.startsWith("green_vein"));}
  @Override public boolean isValidBonemealTarget(LevelReader level,BlockPos pos,BlockState state){return kind.endsWith("rose_bush");}
  @Override public boolean isBonemealSuccess(Level level,RandomSource random,BlockPos pos,BlockState state){return true;}
  @Override public void performBonemeal(ServerLevel level,RandomSource random,BlockPos pos,BlockState state){popResource(level,pos,new ItemStack(this));}
 }
 public static final class Terrashroom extends MushroomBlock{
  Terrashroom(){super(ResourceKey.create(Registries.CONFIGURED_FEATURE,ResourceLocation.fromNamespaceAndPath("moreplanets","terrashroom")),BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM).lightLevel(s->1));}
  @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){BlockState below=level.getBlockState(pos.below());return is(below,"green_vein_grass_block","infected_dirt","infected_coarse_dirt","terrastone","purified_gravel")||level.getRawBrightness(pos,0)<13&&below.isFaceSturdy(level,pos.below(),Direction.DOWN);}
 }
 public static final class HugeTerrashroom extends HugeMushroomBlock{
  public static final net.minecraft.world.level.block.state.properties.BooleanProperty STEM=net.minecraft.world.level.block.state.properties.BooleanProperty.create("stem");
  HugeTerrashroom(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM_BLOCK).noOcclusion().strength(.2F));registerDefaultState(defaultBlockState().setValue(STEM,false));}
  @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(STEM);}
  @Override protected int getLightBlock(BlockState state,BlockGetter level,BlockPos pos){return 3;}
  @Override public Integer getBeaconColorMultiplier(BlockState state,LevelReader level,BlockPos pos,BlockPos beacon){return 0xff74a1d4;}
 }
 private static final class Cactus extends CactusBlock{
  Cactus(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.CACTUS).strength(.4F));}
  @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){for(Direction d:Direction.Plane.HORIZONTAL)if(level.getBlockState(pos.relative(d)).blocksMotion())return false;return level.getFluidState(pos).isEmpty()&&is(level.getBlockState(pos.below()),"infected_sand","infected_cactus");}
 }
 private static final class Cane extends SugarCaneBlock{
  Cane(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.SUGAR_CANE));}
  @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){if(!level.getFluidState(pos).isEmpty())return false;BlockState below=level.getBlockState(pos.below());if(below.is(this))return true;if(!is(below,"infected_grass_block","infected_dirt","infected_coarse_dirt","infected_sand"))return false;for(Direction d:Direction.Plane.HORIZONTAL)if(level.getBlockState(pos.below().relative(d)).is(PlanetFluids.ALL.get("infected_water_fluid_mp").block.get()))return true;return false;}
 }
 private static final class Lily extends WaterlilyBlock{
  Lily(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.LILY_PAD).sound(PlanetSounds.LILY));}
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return state.is(PlanetFluids.ALL.get("infected_water_fluid_mp").block.get())&&state.getValue(LiquidBlock.LEVEL)==0;}
 }
 public static final class Seaweed extends BushBlock{
  Seaweed(){this(BlockBehaviour.Properties.ofFullCopy(Blocks.SEAGRASS).offsetType(BlockBehaviour.OffsetType.XYZ));}Seaweed(Properties p){super(p);}
  @Override public MapCodec<Seaweed> codec(){return simpleCodec(Seaweed::new);}
  @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){BlockState above=level.getBlockState(pos.above());return level.getBlockState(pos.below()).isCollisionShapeFullBlock(level,pos.below())&&above.is(PlanetFluids.ALL.get("infected_water_fluid_mp").block.get())&&above.getValue(LiquidBlock.LEVEL)==0;}
  @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context){return context.getLevel().getFluidState(context.getClickedPos()).is(PlanetFluids.ALL.get("infected_water_fluid_mp").source.get())?super.getStateForPlacement(context):null;}
  @Override protected net.minecraft.world.level.material.FluidState getFluidState(BlockState state){return PlanetFluids.ALL.get("infected_water_fluid_mp").source.get().defaultFluidState();}
  @Override protected BlockState updateShape(BlockState state,Direction side,BlockState adjacent,LevelAccessor level,BlockPos pos,BlockPos neighbor){if(!state.canSurvive(level,pos))return PlanetFluids.state("infected_water_fluid_mp");level.scheduleTick(pos,PlanetFluids.ALL.get("infected_water_fluid_mp").source.get(),PlanetFluids.ALL.get("infected_water_fluid_mp").source.get().getTickDelay(level));return state;}
 }
 private static final class Berry extends CropBlock{
  Berry(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT));}
  @Override protected boolean mayPlaceOn(BlockState state,BlockGetter level,BlockPos pos){return is(state,"infected_farmland");}
  @Override protected ItemLike getBaseSeedId(){return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets","terraberry"));}
  @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return Block.box(1.6,0,1.6,14.4,15.2,14.4);}
  @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){if(!isMaxAge(state))return InteractionResult.PASS;if(!level.isClientSide){for(int i=0;i<2+level.random.nextInt(2);i++)popResource(level,pos,new ItemStack(getBaseSeedId()));level.setBlock(pos,state.setValue(AGE,0),3);}return InteractionResult.sidedSuccess(level.isClientSide);}
 }
}
