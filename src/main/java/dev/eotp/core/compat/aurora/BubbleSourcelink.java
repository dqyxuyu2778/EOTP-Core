package dev.eotp.core.compat.aurora;

import com.hollingsworth.arsnouveau.common.block.VitalicSourcelinkBlock;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.sourcelink.SourcelinkShapes;
import dev.eotp.core.integration.resonance.SourceResonance;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.registries.*;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;

public final class BubbleSourcelink extends VitalicSourcelinkBlock {
    private static final String ID="bubble_sourcelink";
    private static final ResourceLocation SODA=ResourceLocation.fromNamespaceAndPath("kubejs","sourceberry_soda");
    public static final DeferredBlock<BubbleSourcelink> BLOCK=EOTPCore.BLOCKS.register(ID,BubbleSourcelink::new);
    private static final DeferredItem<BlockItem> ITEM=EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    public static final Supplier<BlockEntityType<Tile>> TYPE=EOTPCore.ENTITIES.register(ID,
            () -> BlockEntityType.Builder.of(Tile::new,BLOCK.get()).build(null));
    static void register(IEventBus bus) {
        bus.addListener((RegisterCapabilitiesEvent e) -> {
            e.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY,TYPE.get(),(tile,side)->tile.getSourceStorage());
            e.registerBlockEntity(Capabilities.FluidHandler.BLOCK,TYPE.get(),(tile,side) -> tile.port);
        });
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(ITEM.get());
        });
    }
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SourcelinkShapes.BUBBLE;
    }

    @Override public Tile newBlockEntity(BlockPos pos,BlockState state) { return new Tile(pos,state); }
    @Override public ItemInteractionResult useItemOn(ItemStack item,BlockState state,Level level,BlockPos p,
            Player player,InteractionHand hand,BlockHitResult hit) {
        if (FluidUtil.getFluidHandler(item).isPresent() && level.getBlockEntity(p) instanceof Tile tile) {
            var handler = player.isShiftKeyDown() ? tile.port.input : tile.port;
            if (level.isClientSide || FluidUtil.interactWithFluidHandler(player,hand,handler))
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(item,state,level,p,player,hand,hit);
    }
    private static boolean soda(FluidStack s) {
        return !s.isEmpty() && SODA.equals(BuiltInRegistries.FLUID.getKey(s.getFluid()));
    }
    public static final class Tile extends AuroraLink.Tile {
        private final ChamberPort port = new ChamberPort(1000,BubbleSourcelink::soda,this::changed,false);
        private int clock;
        private boolean processing, taking;
        private Tile(BlockPos pos,BlockState state) { super(TYPE.get(),pos,state,SpecialSource.BUBBLE); }
        private void changed() {
            if (level!=null && !level.isClientSide && !taking) updateBlock();
            setChanged();
        }
        public FluidStack liquid() { return port.input.getFluid(); }
        public boolean active() { return processing; }
        @Override public void tick() {
            if (!(level instanceof ServerLevel world)) return;
            var tank=(AuroraTank)getSourceStorage();
            if (!isDisabled && world.getGameTime()%100==0 && tank.specialAmount()>0)
                sendToNearest(world,tank);
            boolean ready=!isDisabled && port.input.getFluidAmount()>=100 && soda(liquid())
                    && tank.receive(SpecialSource.BUBBLE,20,true)==20;
            if (processing!=ready) { processing=ready; changed(); }
            if (!ready) return;
            if (++clock<10) { level.blockEntityChanged(worldPosition); return; }
            clock=0;
            taking=true;
            try {
                port.input.drain(100,EXECUTE);
                if (port.input.getFluidAmount()<100) processing=false;
                tank.receive(SpecialSource.BUBBLE,20,false);
            } finally { taking=false; }
            setChanged();
            SourceResonance.produced(this);
        }
        @Override public void saveAdditional(CompoundTag tag,HolderLookup.Provider registry) {
            super.saveAdditional(tag,registry);
            port.save(tag,registry);
            tag.putInt("BubbleClock",clock);
            tag.putBoolean("Carbonating",processing);
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registry) {
            super.loadAdditional(tag,registry);
            port.load(tag,registry);
            clock=Math.clamp(tag.getInt("BubbleClock"),0,9);
            processing=tag.getBoolean("Carbonating");
        }
    }
}
