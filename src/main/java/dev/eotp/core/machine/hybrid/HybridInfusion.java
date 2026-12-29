package dev.eotp.core.machine.hybrid;

import appeng.api.AECapabilities;
import appeng.block.AEBaseEntityBlock;
import appeng.blockentity.AEBaseBlockEntity;
import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import dev.eotp.core.EOTPCore;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.*;

public final class HybridInfusion {
    private HybridInfusion() {}

    public static final DeferredBlock<HybridStationBlock> MATRIX = station("hybrid_infusion_matrix", HybridStationBlock.Role.MATRIX);
    public static final DeferredBlock<HybridStationBlock> CORE = station("hybrid_infusion_core", HybridStationBlock.Role.CORE);
    public static final DeferredBlock<HybridStationBlock> ITEM = station("hybrid_item_pedestal", HybridStationBlock.Role.ITEM);
    public static final DeferredBlock<HybridStationBlock> FLUID = station("hybrid_fluid_pedestal", HybridStationBlock.Role.FLUID);
    public static final DeferredBlock<ProviderBlock> PROVIDER =
            EOTPCore.BLOCKS.register("me_hybrid_infusion_provider", ProviderBlock::new);
    private static final DeferredItem<BlockItem> PROVIDER_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(PROVIDER);
    static final DeferredHolder<BlockEntityType<?>,BlockEntityType<HybridMatrix>> MATRIX_ENTITY =
            EOTPCore.ENTITIES.register("hybrid_infusion_matrix", () ->
                    BlockEntityType.Builder.of(HybridMatrix::new, MATRIX.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<HybridPedestal>> PEDESTAL_ENTITY =
            EOTPCore.ENTITIES.register("hybrid_infusion_pedestal", () ->
                    BlockEntityType.Builder.of(HybridPedestal::new, CORE.get(), ITEM.get(), FLUID.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>,BlockEntityType<HybridProvider>> PROVIDER_ENTITY =
            EOTPCore.ENTITIES.register("me_hybrid_infusion_provider", () ->
                    BlockEntityType.Builder.of(HybridProvider::new, PROVIDER.get()).build(null));

    private static DeferredBlock<HybridStationBlock> station(String id, HybridStationBlock.Role role) {
        var block = EOTPCore.BLOCKS.register(id, () -> new HybridStationBlock(role));
        EOTPCore.ITEMS.registerSimpleBlockItem(block);
        return block;
    }

    public static void register(IEventBus bus) {
        HybridRecipe.register(bus);
        bus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> {
            AEBaseBlockEntity.registerBlockEntityItem(PROVIDER_ENTITY.get(), PROVIDER_ITEM.get());
            PROVIDER.get().setBlockEntity(HybridProvider.class, PROVIDER_ENTITY.get(), null, null);
        }));
        bus.addListener((RegisterCapabilitiesEvent e) -> {
            e.registerBlockEntity(AECapabilities.IN_WORLD_GRID_NODE_HOST, PROVIDER_ENTITY.get(), (be,side) -> be);
            e.registerBlockEntity(AspectCapabilities.CONTAINER, PROVIDER_ENTITY.get(), (be,side) -> be);
            e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PEDESTAL_ENTITY.get(), (be,side) -> be.items());
            e.registerBlockEntity(Capabilities.FluidHandler.BLOCK, PEDESTAL_ENTITY.get(), (be,side) -> be.fluids());
        });
    }

    public static void display(CreativeModeTab.Output out) {
        out.accept(MATRIX.get());
        out.accept(CORE.get());
        out.accept(ITEM.get());
        out.accept(FLUID.get());
        out.accept(PROVIDER_ITEM.get());
    }

    public static final class ProviderBlock extends AEBaseEntityBlock<HybridProvider> {
        ProviderBlock() { super(Properties.of().sound(SoundType.METAL).strength(3,10).requiresCorrectToolForDrops()); }

        @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack,context,lines,flag);
            lines.add(Component.translatable("eotp_core.hybrid.supply"));
            lines.add(Component.translatable("eotp_core.hybrid.physical"));
        }
    }
}
