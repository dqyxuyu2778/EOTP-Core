package dev.eotp.core.compat.aurora;

import dev.eotp.core.machine.processing.WorkCycle;
import dev.eotp.core.machine.processing.MachineOutputs;
import com.hollingsworth.arsnouveau.api.util.SourceUtil;
import com.hollingsworth.arsnouveau.common.block.ITickable;
import com.hollingsworth.arsnouveau.common.block.TickableModBlock;
import dev.eotp.core.EOTPCore;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.*;
import net.neoforged.neoforge.registries.*;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.*;

public final class FluidImbuement extends TickableModBlock {
    static final int CAPACITY = 1000;
    private static final int SOURCE_RANGE = 2;
    private static final String ID = "fluid_imbuement_chamber";
    public static final DeferredBlock<FluidImbuement> BLOCK = EOTPCore.BLOCKS.register(ID,FluidImbuement::new);
    private static final DeferredItem<BlockItem> ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
    public static final Supplier<BlockEntityType<Tile>> TYPE = EOTPCore.ENTITIES.register(ID,
            () -> BlockEntityType.Builder.of(Tile::new,BLOCK.get()).build(null));
    private static final VoxelShape SHAPE = Shapes.or(Block.box(0,0,0,16,3,16),Block.box(2,3,2,14,12.25,14));
    public FluidImbuement() { super(defaultProperties().noOcclusion()); }
    static void register(IEventBus bus) {
        FluidImbuementRecipe.register(bus);
        bus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(Capabilities.FluidHandler.BLOCK,
                TYPE.get(),(tile,face) -> tile.port));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS) e.accept(ITEM.get());
        });
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx) { return SHAPE; }
    @Override public Tile newBlockEntity(BlockPos p,BlockState s) { return new Tile(p,s); }
    @Override public ItemInteractionResult useItemOn(ItemStack item,BlockState state,Level level,BlockPos p,
            Player player,InteractionHand hand,BlockHitResult hit) {
        if (FluidUtil.getFluidHandler(item).isPresent() && level.getBlockEntity(p) instanceof Tile tile) {
            var handler = player.isShiftKeyDown() ? tile.port.input : tile.port;
            if (level.isClientSide || FluidUtil.interactWithFluidHandler(player,hand,handler))
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    public static final class Tile extends BlockEntity implements ITickable {
        private final ChamberPort port = new ChamberPort(CAPACITY,this::allowed,this::mark,true);
        private RecipeManager.CachedCheck<FluidImbuementRecipe.Input,FluidImbuementRecipe> queries;
        private FluidStack pending = FluidStack.EMPTY, original = FluidStack.EMPTY;
        private final WorkCycle cycle = new WorkCycle();
        private long nextAttempt;
        private boolean batching;
        private long lastSync;
        private Tile(BlockPos pos,BlockState state) { super(TYPE.get(),pos,state); }

        private boolean allowed(FluidStack stack) {
            if (stack.isEmpty() || level==null) return false;
            for (var holder : level.getRecipeManager().getAllRecipesFor(FluidImbuementRecipe.TYPE.get()))
                if (holder.value().accepts(stack)) return true;
            return false;
        }
        private void mark() {
            setChanged();
            if (batching || level==null || level.isClientSide) return;
            level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
        }
        private boolean begin() {
            if (queries==null) queries=RecipeManager.createCheck(FluidImbuementRecipe.TYPE.get());
            var match = queries.getRecipeFor(new FluidImbuementRecipe.Input(port.input.getFluid()),level).orElse(null);
            if (match==null) return false;
            var recipe = match.value();
            if (!MachineOutputs.fits(port.output,recipe.output())) return false;
            int amount=recipe.input().getAmount();
            if (port.input.drain(recipe.input(),SIMULATE).getAmount()!=amount) return false;
            // SourceUtil collects from ordinary providers, rolls back a short draw and shows the native transfer.
            var paid = SourceUtil.takeSourceMultipleWithParticles(worldPosition,level,SOURCE_RANGE,recipe.source());
            if (paid==null || paid.isEmpty()) return false;
            // Reserve exactly one batch. It survives unload and a recipe reload never charges it twice.
            batching=true;
            try {
                original = port.input.drain(recipe.input(),EXECUTE);
                pending=recipe.output().copy();
                cycle.reserve(recipe.duration());
            } finally { batching=false; }
            mark();
            return true;
        }
        @Override public void tick() {
            if (level==null || level.isClientSide) return;
            if (pending.isEmpty() && port.input.isEmpty()) return;
            if (level.hasNeighborSignal(worldPosition)) {
                if (cycle.setRunning(false)) mark();
                return;
            }
            long now=level.getGameTime();
            if (pending.isEmpty()) {
                if (now<nextAttempt) return;
                if (!begin()) { nextAttempt=now+5; return; }
            }
            if (cycle.setRunning(true)) mark();
            if (cycle.tickReserved()) level.blockEntityChanged(worldPosition);
            if (!cycle.complete() || !MachineOutputs.fits(port.output,pending)) return;
            batching=true;
            try {
                port.output.fill(pending,EXECUTE);
                pending=FluidStack.EMPTY;
                original=FluidStack.EMPTY;
                cycle.clear();
            } finally { batching=false; }
            mark();
        }
        public boolean running() { return cycle.running(); }
        public float progress(float partial) {
            return level==null ? 0 : cycle.projected(level.getGameTime()-lastSync,partial);
        }
        public FluidStack startFluid() {
            if (!original.isEmpty()) return original;
            return !port.output.isEmpty() ? port.output.getFluid() : port.input.getFluid();
        }
        public FluidStack targetFluid() { return pending; }
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registry) {
            super.saveAdditional(tag,registry);
            port.save(tag,registry);
            if (!pending.isEmpty()) {
                tag.put("Original",original.save(registry));
                tag.put("Pending",pending.save(registry));
                cycle.save(tag,registry);
            }
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registry) {
            super.loadAdditional(tag,registry);
            port.load(tag,registry);
            pending=FluidStack.parseOptional(registry,tag.getCompound("Pending"));
            original=FluidStack.parseOptional(registry,tag.getCompound("Original"));
            if (original.isEmpty() || pending.isEmpty() || pending.getAmount()>CAPACITY || tag.getInt("Duration")<=0) {
                original=FluidStack.EMPTY;
                pending=FluidStack.EMPTY;
            }
            if (pending.isEmpty()) cycle.clear();
            else cycle.load(tag,registry);
            lastSync=level==null ? 0L : level.getGameTime();
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider registry) { return saveWithoutMetadata(registry); }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
