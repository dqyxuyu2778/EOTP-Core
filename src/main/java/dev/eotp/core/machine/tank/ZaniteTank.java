package dev.eotp.core.machine.tank;

import com.mojang.serialization.MapCodec;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.neoforged.neoforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.fluids.DispenseFluidContainer;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.registries.*;
import java.util.function.Supplier;

public final class ZaniteTank extends BaseEntityBlock {
    private static final String ID = "zanite_fluid_tank";
    private static final DeferredBlock<ZaniteTank> BLOCK = EOTPCore.BLOCKS.register(ID,
        () -> new ZaniteTank(Properties.of().requiresCorrectToolForDrops().strength(2.5f).sound(SoundType.AMETHYST).noOcclusion()));
    static final int CAPACITY = 16000;
    private static final DeferredRegister<DataComponentType<?>> DATA = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, EOTPCore.MOD_ID);
    static final DeferredHolder<DataComponentType<?>, DataComponentType<SimpleFluidContent>> CONTENT =
        DATA.register("zanite_tank_fluid", () -> DataComponentType.<SimpleFluidContent>builder()
            .persistent(SimpleFluidContent.CODEC).networkSynchronized(SimpleFluidContent.STREAM_CODEC).build());
    public static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.register(ID,
        () -> new ZaniteTankItem(BLOCK.get(), new BlockItem.Properties().stacksTo(1)));
    static final Supplier<BlockEntityType<ZaniteTankEntity>> TYPE = EOTPCore.ENTITIES.register(ID,
        () -> BlockEntityType.Builder.of(ZaniteTankEntity::new, BLOCK.get()).build(null));
    private static final MapCodec<ZaniteTank> CODEC = simpleCodec(ZaniteTank::new);

    private ZaniteTank(Properties properties) { super(properties); }
    @Override protected MapCodec<ZaniteTank> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ZaniteTankEntity(pos, state); }

    public static void register(IEventBus bus) {
        DATA.register(bus);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() ->
            DispenserBlock.registerBehavior(ITEM.get(), DispenseFluidContainer.getInstance())));
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, TYPE.get(), (tank, side) -> tank.storage);
            event.registerItem(Capabilities.FluidHandler.ITEM,
                (stack, ctx) -> new FluidHandlerItemStack(CONTENT, stack, CAPACITY), ITEM.get());
        });
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (FluidUtil.getFluidHandler(stack).isPresent() && level.getBlockEntity(pos) instanceof ZaniteTankEntity tank) {
            if (level.isClientSide || FluidUtil.interactWithFluidHandler(player, hand, tank.storage))
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
