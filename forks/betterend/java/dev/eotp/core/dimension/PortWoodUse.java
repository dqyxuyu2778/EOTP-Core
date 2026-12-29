package dev.eotp.core.dimension;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent.BlockToolModificationEvent;

final class PortWoodUse {
    static void strip(BlockToolModificationEvent event) {
        if (event.getItemAbility() != ItemAbilities.AXE_STRIP || event.getFinalState() != null) return;
        var state = event.getState();
        if (!state.hasProperty(RotatedPillarBlock.AXIS)) return;
        var id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (!ForkContent.owns(id)) return;
        String path = id.getPath();
        if (!path.startsWith("edenring/") && !path.startsWith("betterend/") && !path.startsWith("betternether/")) return;
        if (path.contains("_stripped_") || !(path.endsWith("_log") || path.endsWith("_bark"))) return;
        int suffix = path.lastIndexOf('_');
        var stripped = ForkContent.basic(path.replace("/basic/","/").substring(0, path.replace("/basic/","/").lastIndexOf('_')) + "_stripped" + path.substring(suffix));
        BuiltInRegistries.BLOCK.getOptional(stripped).ifPresent(block -> {
            var target = block.defaultBlockState();
            if (target.hasProperty(RotatedPillarBlock.AXIS))
                event.setFinalState(target.setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS)));
        });
    }
}
