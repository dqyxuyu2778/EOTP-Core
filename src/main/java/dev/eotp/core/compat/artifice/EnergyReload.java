package dev.eotp.core.compat.artifice;

import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.menu.GunContainer;
import net.minecraft.world.item.ItemStack;

public final class EnergyReload {
    public static boolean installed(ItemStack gun) {
        if (!(gun.getItem() instanceof GunItem)) return false;
        GunContainer inventory = new GunContainer(gun);
        for (int i = 0; i < inventory.getContainerSize(); i++)
            if (inventory.getItem(i).getItem() instanceof EnergyMagazineItem) return true;
        return false;
    }
    public static boolean pay(ItemStack gun, boolean simulate) {
        GunContainer inventory = new GunContainer(gun);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.getItem() instanceof EnergyMagazineItem && new MagazineEnergyStorage(stack).payReload(simulate)) {
                if (!simulate) inventory.setChanged();
                return true;
            }
        }
        return false;
    }
}
