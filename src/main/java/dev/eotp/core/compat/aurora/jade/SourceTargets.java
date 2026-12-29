package dev.eotp.core.compat.aurora.jade;

import com.google.common.base.Suppliers;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Client-side request filter. Never ask a client-only copy of a machine for inventory. */
@EventBusSubscriber(modid = "eotp_core", value = Dist.CLIENT)
public final class SourceTargets {
    private static Supplier<Set<Block>> registered;

    @SubscribeEvent
    public static void index(RegisterCapabilitiesEvent event) {
        if (!ModList.get().isLoaded("ars_nouveau") || !ModList.get().isLoaded("jade")) return;
        // Resolve on first tooltip, after even the last addon's registration has run.
        // Memoize only block identities, never handlers, levels, contents or coordinates.
        registered = discover(event, CapabilityRegistry.SOURCE_CAPABILITY);
    }

    static Supplier<Set<Block>> discover(RegisterCapabilitiesEvent event,
            net.neoforged.neoforge.capabilities.BlockCapability<?, ?> source) {
        return Suppliers.memoize(() -> {
            Set<Block> blocks = Collections.newSetFromMap(new IdentityHashMap<>());
            for (Block block : BuiltInRegistries.BLOCK)
                if (event.isBlockRegistered(source, block)) blocks.add(block);
            return blocks;
        });
    }

    static boolean matches(Block block, Object target) {
        return SourceProbe.exposesSource(target) || registered == null || registered.get().contains(block);
    }

    private SourceTargets() {}
}
