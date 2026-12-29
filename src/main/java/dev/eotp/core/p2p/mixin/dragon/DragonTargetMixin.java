package dev.eotp.core.p2p.mixin.dragon;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.eotp.core.p2p.DragonTunnel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = com.iafenvoy.iceandfire.entity.DragonBaseEntity.class, remap = false)
abstract class DragonTargetMixin {
    @ModifyExpressionValue(method = {"updateBurnTarget", "isFuelingForge", "aimedAtReceiver"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"),
            require = 3)
    private BlockEntity eotp$p2pReceiver(BlockEntity actual) {
        return DragonTunnel.view(actual);
    }
}
