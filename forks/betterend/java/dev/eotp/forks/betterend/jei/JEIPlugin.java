package dev.eotp.forks.betterend.jei;

import dev.eotp.core.dimension.machine.EndStoneSmelter;
import dev.eotp.core.dimension.machine.EndStoneSmelterBlockEntity;
import dev.eotp.core.dimension.machine.AlloyingRecipe;
import dev.eotp.core.dimension.machine.HammerRecipe;
import dev.eotp.core.dimension.machine.EndPedestals;
import dev.eotp.core.dimension.machine.EndAnvils;
import dev.eotp.core.dimension.machine.EndInfusionRecipe;
import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.recipe.RecipeType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

@JeiPlugin
public class JEIPlugin implements IModPlugin {
    public static final RecipeType<AlloyingDisplay> ALLOYING_RECIPE_TYPE =
            RecipeType.create("betterend", "alloying", AlloyingDisplay.class);
    public static final RecipeType<HammerRecipe> ANVIL_RECIPE_TYPE =
            RecipeType.create("betterend", "anvil", HammerRecipe.class);
    public static final RecipeType<InfusionDisplay> INFUSION_RECIPE_TYPE =
            RecipeType.create("betterend", "infusion", InfusionDisplay.class);

    public static List<ItemStack> ALLOYING_FUELS = List.of();

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath("betterend", "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new JEIAlloyingCategory(guiHelper));
        registration.addRecipeCategories(new JEIAnvilCategory(guiHelper));
        registration.addRecipeCategories(new JEIInfusionCategory(guiHelper));
    }

    @Override
    public void registerRecipes(@NotNull IRecipeRegistration registration) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        RecipeManager recipeManager = minecraft.level.getRecipeManager();

        if (ALLOYING_FUELS.isEmpty()) {
            ALLOYING_FUELS = EndStoneSmelterBlockEntity.availableFuels()
                                                       .keySet()
                                                       .stream()
                                                       .map(ItemStack::new)
                                                       .toList();
        }

        List<AlloyingDisplay> alloyingDisplays = collectRecipes(recipeManager, AlloyingRecipe.class)
                .stream()
                .map(AlloyingDisplay::fromAlloying)
                .toList();
        registration.addRecipes(ALLOYING_RECIPE_TYPE, alloyingDisplays);

        List<AlloyingDisplay> blastingDisplays = collectRecipes(recipeManager, BlastingRecipe.class)
                .stream()
                .map(AlloyingDisplay::fromBlasting)
                .toList();
        registration.addRecipes(ALLOYING_RECIPE_TYPE, blastingDisplays);

        List<InfusionDisplay> infusionDisplays = collectRecipes(recipeManager, EndInfusionRecipe.class)
                .stream()
                .map(InfusionDisplay::new)
                .toList();
        registration.addRecipes(INFUSION_RECIPE_TYPE, infusionDisplays);

        List<HammerRecipe> anvilRecipes = collectRecipes(recipeManager, HammerRecipe.class)
                .stream()
                .map(RecipeHolder::value)
                .toList();
        registration.addRecipes(ANVIL_RECIPE_TYPE, anvilRecipes);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        List<ItemStack> anvils = BuiltInRegistries.BLOCK.stream()
                .filter(EndAnvils.Anvil.class::isInstance)
                .map(Block::asItem)
                .map(ItemStack::new)
                .toList();

        registration.addRecipeCatalyst(new ItemStack(EndStoneSmelter.BLOCK.get()), ALLOYING_RECIPE_TYPE, mezz.jei.api.constants.RecipeTypes.BLASTING, mezz.jei.api.constants.RecipeTypes.SMELTING);
        registration.addRecipeCatalyst(new ItemStack(EndPedestals.CENTER.get()), INFUSION_RECIPE_TYPE);

        for (ItemStack stack : anvils) {
            registration.addRecipeCatalyst(stack, ANVIL_RECIPE_TYPE);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Recipe<?>> List<RecipeHolder<T>> collectRecipes(
            RecipeManager recipeManager,
            Class<T> recipeClass
    ) {
        return recipeManager.getRecipes()
                            .stream()
                            .filter(recipeHolder -> recipeClass.isInstance(recipeHolder.value()))
                            .map(recipeHolder -> (RecipeHolder<T>) recipeHolder)
                            .toList();
    }
}
