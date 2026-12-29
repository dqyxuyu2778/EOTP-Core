package dev.eotp.core.fusion;

import dev.eotp.core.machine.processing.WorkCycle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

public final class FusionCore extends BlockEntity implements FusionSignalBlock.Host, FusionControl.Inventory {
    static final int WORK_TICKS = 97;
    private final FusionControl control = FusionSignalBlock.attach(this, this);
    private List<FusionInjector> available = List.of();
    private RecipeHolder<FusionRecipe> match;
    private BlockPos[] positions = new BlockPos[0];
    private FusionLedger ledger;
    private UUID token;
    private ResourceLocation recipeId;
    private final WorkCycle work = new WorkCycle();
    private boolean suspended;
    private long scannedAt = Long.MIN_VALUE;
    private long watchUntil;
    private long visualStart;
    private FusionControl.Stage visual = FusionControl.Stage.IDLE;
    private int lastCharge;
    private boolean committing;
    private boolean destroyed;
    private CompoundTag cachedBank;

    final ItemStackHandler items = new ItemStackHandler(2) {
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == 0 && !running() && !destroyed; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (running() || destroyed) return ItemStack.EMPTY;
            return super.extractItem(slot, amount, simulate);
        }
        @Override protected void onContentsChanged(int index) {
            if (committing || level == null || level.isClientSide || destroyed) return;
            setChanged();
            refresh();
            sync();
        }
    };
    // External automation inserts the catalyst and only extracts the finished product.
    final IItemHandler automation = new IItemHandler() {
        public int getSlots() { return 2; }
        public ItemStack getStackInSlot(int i) { return items.getStackInSlot(i); }
        public int getSlotLimit(int i) { return items.getSlotLimit(i); }
        public boolean isItemValid(int i, ItemStack s) { return items.isItemValid(i, s); }
        public ItemStack insertItem(int i, ItemStack s, boolean simulate) {
            return i == 0 ? items.insertItem(i, s, simulate) : s;
        }
        public ItemStack extractItem(int i, int amount, boolean simulate) {
            return i == 1 ? items.extractItem(i, amount, simulate) : ItemStack.EMPTY;
        }
    };

    FusionCore(BlockPos pos, BlockState state) { super(FusionMachines.CORES.get(), pos, state); }
    @Override public FusionControl fusionControl() { return control; }
    boolean running() { return token != null; }
    private ItemStack catalyst() { return items.getStackInSlot(0); }
    @Override public boolean hasOutput() { return !items.getStackInSlot(1).isEmpty(); }
    private void sync() {
        if (level != null && !level.isClientSide && !isRemoved() && !destroyed)
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }
    private FusionRecipe.Input input(List<FusionInjector> list) {
        return new FusionRecipe.Input(catalyst(), list.stream()
                .map(in -> new FusionRecipe.LoadedPort(in.typeId(), in.contents())).toList());
    }
    void refresh() {
        if (level == null || level.isClientSide || running() || destroyed) return;
        rescan();
        control.changed();
    }
    @Override public void rescan() {
        if (running() || destroyed || level == null || level.isClientSide) return;
        scannedAt = level.getGameTime();
        available = FusionGrid.occupied(level, worldPosition);
        cachedBank = null;
        match = (catalyst().isEmpty() || available.isEmpty() || available.stream().anyMatch(FusionInjector::locked))
                ? null : level.getRecipeManager().getRecipeFor(FusionRecipe.TYPE, input(available), level).orElse(null);
    }
    @Override public boolean canStart() {
        return !destroyed && !running() && match != null && !hasOutput() && !catalyst().isEmpty();
    }
    @Override public boolean lockForBatch() {
        if (!canStart() || available.stream().anyMatch(FusionInjector::locked)) return false;
        int[] indices = match.value().assignment(input(available));
        if (indices == null) return false;
        var sorted = new ArrayList<FusionInjector>(indices.length);
        for (int i : indices) sorted.add(available.get(i));
        available = List.copyOf(sorted);
        cachedBank = null;
        positions = available.stream().map(BlockEntity::getBlockPos).toArray(BlockPos[]::new);
        token = UUID.randomUUID();
        recipeId = match.id();
        work.clear();
        lastCharge = 0;
        ledger = new FusionLedger(match.value().energy(), positions.length, new long[0]);
        for (int i=0; i<positions.length; i++) available.get(i).attach(worldPosition, token, i);
        setChanged();
        return true;
    }
    boolean owns(UUID id, int i, BlockPos pos) {
        return !destroyed && running() && token.equals(id) && i >= 0 && i < positions.length && positions[i].equals(pos);
    }
    int energyAt(int i, boolean max) {
        if (ledger == null || i < 0 || i >= ledger.count()) return 0;
        return (int)Math.min(Integer.MAX_VALUE, max ? ledger.target(i) : ledger.stored(i));
    }
    int receive(int slot, int offered, boolean simulate) {
        if (!running() || destroyed || suspended || control.stage() != FusionControl.Stage.CHARGING) return 0;
        int amount = ledger.accept(slot, offered, simulate);
        if (!simulate && amount > 0) setChanged();
        return amount;
    }
    private boolean loaded() {
        for (BlockPos p : positions) if (!level.hasChunkAt(p)) return false;
        return true;
    }
    private boolean checkPorts() {
        if (recipeId == null || level == null || !loaded()) return false;
        var found = level.getRecipeManager().byKey(recipeId).orElse(null);
        if (found == null || !(found.value() instanceof FusionRecipe recipe) || recipe.energy() != ledger.cost()
                || recipe.injectors().size() != positions.length || !recipe.catalyst().test(catalyst())) return false;
        var open = FusionGrid.occupied(level,worldPosition);
        if (open.size() != positions.length) return false;
        var visible = new HashSet<>(open);
        var ordered = new ArrayList<FusionInjector>(positions.length);
        for (int i=0;i<positions.length;i++) {
            if (!(level.getBlockEntity(positions[i]) instanceof FusionInjector port) || !visible.remove(port)
                    || !port.belongs(worldPosition, token, i)
                    || !recipe.injectors().get(i).accepts(new FusionRecipe.LoadedPort(port.typeId(),port.contents()))) return false;
            ordered.add(port);
        }
        available = List.copyOf(ordered);
        match = new RecipeHolder<>(recipeId,recipe);
        return true;
    }
    @Override public boolean stillMatches() {
        if (!running() || hasOutput() || catalyst().isEmpty() || destroyed) return false;
        if (match == null || level.getGameTime() % 10 == 0 || work.ticks() >= WORK_TICKS-1) return checkPorts();
        for (int i=0; i<available.size(); ++i) {
            var in = available.get(i);
            if (in.isRemoved() || !in.belongs(worldPosition,token,i) || in.contents().isEmpty()) return false;
        }
        return true;
    }
    @Override public boolean charged() { return ledger != null && ledger.charged(); }
    @Override public boolean advance() { setChanged(); return work.advance(WORK_TICKS, 1); }
    @Override public void commit() {
        // checked again on the server at the final frame, including the beam path and each held catalyst.
        if (!charged() || !checkPorts() || hasOutput()) return;
        ItemStack result = match.value().assemble(input(available), level.registryAccess());
        if (result.isEmpty()) return;
        committing = true;
        try {
            var remain = catalyst().copy();
            remain.shrink(1);
            items.setStackInSlot(0, remain);
            for (int i=0; i<positions.length; i++)
                if (match.value().injectors().get(i).consume()) available.get(i).consume();
            items.setStackInSlot(1, result);
        } finally { committing = false; }
    }
    @Override public void release() {
        if (level != null && token != null) {
            for (BlockPos pos : positions) {
                if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof FusionInjector in) in.release(token);
            }
        }
        available = List.of();
        match = null;
        recipeId = null;
        token = null;
        positions = new BlockPos[0];
        ledger = null;
        cachedBank = null;
        work.clear();
        lastCharge = 0;
        suspended = false;
        scannedAt = Long.MIN_VALUE;
        setChanged();
    }
    void interrupted() {
        if (running() && !committing) {
            control.abort();
            notifyStage();
        }
    }
    void destroy() {
        destroyed = true;
        interrupted();
        for (int n=0; n<2; n++) {
            ItemStack material = items.getStackInSlot(n);
            items.setStackInSlot(n, ItemStack.EMPTY);
            if (!material.isEmpty()) Block.popResource(level, worldPosition, material);
        }
    }
    private void notifyStage() {
        visual = control.stage();
        visualStart = level.getGameTime() - (visual == FusionControl.Stage.CRAFTING ? work.ticks() : 0);
        setChanged();
        sync();
    }
    void serverTick() {
        if (destroyed || level == null) return;
        if (!running()) {
            long now = level.getGameTime();
            boolean watched = now <= watchUntil;
            if (watched || !catalyst().isEmpty()) {
                if (scannedAt != Long.MIN_VALUE && now-scannedAt < (watched ? 5 : 20)) return;
                if (!watched && match == null && level.getRecipeManager().getAllRecipesFor(FusionRecipe.TYPE).isEmpty()) {
                    scannedAt = now;
                    return;
                }
                refresh();
            }
            return;
        }
        if (!loaded()) {
            if (!suspended) { suspended = true; notifyStage(); }
            return;
        }
        if (suspended) { suspended = false; match = null; notifyStage(); }
        control.tick();
        if (control.stage() != visual) notifyStage();
        else if (ledger != null && ledger.percent() / 5 != lastCharge / 5) {
            lastCharge = ledger.percent();
            sync();
        }
    }
    FusionControl.Stage visualStage() { return suspended ? FusionControl.Stage.IDLE : visual; }
    int visualPower() { return lastCharge; }
    long visualStart() { return visualStart; }
    BlockPos[] beams() { return positions; }
    ItemStack displayItem() { return hasOutput() ? items.getStackInSlot(1) : catalyst(); }
    String view() {
        return switch (control.stage()) {
            case START, CHARGING -> "charge:" + (ledger == null ? 0 : ledger.percent());
            case CRAFTING -> "mix:" + work.ticks() * 100 / WORK_TICKS;
            case IDLE -> hasOutput() ? "done" : catalyst().isEmpty() ? "empty" : canStart() ? "ready" : "missing";
        };
    }
    CompoundTag bankView() {
        if (level == null || level.isClientSide) return new CompoundTag();
        watchUntil = level.getGameTime() + 12;
        if (cachedBank != null) return cachedBank;
        CompoundTag result = new CompoundTag();
        ListTag slots = new ListTag();
        for (var port : available)
            if (!port.contents().isEmpty()) slots.add(port.contents().save(level.registryAccess()));
        result.put("Sides", slots);
        if (match != null) result.put("Preview", match.value().result().save(level.registryAccess()));
        cachedBank = result;
        return result;
    }

    private CompoundTag visualTag(CompoundTag tag, HolderLookup.Provider lookups) {
        tag.put("Inventory", items.serializeNBT(lookups));
        tag.putString("Phase", control.stage().name());
        tag.putLong("VisualSince", visualStart);
        tag.putInt("Percent", ledger == null ? 0 : ledger.percent());
        tag.putBoolean("Suspended", suspended);
        if (running()) {
            long[] coords = new long[positions.length];
            for (int i=0; i<positions.length; i++) coords[i] = positions[i].asLong();
            tag.putLongArray("Beams", coords);
        }
        return tag;
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.saveAdditional(tag, r);
        visualTag(tag,r);
        if (running()) {
            tag.putUUID("Batch",token);
            tag.putString("Recipe",recipeId.toString());
            tag.putLong("Cost",ledger.cost());
            tag.putLongArray("Charges",ledger.save());
            tag.putInt("Work",work.ticks());
        }
    }
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider r) {
        super.loadAdditional(tag, r);
        if (tag.contains("Inventory")) items.deserializeNBT(r, tag.getCompound("Inventory"));
        try { visual = FusionControl.Stage.valueOf(tag.getString("Phase")); }
        catch (IllegalArgumentException invalid) { visual = FusionControl.Stage.IDLE; }
        visualStart = tag.getLong("VisualSince");
        lastCharge = Math.clamp(tag.getInt("Percent"),0,100);
        suspended = tag.getBoolean("Suspended");
        long[] raw = tag.getLongArray("Beams");
        positions = new BlockPos[raw.length <= FusionLayout.MATERIAL_LIMIT ? raw.length : 0];
        for (int i=0;i<positions.length;i++) positions[i] = BlockPos.of(raw[i]);
        match = null;
        cachedBank = null;
        if (!tag.hasUUID("Batch")) return; // client gets no ledger or recipe state
        if (visual == FusionControl.Stage.IDLE || positions.length == 0 || tag.getLong("Cost") < 0) return;
        recipeId = ResourceLocation.tryParse(tag.getString("Recipe"));
        if (recipeId == null) return;
        token = tag.getUUID("Batch");
        work.restore(Math.clamp(tag.getInt("Work"), 0, WORK_TICKS-1));
        ledger = new FusionLedger(tag.getLong("Cost"), positions.length, tag.getLongArray("Charges"));
        if (!ledger.charged() && visual == FusionControl.Stage.CRAFTING) {
            visual = FusionControl.Stage.CHARGING;
            work.clear();
        }
        control.restore(visual);
    }
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider r) { return visualTag(new CompoundTag(),r); }
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket() { return ClientboundBlockEntityDataPacket.create(this); }
}
