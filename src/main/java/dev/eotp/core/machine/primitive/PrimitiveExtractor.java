package dev.eotp.core.machine.primitive;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.mojang.serialization.MapCodec;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.registries.*;
import java.util.function.Supplier;

public final class PrimitiveExtractor extends BaseEntityBlock implements BlockUIMenuType.BlockUI {
    public static final String ID = "primitive_extractor";
    static final DeferredBlock<PrimitiveExtractor> BLOCK = EOTPCore.BLOCKS.register(ID, () -> new PrimitiveExtractor(Properties.of().requiresCorrectToolForDrops().strength(2.5f).sound(SoundType.WOOD)));
    public static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    static final Supplier<BlockEntityType<PrimitiveExtractorEntity>> ENTITY = EOTPCore.ENTITIES.register(ID,
        () -> BlockEntityType.Builder.of(PrimitiveExtractorEntity::new, BLOCK.get()).build(null));
    private static final MapCodec<PrimitiveExtractor> CODEC = simpleCodec(PrimitiveExtractor::new);

    public static void register(IEventBus bus) {
        ExtractionRecipe.register(bus);
        bus.addListener((RegisterCapabilitiesEvent e) -> {
            e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ENTITY.get(), (be, side) -> be.tank);
            e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY.get(), (be, side) -> be.items);
        });
    }
    private PrimitiveExtractor(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) { b.add(BlockStateProperties.HORIZONTAL_FACING); }
    public BlockState getStateForPlacement(BlockPlaceContext c) { return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, c.getHorizontalDirection().getOpposite()); }
    protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new PrimitiveExtractorEntity(pos, state); }
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ENTITY.get(), PrimitiveExtractorEntity::tick);
    }
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player p, BlockHitResult hit) {
        if (p instanceof ServerPlayer serverPlayer && level.getBlockEntity(pos) instanceof PrimitiveExtractorEntity)
            BlockUIMenuType.openUI(serverPlayer, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) { return ExtractorUI.open(holder); }
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof PrimitiveExtractorEntity be)
            popResource(level, pos, be.items.extractItem(0, Integer.MAX_VALUE, false));
        super.onRemove(state, level, pos, next, moving);
    }
}
