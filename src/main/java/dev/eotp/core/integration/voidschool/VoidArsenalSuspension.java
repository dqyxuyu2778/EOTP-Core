package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.effect.AscensionEffect;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;

/** Native Iron fall-distance protection; an expiring native attribute modifier supplies suspension. */
public final class VoidArsenalSuspension extends AscensionEffect {
    public VoidArsenalSuspension(){
        super(MobEffectCategory.BENEFICIAL,0x56c9e8);
        addAttributeModifier(net.neoforged.neoforge.common.NeoForgeMod.CREATIVE_FLIGHT,EOTPCore.id("void_arsenal_flight"),1,AttributeModifier.Operation.ADD_VALUE);
        addAttributeModifier(Attributes.GRAVITY,EOTPCore.id("void_arsenal_suspension"),-1,AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
    @Override public void clientTick(LivingEntity entity, MobEffectInstance instance) {
        if (!(entity instanceof net.minecraft.world.entity.player.Player player) || !player.isLocalPlayer() || !entity.isAlive() || entity.isPassenger()) return;
        var data = entity.getPersistentData();
        if (!data.contains(VoidArsenalHover.HEIGHT)) return;
        double height = data.getDouble(VoidArsenalHover.HEIGHT);
        double dy = height - entity.getY();
        if (Math.abs(dy) < 2 && entity.level().noCollision(entity, entity.getBoundingBox().move(0, dy, 0))) {
            entity.setPos(entity.getX(), height, entity.getZ());
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(1, 0, 1));
            entity.resetFallDistance();
        }
    }
}
