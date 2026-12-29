package dev.eotp.core.compat.reconstruction;

import appeng.api.orientation.IOrientationStrategy;
import appeng.api.orientation.OrientationStrategies;
import appeng.block.AEBaseEntityBlock;
import appeng.blockentity.AEBaseBlockEntity;
import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerMenu;
import dev.eotp.core.EOTPCore;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;

public final class ReconstructionChamber extends AEBaseEntityBlock<ReconstructionChamberEntity> {
    static final String ID = "reconstruction_chamber";
    static final DeferredBlock<ReconstructionChamber> BLOCK = EOTPCore.BLOCKS.register(ID, ReconstructionChamber::new);
    static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ReconstructionChamberEntity>> ENTITY =
            EOTPCore.ENTITIES.register(ID, () -> BlockEntityType.Builder
                    .of(ReconstructionChamberEntity::new, BLOCK.get()).build(null));
    static final DeferredHolder<MenuType<?>, MenuType<ModularUIContainerMenu>> MENU =
            EOTPCore.MENUS.register(ID, ReconstructionChamberMenu::createType);

    private ReconstructionChamber() {
        super(Properties.of().mapColor(MapColor.METAL).strength(2.2F, 11F)
                .sound(SoundType.GLASS).requiresCorrectToolForDrops().noOcclusion());
    }

    public static void register(IEventBus bus) {
        if (FMLEnvironment.dist == Dist.CLIENT) ReconstructionChamberClient.register(bus);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            AEBaseBlockEntity.registerBlockEntityItem(ENTITY.get(), ITEM.get());
            BLOCK.get().setBlockEntity(ReconstructionChamberEntity.class, ENTITY.get(), null,
                    (level, pos, state, chamber) -> chamber.retryExport());
        }));
        bus.addListener((RegisterCapabilitiesEvent event) ->
                event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ENTITY.get(),
                        (chamber, side) -> chamber.contents));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS
                    || event.getTabKey().location().equals(EOTPCore.id("main"))) event.accept(ITEM.get());
        });
    }

    @Override public IOrientationStrategy getOrientationStrategy() { return OrientationStrategies.none(); }
    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ReconstructionChamberEntity chamber ? chamber.contents.signal() : 0;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                          Player player, BlockHitResult hit) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof ReconstructionChamberEntity chamber)) return InteractionResult.PASS;
        if (player instanceof ServerPlayer server) ReconstructionChamberMenu.open(server, chamber);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                          List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("tooltip.eotp_core.reconstruction_chamber.beam"));
        lines.add(Component.translatable("tooltip.eotp_core.reconstruction_chamber.export", ChamberContents.CAPACITY));
    }
}
