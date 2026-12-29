package dev.eotp.core.compat.artifice;

import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class TrinityEquip {
    private record Held(int slot, ItemStack stack) {}
    private static final WeakHashMap<ServerPlayer, Held> held = new WeakHashMap<>();
    private static final String KEY = "trinity_stone";

    static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer player)) return;
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(MagicBulletGun.TRINITY_REVOLVER.get())) {
            held.remove(player);
            return;
        }
        Held last = held.get(player);
        int slot = player.getInventory().selected;
        if (last != null && last.slot() == slot && last.stack() == stack) return;
        int stone = player.getRandom().nextInt(3);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putInt(KEY, stone));
        held.put(player, new Held(slot, stack));
    }

    public static int color(ItemStack stack) {
        return Math.clamp(stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY)
                .copyTag().getInt(KEY), 0, 2);
    }
}
