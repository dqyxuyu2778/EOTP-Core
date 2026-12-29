package dev.eotp.core.compat.extendedjar;

import appeng.api.AECapabilities;
import appeng.api.orientation.IOrientationStrategy;
import appeng.api.orientation.OrientationStrategies;
import appeng.block.AEBaseEntityBlock;
import appeng.menu.MenuOpener;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.locator.MenuLocators;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.*;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.*;

public final class ExtendedJar extends AEBaseEntityBlock<ExtendedJarEntity> implements SimpleWaterloggedBlock {
    public static final String ID = "me_extended_source_jar";
    static final dev.eotp.core.compat.aurora.SourceProperty MARK = new dev.eotp.core.compat.aurora.SourceProperty("mark", true);
    private static final BooleanProperty WATER = BlockStateProperties.WATERLOGGED;
    private static final VoxelShape SHAPE = Shapes.or(box(0,0,0,16,1.15,16), box(2,1,2,14,5,14),
            box(3,5,3,13,14,13), box(3,14,3,13,16,13));
    private static final java.util.Map<Direction, VoxelShape> SHAPES = java.util.Map.of(
            Direction.SOUTH, Shapes.or(SHAPE, box(4.25,4.5,12,11.75,11.75,16), box(6,1,14,10,16,15.7)),
            Direction.NORTH, Shapes.or(SHAPE, box(4.25,4.5,0,11.75,11.75,4), box(6,1,.3,10,16,2)),
            Direction.EAST, Shapes.or(SHAPE, box(12,4.5,4.25,16,11.75,11.75), box(14,1,6,15.7,16,10)),
            Direction.WEST, Shapes.or(SHAPE, box(0,4.5,4.25,4,11.75,11.75), box(.3,1,6,2,16,10)));
    static final DeferredBlock<ExtendedJar> BLOCK = EOTPCore.BLOCKS.register(ID, ExtendedJar::new);
    static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ExtendedJarEntity>> ENTITY = EOTPCore.ENTITIES.register(ID,
            () -> BlockEntityType.Builder.of(ExtendedJarEntity::new, BLOCK.get()).build(null));
    static final DeferredHolder<MenuType<?>, MenuType<ExtendedJarMenu>> MENU = EOTPCore.MENUS.register(ID,
            () -> MenuTypeBuilder.create(ExtendedJarMenu::new, ExtendedJarEntity.class).buildUnregistered(EOTPCore.id(ID)));

    private ExtendedJar() {
        super(Properties.of().mapColor(MapColor.METAL).strength(2.2f,11f).sound(SoundType.GLASS).requiresCorrectToolForDrops().noOcclusion());
        registerDefaultState(defaultBlockState().setValue(WATER,false).setValue(MARK,0));
    }
    public static void register(IEventBus bus) {
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            appeng.blockentity.AEBaseBlockEntity.registerBlockEntityItem(ENTITY.get(), ITEM.get());
            BLOCK.get().setBlockEntity(ExtendedJarEntity.class, ENTITY.get(), null, (level,pos,state,jar) -> jar.updateDisplay());
        }));
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, ENTITY.get(), (jar, side) -> jar);
            event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, ENTITY.get(), (jar, side) -> jar);
        });
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(ITEM.get());
        });
    }
    @Override public IOrientationStrategy getOrientationStrategy() { return OrientationStrategies.horizontalFacing(); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder); builder.add(WATER, MARK);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        var state = super.getStateForPlacement(ctx);
        return state == null ? null : state.setValue(WATER, ctx.getLevel().getFluidState(ctx.getClickedPos()).is(Fluids.WATER));
    }
    @Override public FluidState getFluidState(BlockState state) {
        return state.getValue(WATER) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }
    @Override public BlockState updateShape(BlockState state, Direction dir, BlockState other, LevelAccessor level, BlockPos pos, BlockPos neighbor) {
        if (state.getValue(WATER)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, dir, other, level, pos, neighbor);
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES.get(appeng.api.orientation.BlockOrientation.get(state).getSide(appeng.api.orientation.RelativeSide.BACK));
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof ExtendedJarEntity jar)
            MenuOpener.open(MENU.get(), player, MenuLocators.forBlockEntity(jar));
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ExtendedJarEntity jar ? jar.displayAmount * 15 / 10000 : 0;
    }
}
