package dev.eotp.core.machine.primitive;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PackerRecipesTest {
    @org.junit.jupiter.api.BeforeAll
    @SuppressWarnings("deprecation")
    static void boot() {
        net.minecraft.SharedConstants.tryDetectVersion();
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(),
                    java.util.List.of(), java.util.List.of(), java.util.Map.of());
        if (net.neoforged.fml.ModList.get() == null)
            net.neoforged.fml.ModList.of(java.util.List.of(), java.util.List.of());
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static RecipeHolder<CraftingRecipe> craft(String id, int slots) {
        var ingredients = NonNullList.withSize(slots, Ingredient.of(Items.IRON_INGOT));
        return new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath("packer_qa", id),
                new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(Items.IRON_BLOCK), ingredients));
    }

    @Test void sharedFilterPreservesOrderAndRespondsToSameIdReload() {
        var manager = new RecipeManager(null);
        var second = new RecipeManager(null);
        var lateId = craft("z", 9);
        var earlyId = craft("a", 9);
        manager.replaceRecipes(List.of(craft("not_full", 3), lateId, earlyId));
        assertEquals(List.of(lateId, earlyId), PackerRecipes.candidates(manager));
        assertSame(PackerRecipes.candidates(manager), PackerRecipes.candidates(manager));
        assertTrue(PackerRecipes.candidates(second).isEmpty());

        var snapshot = manager.getRecipes();
        var changed = craft("z", 9);
        manager.replaceRecipes(List.of(craft("a", 4), changed));
        assertNotSame(snapshot, manager.getRecipes());
        assertEquals(1, PackerRecipes.candidates(manager).size());
        assertSame(changed, PackerRecipes.candidates(manager).getFirst());
        manager.replaceRecipes(List.of());
        assertTrue(PackerRecipes.candidates(manager).isEmpty());
    }

    @Test void vanillaGridUsesFreshSingleCopiesAndKeepsComponents() {
        var item = new ItemStack(Items.IRON_INGOT, 42);
        item.set(DataComponents.CUSTOM_NAME, Component.literal("tagged"));
        var grid = PackerRecipes.grid(item);
        assertEquals(9, grid.ingredientCount());
        assertEquals(42, item.getCount());
        for (int i = 0; i < 9; i++) {
            assertEquals(1, grid.getItem(i).getCount());
            assertTrue(ItemStack.isSameItemSameComponents(item, grid.getItem(i)));
        }
        assertTrue(craft("match", 9).value().matches(grid, null));
        assertFalse(craft("match", 9).value().matches(PackerRecipes.grid(new ItemStack(Items.GOLD_INGOT)), null));
    }
}
