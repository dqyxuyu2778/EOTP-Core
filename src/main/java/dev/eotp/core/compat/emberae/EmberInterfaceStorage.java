package dev.eotp.core.compat.emberae;

import appeng.api.config.Actionable;
import appeng.api.networking.security.IActionSource;
import appeng.api.storage.MEStorage;
import appeng.helpers.InterfaceLogic;
import com.rekindled.embers.power.DefaultEmberCapability;
import net.minecraft.nbt.CompoundTag;

/** Live view. The ME interface owns storage, the network owns routing, Embers owns the capability. */
public final class EmberInterfaceStorage extends DefaultEmberCapability {
    private final InterfaceLogic logic;
    private final IActionSource source;

    public EmberInterfaceStorage(InterfaceLogic logic) {
        this.logic = logic;
        source = IActionSource.ofMachine(logic);
    }

    private boolean online() {
        var node = logic.getActionableNode();
        return node != null && node.isActive();
    }

    private boolean marked() {
        var config = logic.getConfig();
        for (int i = 0; i < config.size(); i++)
            if (EmberKey.INSTANCE.equals(config.getKey(i))) return true;
        return false;
    }

    // Read only the interface's stocked Ember. Unmarked interfaces can still import into the grid.
    private double stored() {
        if (!marked()) return 0;
        return EmberAmounts.toNative(logic.getStorage().extract(
                EmberKey.INSTANCE, Long.MAX_VALUE, Actionable.SIMULATE, source));
    }

    private double room(MEStorage input) {
        return EmberAmounts.toNative(input.insert(
                EmberKey.INSTANCE, EmberAmounts.INTERFACE_CAPACITY, Actionable.SIMULATE, source));
    }

    @Override public double getEmber() { return online() ? stored() : 0; }

    @Override public double getEmberCapacity() {
        if (!online()) return 0;
        var input = logic.getInventory();
        return input == null ? 0 : room(input) + stored();
    }

    @Override public double addAmount(double amount, boolean doAdd) {
        long units = EmberAmounts.fromNative(amount);
        if (units <= 0 || !online()) return 0;
        var input = logic.getInventory();
        if (input == null) return 0;
        return EmberAmounts.toNative(input.insert(EmberKey.INSTANCE, units,
                doAdd ? Actionable.MODULATE : Actionable.SIMULATE, source));
    }

    @Override public double removeAmount(double amount, boolean doRemove) {
        long units = EmberAmounts.fromNative(amount);
        if (units <= 0 || !online() || !marked()) return 0;
        return EmberAmounts.toNative(logic.getStorage().extract(EmberKey.INSTANCE, units,
                doRemove ? Actionable.MODULATE : Actionable.SIMULATE, source));
    }

    @Override public void setEmber(double amount) {}
    @Override public void setEmberCapacity(double amount) {}
    @Override public void deserializeNBT(CompoundTag tag) {}
    @Override public void onContentsChanged() {}

    @Override public void writeToNBT(CompoundTag tag) {
        boolean active = online();
        var input = active ? logic.getInventory() : null;
        double amount = active ? stored() : 0;
        tag.putDouble(EMBER, amount);
        tag.putDouble(EMBER_CAPACITY, input == null ? 0 : amount + room(input));
    }
}
