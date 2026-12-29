package dev.eotp.core.compat.dimensionrules;

import com.aetherteam.aether.AetherConfig;
import com.aetherteam.aether.world.placementmodifier.HolidayFilter;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Seasonally enabled trees can generate year round. Keep Aether's explicit off switch.
 * Rarity, substrate and biome checks are separate vanilla placement modifiers. */
@Mixin(value = HolidayFilter.class, remap = false)
abstract class AetherHolidayTreeMixin {
    @Inject(method = "shouldPlace(Lnet/minecraft/world/level/levelgen/placement/PlacementContext;Lnet/minecraft/util/RandomSource;Lnet/minecraft/core/BlockPos;)Z",
            at = @At("HEAD"), cancellable = true, require = 1)
    private void eotp$allowHolidayTreesYearRound(PlacementContext context, RandomSource random, BlockPos pos,
                                                CallbackInfoReturnable<Boolean> result) {
        var config = AetherConfig.SERVER;
        result.setReturnValue(config.generate_holiday_tree_always.get() || config.generate_holiday_tree_seasonally.get());
    }
}
