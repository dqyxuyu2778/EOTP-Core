package dev.eotp.core.machine.infuser;

import com.nred.nuclearcraft.block_entity.processor.UpgradableEnergyProcessorEntity;
import com.nred.nuclearcraft.config.NCConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** Use NuclearCraft's own processor curve and its live config. Keep NC class loading optional. */
final class InfuserUpgrades {
    static final String MOD = "nuclearcraftneohaul";
    static final ResourceLocation SPEED = ResourceLocation.fromNamespaceAndPath(MOD, "speed_upgrade");
    static final ResourceLocation ENERGY = ResourceLocation.fromNamespaceAndPath(MOD, "energy_upgrade");
    private InfuserUpgrades() {}

    static Item type(int index) { return BuiltInRegistries.ITEM.get(index == 0 ? SPEED : ENERGY); }
    static int index(ItemStack stack) {
        if (stack.isEmpty()) return -1;
        return stack.is(type(0)) ? 0 : stack.is(type(1)) ? 1 : -1;
    }
    static InfuserLogic.Rates rates(int speed, int energy) {
        if (speed <= 0 || !ModList.get().isLoaded(MOD)) return InfuserLogic.Rates.BASE;
        return NuclearCraft.processor(Math.min(speed, InfuserLogic.LIMIT), InfuserLogic.effectiveEnergy(speed, energy));
    }
    private static final class NuclearCraft {
        static InfuserLogic.Rates processor(int s, int e) {
            double speed = factor(s, NCConfig.speed_upgrade_multipliers_fp, NCConfig.speed_upgrade_power_laws_fp, 0);
            double draw = factor(s, NCConfig.speed_upgrade_multipliers_fp, NCConfig.speed_upgrade_power_laws_fp, 1);
            double save = factor(e, NCConfig.energy_upgrade_multipliers_fp, NCConfig.energy_upgrade_power_laws_fp, 0);
            return new InfuserLogic.Rates(speed, draw / save);
        }
        private static double factor(int installed, double[] multipliers, double[] exponents, int i) {
            if (installed == 0 || multipliers == null || exponents == null || multipliers.length <= i || exponents.length <= i)
                return 1;
            double n = 1 + multipliers[i] * UpgradableEnergyProcessorEntity.powerLawFactor(1+installed, exponents[i]);
            return Double.isFinite(n) && n > 0 ? n : 1;
        }
    }
}
