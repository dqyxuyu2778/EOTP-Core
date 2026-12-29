package dev.eotp.core.p2p.mixin.dragon;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.eotp.core.p2p.DragonTunnel;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = com.iafenvoy.iceandfire.entity.util.dragon.IafDragonDestructionManager.class, remap = false)
abstract class DragonHitMixin {
    @ModifyExpressionValue(method = {"destroyAreaBreath", "lambda$destroyAreaBreath$0", "lambda$destroyAreaBreath$1"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"),
            require = 3)
    private static BlockEntity eotp$p2pReceiver(BlockEntity actual) {
        return DragonTunnel.view(actual);
    }
}
