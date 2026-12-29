package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.stats.Stats;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
/** Original planetary workstations, using native crafting/smelting recipes, menus and ticking. */
public final class PlanetWorkstations {
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,MorePlanets.MOD_ID);
 public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<PlanetFurnaceEntity>> FURNACE=TYPES.register("planet_furnace",()->BlockEntityType.Builder.of(PlanetFurnaceEntity::new,MorePlanets.CONTENT.get("infected_furnace").get(),MorePlanets.CONTENT.get("terrastone_furnace").get()).build(null));
 public static void register(IEventBus bus){
  for(String name:new String[]{"cheese_spore_crafting_table","infected_crafting_table","alien_berry_crafting_table"})MorePlanets.block(name,()->new PlanetTable());
  for(String name:new String[]{"infected_furnace","terrastone_furnace"})MorePlanets.block(name,()->new PlanetFurnace());
  MorePlanets.block("cheese_spore_block",()->new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.BROWN_MUSHROOM_BLOCK).strength(.2F).sound(SoundType.WOOL)));
  MorePlanets.block("cheese_milk_cake",()->new CakeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.CAKE)){
   @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,net.minecraft.world.phys.BlockHitResult hit){
    if(!player.canEat(false))return InteractionResult.PASS;
    if(!level.isClientSide){player.getFoodData().eat(4,.6F);player.awardStat(Stats.EAT_CAKE_SLICE);int bites=state.getValue(BITES);if(bites<6)level.setBlock(pos,state.setValue(BITES,bites+1),3);else level.removeBlock(pos,false);level.gameEvent(player,net.minecraft.world.level.gameevent.GameEvent.EAT,pos);}
    return InteractionResult.sidedSuccess(level.isClientSide);
   }
  });
  TYPES.register(bus);bus.addListener(PlanetWorkstations::capabilities);
 }
 private static void capabilities(RegisterCapabilitiesEvent event){event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,FURNACE.get(),(be,side)->new SidedInvWrapper(be,side==null?Direction.UP:side));}
 private static final class PlanetTable extends CraftingTableBlock {
  PlanetTable(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.CRAFTING_TABLE));}
  @Override protected MenuProvider getMenuProvider(BlockState state,Level level,BlockPos pos){
   ContainerLevelAccess access=ContainerLevelAccess.create(level,pos);
   return new SimpleMenuProvider((id,inventory,player)->new CraftingMenu(id,inventory,access){
    @Override public boolean stillValid(Player player){return stillValid(access,player,PlanetTable.this);}
   },Component.translatable("container.crafting"));
  }
 }
 private static final class PlanetFurnace extends FurnaceBlock {
  PlanetFurnace(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE).lightLevel(state->state.getValue(LIT)?13:0));}
  @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new PlanetFurnaceEntity(pos,state);}
  @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type){return createFurnaceTicker(level,type,FURNACE.get());}
  @Override protected void openContainer(Level level,BlockPos pos,Player player){if(level.getBlockEntity(pos) instanceof PlanetFurnaceEntity furnace){player.openMenu(furnace);player.awardStat(Stats.INTERACT_WITH_FURNACE);}}
 }
 public static final class PlanetFurnaceEntity extends AbstractFurnaceBlockEntity {
  PlanetFurnaceEntity(BlockPos pos,BlockState state){super(FURNACE.get(),pos,state,RecipeType.SMELTING);}
  @Override protected Component getDefaultName(){return Component.translatable(getBlockState().getBlock().getDescriptionId());}
  @Override protected AbstractContainerMenu createMenu(int id,Inventory inventory){return new FurnaceMenu(id,inventory,this,dataAccess);}
 }
}
