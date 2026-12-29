package dev.eotp.core.integration.crystals.mixin;

import dev.eotp.core.integration.crystals.CrystalTypes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Level.class)
abstract class LegacyMotherPlacementMixin {
    @ModifyVariable(method="setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",at=@At("HEAD"),argsOnly=true,ordinal=0)
    private BlockState eotp$replaceCrystalMother(BlockState state){return CrystalTypes.replacement(state);}
}
