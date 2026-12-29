package dev.eotp.core.compat.extendedjar;

import appeng.api.config.Actionable;
import appeng.api.networking.GridFlags;
import appeng.api.networking.security.IActionSource;
import appeng.api.orientation.*;
import appeng.api.stacks.AEKey;
import appeng.api.storage.StorageHelper;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import appeng.util.ConfigInventory;
import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import dev.eotp.core.compat.aurora.*;
import gripe._90.arseng.me.key.SourceKey;
import java.util.Set;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.level.block.state.BlockState;

public final class ExtendedJarEntity extends AENetworkedBlockEntity implements ISourceCap, SpecialSourcePort {
    private final IActionSource actor = IActionSource.ofMachine(this);
    final ConfigInventory mark = ConfigInventory.configTypes(1).supportedType(SourceKey.KEY.getType())
            .slotFilter(ExtendedJarEntity::allowed).changeListener(this::markChanged).build();
    int displayAmount;
    private boolean accessingNetwork;

    public ExtendedJarEntity(BlockPos pos, BlockState state) {
        super(ExtendedJar.ENTITY.get(), pos, state);
        getMainNode().setFlags(GridFlags.REQUIRE_CHANNEL);
    }
    static boolean allowed(AEKey key) {
        return key == SourceKey.KEY || AuroraKeys.kind(key) != null;
    }
    private int markIndex() {
        var key = mark.getKey(0);
        var kind=AuroraKeys.kind(key);
        return key==SourceKey.KEY ? 1 : kind==null ? 0 : kind.jarState+1;
    }
    private void markChanged() {
        if (level != null && !level.isClientSide) {
            saveChanges();
            updateDisplay();
        }
    }
    void updateDisplay() {
        int index = markIndex();
        if (getBlockState().getValue(ExtendedJar.MARK) != index)
            level.setBlock(worldPosition, getBlockState().setValue(ExtendedJar.MARK,index), 3);
        // The model and comparator saturate at 10,000. Let AE stop scanning as soon
        // as that much is available. Capability reads below still request the full amount.
        int amount = transact(mark.getKey(0), 10_000, false, true, false);
        if (displayAmount != amount) {
            displayAmount = amount;
            markForUpdate();
            level.updateNeighbourForOutputSignal(worldPosition,getBlockState().getBlock());
        }
    }
    @Override public Set<Direction> getGridConnectableSides(BlockOrientation orientation) {
        return Set.of(Direction.UP, Direction.DOWN, orientation.getSide(RelativeSide.BACK));
    }
    // Some grids also expose this jar to a storage bus. Never re-enter the same adapter.
    private int transact(AEKey key, long amount, boolean insert, boolean simulate, boolean powered) {
        if (key == null || key != mark.getKey(0) || amount <= 0 || accessingNetwork || !getMainNode().isActive()) return 0;
        var grid = getMainNode().getGrid();
        if (grid == null) return 0;
        long limit = Math.min(Integer.MAX_VALUE, amount);
        var mode = simulate ? Actionable.SIMULATE : Actionable.MODULATE;
        var inventory = grid.getStorageService().getInventory();
        accessingNetwork = true;
        try {
            if (!powered) return (int) (insert ? inventory.insert(key,limit,mode,actor) : inventory.extract(key,limit,mode,actor));
            return (int) (insert ? StorageHelper.poweredInsert(grid.getEnergyService(),inventory,key,limit,actor,mode)
                    : StorageHelper.poweredExtraction(grid.getEnergyService(),inventory,key,limit,actor,mode));
        } finally { accessingNetwork = false; }
    }
    private int stored() { return transact(mark.getKey(0), Integer.MAX_VALUE, false, true, false); }
    @Override public SpecialSource kind() { return AuroraKeys.kind(mark.getKey(0)); }
    @Override public int specialAmount() { return kind() == null ? 0 : stored(); }
    @Override public boolean acceptsExternalSpecial() { return kind() != null && getMainNode().isActive(); }
    @Override public int receive(SpecialSource kind,long amount,boolean simulate) {
        return kind == null ? 0 : transact(AuroraKeys.key(kind),amount,true,simulate,true);
    }
    @Override public int extract(SpecialSource kind,long amount,boolean simulate) {
        return kind == null ? 0 : transact(AuroraKeys.key(kind),amount,false,simulate,true);
    }
    @Override public int getSource() { return mark.getKey(0) == SourceKey.KEY ? stored() : 0; }
    @Override public int getSourceCapacity() { return transact(SourceKey.KEY,Integer.MAX_VALUE,true,true,false); }
    @Override public int getMaxExtract() { return mark.getKey(0) == SourceKey.KEY && getMainNode().isActive() ? Integer.MAX_VALUE : 0; }
    @Override public int getMaxReceive() { return getMaxExtract(); }
    @Override public boolean canAcceptSource(int amount) { return amount > 0 && receiveSource(amount,true) == amount; }
    @Override public boolean canProvideSource(int amount) { return amount > 0 && extractSource(amount,true) == amount; }
    @Override public int receiveSource(int amount,boolean simulate) { return transact(SourceKey.KEY,amount,true,simulate,true); }
    @Override public int extractSource(int amount,boolean simulate) { return transact(SourceKey.KEY,amount,false,simulate,true); }
    @Override public void setSource(int amount) { throw new UnsupportedOperationException("Network-backed source"); }
    @Override public void setMaxSource(int amount) { throw new UnsupportedOperationException("Network-backed source"); }
    @Override public void loadTag(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadTag(tag,registries); mark.readFromChildTag(tag,"SourceFilter",registries);
    }
    @Override public void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag,registries); mark.writeToChildTag(tag,"SourceFilter",registries);
    }
    @Override protected void writeToStream(RegistryFriendlyByteBuf buf) {
        super.writeToStream(buf); buf.writeVarInt(displayAmount);
    }
    @Override protected boolean readFromStream(RegistryFriendlyByteBuf buf) {
        boolean changed = super.readFromStream(buf);
        int before = displayAmount; displayAmount = buf.readVarInt(); return changed || before != displayAmount;
    }
}
