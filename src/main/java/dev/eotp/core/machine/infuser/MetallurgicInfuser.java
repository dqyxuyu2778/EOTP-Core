package dev.eotp.core.machine.infuser;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.mojang.serialization.MapCodec;
import dev.eotp.core.EOTPCore;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

public final class MetallurgicInfuser extends BaseEntityBlock implements BlockUIMenuType.BlockUI {
    public static final String ID = "metallurgic_infuser";
    public static final DeferredBlock<MetallurgicInfuser> BLOCK = EOTPCore.BLOCKS.register(ID,
            () -> new MetallurgicInfuser(Properties.of().sound(SoundType.METAL).strength(3.5f, 6f)
                    .requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 6 : 0)));
    public static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    static final Supplier<BlockEntityType<InfuserEntity>> ENTITY = EOTPCore.ENTITIES.register(ID,
            () -> BlockEntityType.Builder.of(InfuserEntity::new, BLOCK.get()).build(null));
    private static final MapCodec<MetallurgicInfuser> CODEC = simpleCodec(MetallurgicInfuser::new);

    public static void register(IEventBus bus) {
        InfusionRecipes.register(bus);
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY.get(), InfuserEntity::itemPort);
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, ENTITY.get(), InfuserEntity::fluidPort);
            event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, ENTITY.get(), InfuserEntity::energyPort);
        });
    }

    private MetallurgicInfuser(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                .setValue(BlockStateProperties.LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> def) {
        def.add(BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.LIT);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new InfuserEntity(pos, state); }

    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ENTITY.get(), InfuserEntity::tick);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer server && level.getBlockEntity(pos) instanceof InfuserEntity)
            BlockUIMenuType.openUI(server, pos);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return InfuserUI.open(holder);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!level.isClientSide && !state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof InfuserEntity be) {
            for (int i = 0; i < be.items.getSlots(); i++)
                popResource(level, pos, be.items.extractItem(i, Integer.MAX_VALUE, false));
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
