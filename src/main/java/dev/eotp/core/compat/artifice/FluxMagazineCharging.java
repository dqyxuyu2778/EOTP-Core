package dev.eotp.core.compat.artifice;

import appeng.api.config.Actionable;
import appeng.api.networking.IGrid;
import appeng.blockentity.networking.WirelessAccessPointBlockEntity;
import appeng.core.definitions.AEItems;
import appeng.me.helpers.PlayerSource;
import com.glodblock.github.appflux.common.me.key.FluxKey;
import com.glodblock.github.appflux.common.me.key.type.EnergyType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Uses AE's native linked-position component, grid lookup, active access points and range. */
public final class FluxMagazineCharging {
    public static int charge(Player player, ItemStack accessory) {
        MagazineEnergyStorage battery = new MagazineEnergyStorage(accessory);
        int wanted = battery.receiveEnergy(EnergyMagazineItem.RELOAD_COST, true);
        if (wanted == 0) return 0;
        IGrid grid = AEItems.WIRELESS_TERMINAL.get().getLinkedGrid(accessory, player.level(), null);
        if (grid == null) return 0;
        boolean connected = false;
        for (WirelessAccessPointBlockEntity wap : grid.getMachines(WirelessAccessPointBlockEntity.class)) {
            var location = wap.getLocation();
            if (wap.isActive() && location.getLevel() == player.level()
                    && location.getPos().distToLowCornerSqr(player.getX(), player.getY(), player.getZ()) < wap.getRange() * wap.getRange()) {
                connected = true; break;
            }
        }
        if (!connected) return 0;
        long extracted = grid.getStorageService().getInventory().extract(FluxKey.of(EnergyType.FE), wanted, Actionable.MODULATE, new PlayerSource(player));
        return battery.receiveEnergy((int) extracted, false);
    }
}
