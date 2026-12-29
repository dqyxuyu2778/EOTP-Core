package dev.eotp.core.dimension.machine;
import net.minecraft.world.level.block.state.BlockBehaviour;


import dev.eotp.core.dimension.ForkContent;
import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.*;
import com.lowdragmc.lowdraglib2.gui.ui.elements.*;
import com.lowdragmc.lowdraglib2.gui.sync.bindings.impl.DataBindingBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.stats.Stats;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;


public class BNBrewingStand extends BrewingStandBlock implements com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.BlockUI {
    public BNBrewingStand() {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.NETHER_BRICKS)
                                 .strength(0.5F, 0.5F)
                                 .lightLevel(state -> 1)
                                 .noOcclusion());
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level world,
            BlockState state,
            BlockEntityType<T> type
    ) {
        return world.isClientSide
                ? null
                : createTickerHelper(type, ENTITY.get(), BNBrewingStandBlockEntity::tick);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new BNBrewingStandBlockEntity(blockPos, blockState);
    }


    @Override protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof net.minecraft.server.level.ServerPlayer server && level.getBlockEntity(pos) instanceof BNBrewingStandBlockEntity stand &&
                stand.canOpen(server) && BlockUIMenuType.openUI(server, pos)) server.awardStat(Stats.INTERACT_WITH_BREWINGSTAND);
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override
    public void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean notify) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity instanceof BNBrewingStandBlockEntity bn) {
                Containers.dropContents(world, pos, bn);
            }

            super.onRemove(state, world, pos, newState, notify);
        }
    }


    static final net.neoforged.neoforge.registries.DeferredBlock<BNBrewingStand> BLOCK =
        ForkContent.BLOCKS.register("betternether/nether_brewing_stand", BNBrewingStand::new);
    static final java.util.function.Supplier<BlockEntityType<BNBrewingStandBlockEntity>> ENTITY = ForkContent.ENTITIES.register("betternether/nether_brewing_stand",
        () -> BlockEntityType.Builder.of(BNBrewingStandBlockEntity::new, BLOCK.get()).build(null));
    static final com.mojang.serialization.MapCodec<BrewingStandBlock> MAP_CODEC = com.mojang.serialization.MapCodec.unit(BNBrewingStand::new);
    @Override public com.mojang.serialization.MapCodec<BrewingStandBlock> codec() {return MAP_CODEC;}
    public static void register(net.neoforged.bus.api.IEventBus bus) {
        ForkContent.ITEMS.registerSimpleBlockItem(BLOCK);
        NetherBrewPlants.register(bus);
        bus.addListener((net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent event) ->
            event.registerBlockEntity(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK, ENTITY.get(),
                (be, side) -> side == null ? new net.neoforged.neoforge.items.wrapper.InvWrapper(be) : new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(be, side)));
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(BLOCK.get());
        });
    }
    @Override public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        UI ui;
        try (var xml=getClass().getResourceAsStream("/assets/betterend/ui/nether_brewing_stand.xml")) {
            ui=UI.of(javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml));
        } catch (Exception ex) {throw new IllegalStateException("Cannot open nether brewing stand menu", ex);}
        if (holder.player.level().getBlockEntity(holder.pos) instanceof BNBrewingStandBlockEntity be) {
            ui.selectId("title",Label.class).findFirst().orElseThrow().setValue(be.getDisplayName());
            for (int i=0;i<5;i++) {
                int index=i;
                ui.selectId("slot"+i,ItemSlot.class).findFirst().orElseThrow().bind(new net.minecraft.world.inventory.Slot(be,i,0,0) {
                    @Override public boolean mayPlace(ItemStack stack) {return be.canPlaceItem(index,stack);}
                    @Override public int getMaxStackSize() {return index<3?1:super.getMaxStackSize();}
                });
            }
            for (int i=0;i<2;i++) {
                int index=i;
                var bar=ui.selectId(i==0?"brew":"fuel",ProgressBar.class).findFirst().orElseThrow();
                bar.label.setDisplay(false);
                bar.bind(DataBindingBuilder.floatValS2C(() -> index==0 ? (be.propertyDelegate.get(0)==0?0F:1F-be.propertyDelegate.get(0)/400F) : be.propertyDelegate.get(1)/20F).build());
            }
        }
        return ModularUI.of(ui,holder.player);
    }
}
