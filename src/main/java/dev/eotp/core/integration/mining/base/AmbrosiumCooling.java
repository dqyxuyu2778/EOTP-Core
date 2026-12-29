package dev.eotp.core.integration.mining.base;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry.InteractionInformation;
import net.neoforged.neoforge.fluids.FluidType;

public final class AmbrosiumCooling {
    private static FluidType hotType;
    private static InteractionInformation cooling;

    public static void register() {
        var hot = BuiltInRegistries.FLUID.getOptional(ResourceLocation.fromNamespaceAndPath("kubejs", "blazing_ambrosium_fluid"));
        var holystone = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("aether", "holystone"));
        if (hot.isEmpty() || holystone.isEmpty()) return;
        hotType = hot.get().getFluidType();
        cooling = new InteractionInformation(NeoForgeMod.WATER_TYPE.value(), holystone.get().defaultBlockState());
        FluidInteractionRegistry.addInteraction(hotType, cooling);
    }

    // LiquidBlock handles sides and the block above. Lava handles the downward case at spread time.
    public static boolean coolBelow(Level level, BlockPos pos, BlockState target, FluidState incoming) {
        if (incoming.getFluidType() != hotType || !target.getFluidState().is(FluidTags.WATER)) return false;
        if (target.getBlock() instanceof LiquidBlock) {
            cooling.interaction().interact(level, pos, pos, incoming);
        } else {
            level.levelEvent(1501, pos, 0);
        }
        return true;
    }

    private AmbrosiumCooling() {}
}
