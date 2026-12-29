package dev.eotp.core.compat.artifice;

import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.GunItem;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

public final class GatlingCadence {
    private record Burst(ItemStack stack, long first, long due, double remainder) {}
    private static final WeakHashMap<LivingEntity, Burst> bursts = new WeakHashMap<>();

    // Carry fractional ticks between successful shots. Client prediction and server
    // authority use separate entity instances, including in integrated singleplayer.
    public static synchronized int afterShot(LivingEntity shooter, ShotProfile shot) {
        long now = shooter.level().getGameTime();
        Burst previous = bursts.get(shooter);
        boolean fresh = previous == null || previous.stack != shot.itemStack() || now > previous.due + 1;
        long first = fresh ? now : previous.first;
        double ramp = GunItem.isScoping(shooter) ? 1 : Math.clamp((now - first) / 12.0, 0, 1);
        double modifier = shot.value(ShotComponents.FIRE_DELAY) / (2 * Math.max(1e-6, shot.value(ShotComponents.FIRE_RATE)));
        double ticks = Math.max(1, 20 * modifier / (12 + 3.6 * ramp)) + (fresh ? 0 : previous.remainder);
        int delay = Math.max(1, (int)Math.round(ticks));
        bursts.put(shooter, new Burst(shot.itemStack(), first, now + delay, ticks - delay));
        return delay;
    }
    private GatlingCadence() {}
}
