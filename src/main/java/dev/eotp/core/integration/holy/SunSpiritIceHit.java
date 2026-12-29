package dev.eotp.core.integration.holy;

import com.aetherteam.aether.entity.monster.dungeon.boss.SunSpirit;
import com.aetherteam.aether.entity.projectile.crystal.IceCrystal;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

final class SunSpiritIceHit {
    private SunSpiritIceHit() {}

    static boolean tryFreeze(ServerLevel level, LivingEntity caster, LivingEntity victim, Vec3 contact) {
        if (!(victim instanceof SunSpirit spirit) || spirit.isFrozen()) return false;
        // A reflected crystal credits its current owner. Let Aether validate the hit and run the boss reaction.
        IceCrystal crystal = new IceCrystal(level, caster);
        crystal.setPos(contact);
        crystal.doDamage(spirit);
        return true;
    }
}
