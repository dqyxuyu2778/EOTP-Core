package dev.eotp.core.dimension.machine;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public final class FurnaceMenus {
    private static final DeferredRegister<MenuType<?>> TYPES = DeferredRegister.create(Registries.MENU, ForkContent.END);
    static final Supplier<MenuType<EndStoneSmelterMenu>> SMELTER = TYPES.register("end_stone_smelter",
            () -> new MenuType<>(EndStoneSmelterMenu::new, FeatureFlags.DEFAULT_FLAGS));
    static final Supplier<MenuType<Ordinary>> FURNACE = TYPES.register("stone_furnace",
            () -> new MenuType<>(Ordinary::new, FeatureFlags.DEFAULT_FLAGS));

    static void register(IEventBus bus) { TYPES.register(bus); }

    static final class Ordinary extends AbstractFurnaceMenu {
        Ordinary(int id, Inventory player) {
            super(FURNACE.get(), RecipeType.SMELTING, RecipeBookType.FURNACE, id, player);
        }
        Ordinary(int id, Inventory player, Container furnace, ContainerData data) {
            super(FURNACE.get(), RecipeType.SMELTING, RecipeBookType.FURNACE, id, player, furnace, data);
        }
    }
}
