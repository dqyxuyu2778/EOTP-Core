package dev.eotp.core.compat.sourcerouter;

import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.compat.aurora.SpecialSourcePort;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import me.desht.modularrouters.core.ModItems;
import me.desht.modularrouters.logic.ModuleTarget;
import me.desht.modularrouters.logic.compiled.CompiledDistributorModule;
import me.desht.modularrouters.util.BeamData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

final class CompiledSourceModule extends CompiledDistributorModule {
    private static final int SOURCE_PER_OPERATION = 1_000;

    CompiledSourceModule(ModularRouterBlockEntity router, ItemStack stack) {
        super(router, stack);
    }

    @Override public void onCompiled(ModularRouterBlockEntity router) {
        super.onCompiled(router);
        router.invalidateCapabilities();
    }

    @Override public void cleanup(ModularRouterBlockEntity router) {
        super.cleanup(router);
        router.invalidateCapabilities();
    }

    @Override public boolean execute(ModularRouterBlockEntity router) {
        if (!(router.getLevel() instanceof ServerLevel level) || !JarBuffer.available(router)
                || !getFilter().test(router.getBufferItemStack())) return false;
        ModuleTarget target = getEffectiveTarget(router);
        return target != null && transfer(router, target, false) > 0;
    }

    @Override public ModuleTarget getEffectiveTarget(ModularRouterBlockEntity router) {
        var targets = getTargets();
        var strategy = getDistributionStrategy();
        if (targets.size() <= 1 || strategy == DistributionStrategy.RANDOM) {
            return super.getEffectiveTarget(router);
        }
        // The original distributor sorts by distance during compilation. Its inventory
        // acceptance checks must be replaced with simulated Ars source transfers.
        for (int i = 0; i < targets.size(); i++) {
            int index = switch (strategy) {
                case ROUND_ROBIN -> nextTarget = (nextTarget + 1) % targets.size();
                case FURTHEST_FIRST -> targets.size() - 1 - i;
                default -> i;
            };
            ModuleTarget target = targets.get(index);
            if (transfer(router, target, true) > 0) return target;
        }
        return null;
    }

    private int transfer(ModularRouterBlockEntity router, ModuleTarget target, boolean simulate) {
        if (!(router.getLevel() instanceof ServerLevel level) || !isTargetValid(router, target)) return 0;
        var destination = level.getServer().getLevel(target.gPos.dimension());
        if (destination == null || !destination.hasChunkAt(target.gPos.pos())
                || (destination == level && router.getBlockPos().equals(target.gPos.pos()))) return 0;
        var remote = target.getCapability(CapabilityRegistry.SOURCE_CAPABILITY).orElse(null);
        if (remote == null) return 0;
        int limit = (int) Math.min(JarBuffer.CAPACITY, (long) SOURCE_PER_OPERATION * getItemsPerTick(router));
        var jar = new JarBuffer(router);
        boolean pull = isPulling();
        var sender = pull ? remote : jar;
        // Capture the type before moving the last unit empties the sender.
        var kind = !simulate && sender instanceof SpecialSourcePort typed ? typed.kind() : null;
        int moved = SourceTransfer.move(jar, remote, pull, limit, getRegulationAmount(), simulate);
        if (!simulate && moved > 0 && destination == level && router.getBlockPos().closerThan(target.gPos.pos(), 64)
                && router.getUpgradeCount(ModItems.MUFFLER_UPGRADE.get()) < 2) {
            var here = router.getBlockPos();
            var there = target.gPos.pos();
            if (kind != null) {
                kind.showTransfer(level, pull ? there : here, pull ? here : there);
            } else {
                router.addItemBeam(new BeamData.Builder(router, there, 0xbf70ee).reversed(pull).build());
            }
        }
        return moved;
    }
}
