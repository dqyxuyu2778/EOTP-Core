package dev.eotp.core.dimension.eden.mixin.common;

import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.eotp.core.dimension.eden.world.GravityController;

@Mixin(ItemEntity.class)
public class ItemEntityMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/item/ItemEntity;applyGravity()V"))
	private void eden_changeGravity(ItemEntity entity, Operation<Void> original) {
        if (!entity.level().dimension().equals(dev.eotp.core.dimension.eden.EdenDevices.LEVEL)) {
            original.call(entity);
            return;
        }
		double gravity = entity.getGravity();
		gravity *= GravityController.multiplier(entity);
		if (gravity != 0) {
			entity.setDeltaMovement(entity.getDeltaMovement().add(0, -gravity, 0));
		}
	}
}
