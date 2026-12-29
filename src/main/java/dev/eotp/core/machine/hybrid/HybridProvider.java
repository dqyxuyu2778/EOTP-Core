package dev.eotp.core.machine.hybrid;

import appeng.api.networking.security.IActionSource;
import appeng.api.stacks.AEKey;
import appeng.api.storage.MEStorage;
import appeng.blockentity.grid.AENetworkedBlockEntity;
import com.leclowndu93150.thaumaturge.api.aspect.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.block.state.BlockState;
import thaumicenergistics_ce.integration.ae2.AEssentiaKey;
import static appeng.api.config.Actionable.*;

/** A read-through ME source. It has neither a local inventory nor energy conversion capabilities. */
public final class HybridProvider extends AENetworkedBlockEntity implements IAspectSource {
    private final IActionSource source = IActionSource.ofMachine(this);

    public HybridProvider(BlockPos pos, BlockState state) {
        super(HybridInfusion.PROVIDER_ENTITY.get(),pos,state);
        getMainNode().setIdlePowerUsage(5.0);
    }

    private MEStorage onlineStorage() {
        var node = getMainNode().getNode();
        if (node == null || !getMainNode().isActive()) return null;
        return node.getGrid().getStorageService().getInventory();
    }

    // The matrix can only request a typed, non-physical cost. It cannot specify arbitrary AE keys.
    long supply(HybridCost cost, long due) {
        if (cost.kind()==HybridCost.Kind.ASPECT || due<=0 || due>cost.units(cost.amount())) return 0;
        return debit(onlineStorage(),source,cost.key(),due);
    }

    /** If storage changes between simulate and execute, restore what we can. An extract-only
     * bus may refuse the return. Credit the actual debit so a retry never charges it again. */
    static long debit(MEStorage storage, IActionSource source, AEKey key, long amount) {
        if (storage==null || amount<=0 || !HybridCost.permitted(key)) return 0;
        if (storage.extract(key,amount,SIMULATE,source)<amount) return 0;
        long got = storage.extract(key,amount,MODULATE,source);
        if (got==amount || got==0) return got;
        return got-storage.insert(key,got,MODULATE,source);
    }

    @Override public AspectList getAspects() { return AspectList.EMPTY; }
    @Override public void setAspects(AspectList aspects) {}
    @Override public boolean accepts(Holder<IAspect> aspect) { return false; }
    @Override public int fill(Holder<IAspect> aspect,int amount) { return amount; }
    @Override public boolean isBlocked() { return false; }

    @Override
    public int amountOf(Holder<IAspect> aspect) {
        var storage = onlineStorage();
        if (storage == null || aspect == null) return 0;
        var key = AEssentiaKey.of(aspect);
        return key == null ? 0 : (int)Math.clamp(storage.extract(key,Long.MAX_VALUE,SIMULATE,source),0L,Integer.MAX_VALUE);
    }

    @Override
    public boolean drain(Holder<IAspect> aspect,int amount) {
        return drain(onlineStorage(),source,aspect,amount);
    }

    static boolean drain(MEStorage storage,IActionSource source,Holder<IAspect> aspect,int amount) {
        return amount>0 && aspect!=null && debit(storage,source,AEssentiaKey.of(aspect),amount)==amount;
    }
}
