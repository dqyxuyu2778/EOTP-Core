package dev.eotp.moreplanets;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
/** Native directional placement with original support, outline and break behavior. */
public final class PurloniteCrystal extends AmethystClusterBlock implements EntityBlock {
 private static final DeferredRegister<BlockEntityType<?>> TYPES=DeferredRegister.create(net.minecraft.core.registries.Registries.BLOCK_ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<CrystalEntity>> TYPE=TYPES.register("infected_purlonite_crystal",()->BlockEntityType.Builder.of(CrystalEntity::new,MorePlanets.CONTENT.get("infected_purlonite_crystal").get()).build(null));
 public static void register(IEventBus bus){MorePlanets.block("infected_purlonite_crystal",PurloniteCrystal::new);TYPES.register(bus);}
 public PurloniteCrystal(){super(15,1,BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER).strength(.4F,1).lightLevel(s->6));}
 @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.ENTITYBLOCK_ANIMATED;}
 @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){Direction side=state.getValue(FACING);BlockPos support=pos.relative(side.getOpposite());return level.getBlockState(support).isFaceSturdy(level,support,side);}
 @Override protected BlockState updateShape(BlockState state,Direction direction,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos neighborPos){return direction==state.getValue(FACING).getOpposite()&&!canSurvive(state,level,pos)?Blocks.AIR.defaultBlockState():super.updateShape(state,direction,neighbor,level,pos,neighborPos);}
 @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new CrystalEntity(pos,state);}
 @Override public int getExpDrop(BlockState state,LevelAccessor level,BlockPos pos,BlockEntity blockEntity,net.minecraft.world.entity.Entity breaker,net.minecraft.world.item.ItemStack tool){return 3+level.getRandom().nextInt(3);}
 @Override protected void entityInside(BlockState state,Level level,BlockPos pos,net.minecraft.world.entity.Entity entity){if(!level.isClientSide&&entity instanceof net.minecraft.world.entity.player.Player player&&!player.isCreative())player.addEffect(new net.minecraft.world.effect.MobEffectInstance(ExpansionContent.PURLONITE,60));}
 @Override public BlockState playerWillDestroy(Level level,BlockPos pos,BlockState state,net.minecraft.world.entity.player.Player player){if(!level.isClientSide&&!player.getMainHandItem().is(net.minecraft.tags.ItemTags.PICKAXES))player.addEffect(new net.minecraft.world.effect.MobEffectInstance(ExpansionContent.PURLONITE,60));return super.playerWillDestroy(level,pos,state,player);}
 public static final class CrystalEntity extends BlockEntity {public CrystalEntity(BlockPos pos,BlockState state){super(TYPE.get(),pos,state);}}
}
