package dev.eotp.core.compat.essentiaarray;

import appeng.api.config.Actionable;
import appeng.api.networking.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.*;
import appeng.api.storage.*;
import appeng.api.util.AECableType;
import net.minecraft.core.*;
import net.minecraft.core.component.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import java.util.*;

public final class ArrayPort extends ArrayMember<ArrayPort> implements IStorageProvider {
    // Read old ports and transfer existing balances into physical cells. No new deposits are accepted here.
    private final AspectInventory legacy = new AspectInventory(Long.MAX_VALUE, Integer.MAX_VALUE);
    private boolean energized;
    private boolean migrationDirty = true;
    private NexusMenu.CellStock cellStock;
    private Rotation clientFormation;
    private List<ResourceLocation> visualKeys = List.of();
    private long stockRevision;
    long stockRevision() { return stockRevision; }
    NexusMenu.CellStock cellStock() {
        if (cellStock != null) return cellStock;
        var snapshot = new NexusMenu.StockBuilder();
        visitDrives(drive -> drive.visitCells(snapshot::add));
        return cellStock = snapshot.finish();
    }
    boolean isOperating() { return energized && getMainNode().isActive(); }
    private boolean structureDirty = true;

    public ArrayPort(BlockPos pos, BlockState state) {
        super(EssentiaArray.PORT.get(),pos,state);
        getMainNode().setInWorldNode(true).setIdlePowerUsage(0).setVisualRepresentation(state.getBlock())
                .addService(IStorageProvider.class,this);
    }
    EssentiaArray.Tier tier() { return ((ArrayBlock<?>)getBlockState().getBlock()).tier; }
    public Rotation formation() {
        return level != null && level.isClientSide ? clientFormation : cluster == null ? null : cluster.rotation;
    }
    public List<ResourceLocation> visibleAspects() { return visualKeys; }
    @Override public Set<Direction> getGridConnectableSides(appeng.api.orientation.BlockOrientation orientation) {
        return EnumSet.allOf(Direction.class);
    }
    @Override public AECableType getCableConnectionType(Direction side) { return AECableType.SMART; }
    @Override public void updateCluster(ArrayCluster next) {
        energized = false;
        super.updateCluster(next);
        invalidateVisuals();
        if (getMainNode().isReady()) IStorageProvider.requestUpdate(getMainNode());
        markForClientUpdate();
    }
    private boolean visualsDirty = true;
    void invalidateVisuals() {
        visualsDirty = true;
        migrationDirty = true;
        cellStock = null;
        stockRevision++;
    }
    void refreshDrives() {
        invalidateVisuals();
        if (getMainNode().isReady()) IStorageProvider.requestUpdate(getMainNode());
    }
    private void visitDrives(java.util.function.Consumer<ArrayDrive> visitor) {
        if (cluster == null || cluster.isDestroyed()) return;
        for (var drive : cluster.drives) if (!drive.isRemoved()) visitor.accept(drive);
    }
    void invalidateStructure() { structureDirty = true; }
    void tickServer() {
        // A block inserted deep in the aperture can be out of neighbor notification range.
        if (structureDirty || (level.getGameTime()+worldPosition.asLong())%20 == 0) {
            structureDirty = false;
            ((ArrayCalculator)calculator).reconcile((net.minecraft.server.level.ServerLevel)level,this);
            if (cluster != null) cluster.updateAppearance(level, hasExternalConnection());
        }
        boolean paid = cluster != null && !cluster.isDestroyed() && payOperatingCost();
        if (paid != energized) {
            energized = paid;
            if (getMainNode().isReady()) IStorageProvider.requestUpdate(getMainNode());
        }
        if (migrationDirty && energized && legacy.types() != 0) {
            migrateLegacy();
            migrationDirty = false;
        }
        if (visualsDirty && level.getGameTime() % 5 == 0) updateVisibleKeys();
    }
    private void updateVisibleKeys() {
        var ids = new TreeSet<ResourceLocation>();
        ids.addAll(cellStock().amounts().keySet());
        var next = List.copyOf(ids);
        if (!next.equals(visualKeys)) {
            visualKeys = next;
            markForClientUpdate();
        }
        visualsDirty = false;
    }
    private boolean hasExternalConnection() {
        var node = getMainNode().getNode();
        if (node == null) return false;
        for (var connection : node.getInWorldConnections().values()) {
            var owner = connection.getOtherSide(node).getOwner();
            if (!(owner instanceof ArrayMember<?> member) || member.getCluster() != cluster) return true;
        }
        return false;
    }
    private boolean payOperatingCost() {
        final var units = cluster.capacitors;
        double charge = 0;
        double demand = 0;
        for (var unit : units) {
            charge += unit.getAECurrentPower();
            demand += unit.getAEMaxPower() - unit.getAECurrentPower();
        }
        double cost = ArrayCapacitor.toAE(1000);
        var grid = getMainNode().getGrid();
        double drawn = 0;
        if (grid != null && getMainNode().isActive() && hasExternalConnection()) {
            // Smooth recharging: at most one extra operating tick goes into the buffer per tick.
            double request = Math.min(cost + demand, 2 * cost);
            var energy = grid.getEnergyService();
            if (units.isEmpty() && energy.extractAEPower(cost, Actionable.SIMULATE,
                    appeng.api.config.PowerMultiplier.ONE) < cost) return false;
            drawn = energy.extractAEPower(request, Actionable.MODULATE, appeng.api.config.PowerMultiplier.ONE);
        }
        boolean paid = charge + drawn >= cost;
        double balance = paid ? drawn - cost : drawn;
        for (var unit : units) {
            if (balance == 0) break;
            if (balance > 0) balance = unit.injectAEPower(balance, Actionable.MODULATE);
            else balance += unit.extractAEPower(-balance, Actionable.MODULATE, appeng.api.config.PowerMultiplier.ONE);
        }
        return paid;
    }
    private void migrateLegacy() {
        var balances = new HashMap<ResourceLocation,Long>();
        legacy.forEach(balances::put);
        visitDrives(drive -> drive.visitCells(cell -> {
            var entries = balances.entrySet().iterator();
            while (entries.hasNext()) {
                var entry = entries.next();
                AEKey key = ArcaneResource.decode(entry.getKey());
                if (key == null) continue;
                long accepted = cell.insert(key, entry.getValue(), Actionable.MODULATE, IActionSource.ofMachine(this));
                if (accepted == 0) continue;
                legacy.extract(entry.getKey(), accepted, true);
                long left = entry.getValue() - accepted;
                if (left == 0) entries.remove(); else entry.setValue(left);
                setChanged();
            }
        }));
    }
    @Override public void mountInventories(IStorageMounts mounts) {
        if (cluster != null && !cluster.isDestroyed() && energized)
            visitDrives(drive -> drive.mount(mounts));
    }
    @Override public void saveAdditional(CompoundTag tag,HolderLookup.Provider regs) {
        super.saveAdditional(tag,regs);
        if (legacy.types() != 0) tag.put("essentia",legacy.save());
    }
    @Override public void loadTag(CompoundTag tag,HolderLookup.Provider regs) {
        super.loadTag(tag,regs);
        if (tag.contains("grid") && !getMainNode().isReady()) getMainNode().loadFromNBT(tag.getCompound("grid"));
        legacy.load(tag.getCompound("essentia"));
        stockRevision++;
    }
    @Override protected void collectImplicitComponents(DataComponentMap.Builder out){
        super.collectImplicitComponents(out);
        if(legacy.types()>0)out.set(DataComponents.CUSTOM_DATA,CustomData.of(legacy.save()));
    }
    @Override protected void applyImplicitComponents(DataComponentInput input){
        super.applyImplicitComponents(input);
        var data=input.get(DataComponents.CUSTOM_DATA);if(data!=null){ legacy.load(data.copyTag()); stockRevision++; }
    }
    @Override protected void writeToStream(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        super.writeToStream(buffer);
        buffer.writeByte(cluster == null ? -1 : cluster.rotation.ordinal());
        buffer.writeCollection(cluster == null ? List.<ResourceLocation>of() : visualKeys, (buf,key)->buf.writeResourceLocation(key));
    }
    @Override protected boolean readFromStream(net.minecraft.network.RegistryFriendlyByteBuf buffer) {
        boolean changed = super.readFromStream(buffer);
        int rotation = buffer.readByte();
        Rotation next = rotation < 0 ? null : Rotation.values()[rotation];
        var keys = buffer.readList(buf -> buf.readResourceLocation());
        changed |= next != clientFormation || !keys.equals(visualKeys);
        clientFormation = next;
        visualKeys = List.copyOf(keys);
        return changed;
    }
}
