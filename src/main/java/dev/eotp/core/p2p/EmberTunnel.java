package dev.eotp.core.p2p;

import appeng.api.parts.*;
import appeng.items.parts.PartModels;
import appeng.parts.p2p.CapabilityP2PTunnelPart;
import appeng.parts.p2p.P2PModels;
import com.rekindled.embers.api.capabilities.EmbersCapabilities;
import com.rekindled.embers.api.power.IEmberCapability;
import com.rekindled.embers.power.DefaultEmberCapability;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.emberae.EmberAmounts;
import dev.eotp.core.compat.emberae.EmberKeyType;
import java.util.*;
import java.util.function.ToDoubleFunction;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.bus.api.IEventBus;

/** Adjacent sided Ember capabilities only. No FE conversion, virtual tank, or background drain. */
public final class EmberTunnel extends CapabilityP2PTunnelPart<EmberTunnel, IEmberCapability> {
    public static final String ID = "ember_p2p_tunnel";
    private static final P2PModels MODELS = new P2PModels(EOTPCore.id("part/p2p/" + ID));
    private static final IEmberCapability EMPTY = new DefaultEmberCapability();
    private boolean routing;

    public static void register(IEventBus bus) {
        TunnelParts.add(ID, EmberTunnel.class, EmberTunnel::new);
        bus.addListener((RegisterPartCapabilitiesEvent event) -> event.register(
                EmbersCapabilities.EMBER_BLOCK_CAPABILITY, (part, side) -> part.getExposedApi(), EmberTunnel.class));
    }

    public EmberTunnel(IPartItem<?> item) {
        super(item, EmbersCapabilities.EMBER_BLOCK_CAPABILITY);
        inputHandler = new Port(false);
        outputHandler = new Port(true);
        emptyHandler = EMPTY;
    }
    @PartModels public static List<IPartModel> getModels() { return MODELS.getModels(); }
    @Override public IPartModel getStaticModels() { return MODELS.getModel(isPowered(), isActive()); }

    private boolean activePair(EmberTunnel input) {
        return input != null && !input.isOutput() && isOutput() && getFrequency() != 0
                && input.getFrequency() == getFrequency() && getInput() == input && DirectTunnel.live(input)
                && DirectTunnel.live(this) && getBlockEntity() != input.getBlockEntity();
    }

    private double pull(ToDoubleFunction<IEmberCapability> action) {
        var source = getInput();
        if (routing || !activePair(source) || source.routing) return 0;
        routing = source.routing = true;
        try (var guard = getInputCapability()) {
            IEmberCapability cap = guard.get();
            return cap == EMPTY || cap instanceof Port ? 0 : action.applyAsDouble(cap);
        } finally { routing = source.routing = false; }
    }

    private double push(ToDoubleFunction<List<IEmberCapability>> action) {
        if (routing || isOutput() || getFrequency() == 0 || !DirectTunnel.live(this) || getInput() != this) return 0;
        routing = true;
        try {
            var caps = new ArrayList<IEmberCapability>();
            var seen = new IdentityHashMap<IEmberCapability, Boolean>();
            for (var target : getOutputs()) {
                if (!target.activePair(this) || target.routing) continue;
                try (var guard = target.getAdjacentCapability()) {
                    var cap = guard.get();
                    if (cap != EMPTY && !(cap instanceof Port) && seen.put(cap, Boolean.TRUE) == null) caps.add(cap);
                }
            }
            return action.applyAsDouble(caps);
        } finally { routing = false; }
    }

    private double account(double moved, boolean execute) {
        if (execute && moved > 0) deductTransportCost(EmberAmounts.fromNative(moved), EmberKeyType.INSTANCE);
        return moved;
    }

    private final class Port extends DefaultEmberCapability {
        private final boolean output;
        Port(boolean output) { this.output = output; }
        @Override public double addAmount(double amount, boolean execute) {
            if (output || isOutput() || EmberFlow.positive(amount) == 0) return 0;
            return account(push(caps -> EmberFlow.insert(caps, amount, execute)), execute);
        }
        @Override public double removeAmount(double amount, boolean execute) {
            if (!output || !isOutput() || EmberFlow.positive(amount) == 0) return 0;
            return account(pull(cap -> EmberFlow.extract(cap, amount, execute)), execute);
        }
        @Override public double getEmber() {
            if (output != isOutput()) return 0;
            return output ? pull(c -> EmberFlow.positive(c.getEmber()))
                    : push(caps -> caps.stream().mapToDouble(c -> EmberFlow.positive(c.getEmber())).sum());
        }
        @Override public double getEmberCapacity() {
            if (output != isOutput()) return 0;
            return output ? pull(c -> EmberFlow.positive(c.getEmberCapacity()))
                    : push(caps -> caps.stream().mapToDouble(c -> EmberFlow.positive(c.getEmberCapacity())).sum());
        }
        @Override public void setEmber(double value) {}
        @Override public void setEmberCapacity(double value) {}
        @Override public void deserializeNBT(CompoundTag tag) {}
        @Override public void writeToNBT(CompoundTag tag) {}
        @Override public boolean acceptsVolatile() { return false; }
    }
}
