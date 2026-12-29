package dev.eotp.core.compat.aurora;

import dev.eotp.core.machine.processing.WorkCycle;
import com.hollingsworth.arsnouveau.common.block.ITickable;
import com.hollingsworth.arsnouveau.common.block.TickableModBlock;
import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.SourceEnchantingRecipe.Dose;
import java.util.ArrayList;
import java.util.function.Supplier;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** A source-fed apparatus on the native Arcane Core. Top outputs, sides and pedestals accept inputs. */
public final class SourceEnchanting extends TickableModBlock {
    public static final String APPARATUS = "source_enchanting_apparatus", PEDESTAL = "source_pedestal";
    public static final DeferredBlock<SourceEnchanting> CENTER = EOTPCore.BLOCKS.register(APPARATUS, () -> new SourceEnchanting(true));
    public static final DeferredBlock<SourceEnchanting> STAND = EOTPCore.BLOCKS.register(PEDESTAL, () -> new SourceEnchanting(false));
    public static final DeferredItem<BlockItem> CENTER_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(CENTER);
    public static final DeferredItem<BlockItem> STAND_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(STAND);
    public static final Supplier<BlockEntityType<Tile>> TYPE = EOTPCore.ENTITIES.register(APPARATUS,
            () -> BlockEntityType.Builder.of(Tile::new, CENTER.get(),STAND.get()).build(null));

    static void register(IEventBus bus) {
        SourceEnchantingRecipe.register(bus);
        bus.addListener((RegisterCapabilitiesEvent e) -> e.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY,
                TYPE.get(), (tile,face) -> tile.center && face==Direction.UP ? tile.product : tile.input));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey()==CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                e.accept(CENTER_ITEM.get());
                e.accept(STAND_ITEM.get());
            }
        });
    }

    private final boolean center;
    private SourceEnchanting(boolean center) {
        super(defaultProperties().noOcclusion());
        this.center=center;
    }
    @Override public VoxelShape getShape(BlockState s,BlockGetter l,BlockPos p,CollisionContext c) {
        return center ? EnchantingShapes.CENTER : EnchantingShapes.STAND;
    }
    @Override public Tile newBlockEntity(BlockPos pos,BlockState state) { return new Tile(pos,state); }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
            BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(BlockRegistry.SOURCE_JAR.get().asItem()) || stack.getCount()!=1 ||
                !(level.getBlockEntity(pos) instanceof Tile tile)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;
        SpecialSource kind=SpecialSource.in(stack);
        int count=kind==null ? BlockFillContents.get(stack) : (int)Math.clamp(stack.getOrDefault(kind.amountComponent(),0L),0,SourceEnchantingRecipe.CAPACITY);
        int after;
        if (player.isShiftKeyDown() || count==0) {
            var src=tile.center && !player.isShiftKeyDown() ? tile.product : tile.input;
            var stored=src.dose();
            if (stored==null || (count>0 && kind!=stored.special())) return ItemInteractionResult.FAIL;
            kind=stored.special();
            int room=SourceEnchantingRecipe.CAPACITY-count;
            after=count+(kind==null ? src.extractSource(room,false) : src.extract(kind,room,false));
        } else {
            after=count-(kind==null ? tile.input.receiveSource(count,false) : tile.input.receive(kind,count,false));
        }
        if (after==count) return ItemInteractionResult.FAIL;
        if (kind==null) {
            if (after==0) stack.remove(DataComponentRegistry.BLOCK_FILL_CONTENTS.get());
            else stack.set(DataComponentRegistry.BLOCK_FILL_CONTENTS.get(),new BlockFillContents(after));
        } else {
            if (after==0) stack.remove(kind.amountComponent());
            else stack.set(kind.amountComponent(),(long)after);
        }
        player.getInventory().setChanged();
        return ItemInteractionResult.CONSUME;
    }

    public static final class Tile extends BlockEntity implements ITickable {
        private final boolean center;
        private final EnchantingVessel input=new EnchantingVessel(false,this::sync,this::accepts);
        private final EnchantingVessel product=new EnchantingVessel(true,this::sync,kind -> false);
        private Dose pending, paid;
        private final WorkCycle cycle = new WorkCycle();
        private long lastSync, nextAttempt;

        Tile(BlockPos pos, BlockState state) {
            super(TYPE.get(),pos,state);
            center=state.is(CENTER.get());
        }
        public boolean center() { return center; }
        public boolean hasBase() {
            return center && level!=null && level.getBlockState(worldPosition.below()).is(BlockRegistry.ARCANE_CORE_BLOCK.get());
        }
        public Dose input() { return paid!=null ? paid : input.dose(); }
        public Dose output() { return product.dose(); }
        public Dose pending() { return pending; }
        public float progress(float partial) {
            return pending==null || level==null ? 0 : cycle.projected(level.getGameTime()-lastSync,partial);
        }
        private boolean accepts(SpecialSource kind) {
            if (level==null) return false;
            for (var holder:level.getRecipeManager().getAllRecipesFor(SourceEnchantingRecipe.TYPE.get())) {
                var recipe=holder.value();
                if (center) {
                    if (recipe.center().special()==kind) return true;
                } else for (var part:recipe.pedestals()) if (part.special()==kind) return true;
            }
            return false;
        }
        private void sync() {
            setChanged();
            if (level!=null && !level.isClientSide)
                level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),Block.UPDATE_CLIENTS);
        }

        /** A reservation is made on the server only after checking every vessel and output space. */
        private boolean begin(ServerLevel server) {
            var offered=input.dose();
            if (offered==null) return false;
            var available=new ArrayList<Dose>(8);
            var places=new ArrayList<Tile>(8);
            // Ars EnchantingApparatusTile.pedestalList uses the same three-block cube,
            // but filters on item-carrying pedestals. Never request an unloaded chunk.
            var lo=worldPosition.offset(-3,-3,-3);
            var hi=worldPosition.offset(3,3,3);
            for (int cx=lo.getX()>>4;cx<=(hi.getX()>>4);cx++)
                for (int cz=lo.getZ()>>4;cz<=(hi.getZ()>>4);cz++) {
                    var chunk=server.getChunkSource().getChunkNow(cx,cz);
                    if (chunk==null) continue;
                    for (var be:chunk.getBlockEntities().values()) {
                        if (!(be instanceof Tile t) || t.center || t.isRemoved()) continue;
                        var pos=t.worldPosition;
                        if (pos.getX()<lo.getX() || pos.getY()<lo.getY() || pos.getZ()<lo.getZ()
                                || pos.getX()>hi.getX() || pos.getY()>hi.getY() || pos.getZ()>hi.getZ()) continue;
                        var dose=t.input.dose();
                        if (dose!=null) {
                            if (places.size()==8) return false;
                            places.add(t);
                            available.add(dose);
                        }
                    }
                }
            if (available.isEmpty()) return false;
            var args=new SourceEnchantingRecipe.Input(offered,available);
            for (var holder:server.getRecipeManager().getAllRecipesFor(SourceEnchantingRecipe.TYPE.get())) {
                var recipe=holder.value();
                if (!product.canStore(recipe.result())) continue;
                int[] order=recipe.assign(args);
                if (order==null) continue;
                pending=recipe.result();
                paid=recipe.center();
                cycle.reserve(recipe.duration());
                input.pay(paid);
                for (int i=0;i<order.length;i++) {
                    var tile=places.get(order[i]);
                    var cost=recipe.pedestals().get(i);
                    tile.input.pay(cost);
                    if (cost.special()!=null) cost.special().showTransfer(level,tile.worldPosition,worldPosition);
                }
                return true;
            }
            return false;
        }
        private void pushAbove(ServerLevel server) {
            var v=product.dose();
            if (v==null) return;
            var above=worldPosition.above();
            var cap=server.getCapability(CapabilityRegistry.SOURCE_CAPABILITY,above,Direction.DOWN);
            if (cap==null) return;
            var type=v.special();
            int moved=type==null ? cap.receiveSource(v.amount(),false) :
                    cap instanceof SpecialSourcePort p && p.acceptsExternalSpecial() ? p.receive(type,v.amount(),false) : 0;
            if (moved>0) {
                product.pay(Dose.of(type,moved));
                if (type!=null) type.showTransfer(server,worldPosition,above);
            }
        }
        @Override public void tick() {
            if (!center || !(level instanceof ServerLevel server)) return;
            long now=server.getGameTime();
            if (now%10==0 && product.dose()!=null) pushAbove(server);
            if (pending==null && (now<nextAttempt || input.dose()==null)) return;
            if (!hasBase() || server.hasNeighborSignal(worldPosition)) {
                if (cycle.setRunning(false)) sync();
                nextAttempt=now+10;
                return;
            }
            if (pending==null) {
                nextAttempt=now+5;
                if (!begin(server)) return;
            }
            if (cycle.setRunning(true)) sync();
            if (cycle.tickReserved()) server.blockEntityChanged(worldPosition);
            if (!cycle.complete() || !product.canStore(pending)) return;
            Dose completed=pending;
            paid=null;
            pending=null;
            cycle.clear();
            product.finish(completed);
        }
        @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup) {
            super.saveAdditional(tag,lookup);
            EnchantingVessel.save(tag,"Input",input.dose());
            if (!center) return;
            EnchantingVessel.save(tag,"Product",product.dose());
            if (pending==null) return;
            EnchantingVessel.save(tag,"Paid",paid);
            EnchantingVessel.save(tag,"Pending",pending);
            cycle.save(tag,lookup);
        }
        @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider lookup) {
            super.loadAdditional(tag,lookup);
            input.restore(EnchantingVessel.read(tag,"Input"));
            if (!center) return;
            product.restore(EnchantingVessel.read(tag,"Product"));
            paid=EnchantingVessel.read(tag,"Paid");
            pending=EnchantingVessel.read(tag,"Pending");
            if (paid==null || pending==null || tag.getInt("Duration")<1) {
                paid=null;
                pending=null;
                cycle.clear();
            } else cycle.load(tag,lookup);
            lastSync=level==null?0:level.getGameTime();
            nextAttempt=0;
        }
        @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup) { return saveWithoutMetadata(lookup); }
        @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
    }
}
