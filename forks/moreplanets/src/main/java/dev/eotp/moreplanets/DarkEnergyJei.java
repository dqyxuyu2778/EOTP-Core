package dev.eotp.moreplanets;

import dev.eotp.moreplanets.IndependentContent.Transform;
import mezz.jei.api.*;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.recipe.vanilla.IJeiAnvilRecipe;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.crafting.Ingredient;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Original 145 x 44 DarkEnergyTransformRecipeCategory and texture, More Planets (MIT). */
@JeiPlugin
public final class DarkEnergyJei implements IModPlugin {
    private static final RecipeType<Transform> TYPE = RecipeType.create(MorePlanets.MOD_ID,"dark_energy_transform_recipes",Transform.class);
    @Override public ResourceLocation getPluginUid() { return IndependentContent.id("dark_energy_jei"); }
    @Override public void registerCategories(IRecipeCategoryRegistration event) {
        event.addRecipeCategories(new Page(event.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration event) {
        event.addRecipeCatalysts(TYPE,IndependentContent.CORE.get());
        for (String table : List.of("cheese_spore_crafting_table","infected_crafting_table","alien_berry_crafting_table")) {
            event.addRecipeCatalysts(RecipeTypes.CRAFTING, MorePlanets.CONTENT.get(table).get());
        }
        for (String furnace : List.of("infected_furnace","terrastone_furnace")) {
            var block = MorePlanets.CONTENT.get(furnace).get();
            event.addRecipeCatalysts(RecipeTypes.SMELTING,block);
            event.addRecipeCatalysts(RecipeTypes.FUELING,block);
        }
    }
    @Override public void registerRecipes(IRecipeRegistration event) {
        event.addRecipes(TYPE,Transform.all());
        event.addIngredientInfo(MorePlanets.CONTENT.get("crashed_alien_probe").get(),
                Component.translatable("jei.moreplanets.probe_info"));
        addRepairExamples(event);
    }

    // Original six material families. Query the live tier/armor data instead of copying material names.
    private static void addRepairExamples(IRecipeRegistration event) {
        var recipes = new ArrayList<IJeiAnvilRecipe>();
        var factory = event.getVanillaRecipeFactory();
        for (var id : BuiltInRegistries.ITEM.keySet()) {
            if (!id.getNamespace().equals(MorePlanets.MOD_ID)) continue;
            String name = id.getPath();
            if (!name.matches("(?:breathable_)?(?:illenium|diremsium|cheese_spore_wood|multalic_crystal|infected_wood|nibiru_stone)_.+")) continue;
            var item = BuiltInRegistries.ITEM.get(id);
            Ingredient repair;
            if (item instanceof TieredItem tool) repair = tool.getTier().getRepairIngredient();
            else if (item instanceof ArmorItem armor) repair = armor.getMaterial().value().repairIngredient().get();
            else continue;
            var left = new ItemStack(item);
            int max = left.getMaxDamage();
            if (!left.isDamageableItem() || max < 4) continue;
            left.setDamageValue(max-1);
            for (var material : repair.getItems()) {
                if (material.isEmpty() || !item.isValidRepairItem(left, material)) continue;
                var right = left.copy();
                right.setDamageValue(left.getDamageValue()-max/4);
                recipes.add(factory.createAnvilRecipe(left,List.of(material.copy()),List.of(right),
                        IndependentContent.id("anvil/material/"+name)));
                // Match AnvilMenu's 12% bonus when combining two pieces of equipment.
                var combined = right.copy();
                combined.setDamageValue(Math.max(0, 2*right.getDamageValue()-max-max*12/100));
                recipes.add(factory.createAnvilRecipe(right,List.of(right.copy()),List.of(combined),
                        IndependentContent.id("anvil/combine/"+name)));
                break;
            }
        }
        if (!recipes.isEmpty()) event.addRecipes(RecipeTypes.ANVIL,recipes);
    }
    private static final class Page implements IRecipeCategory<Transform> {
        private final IDrawable image, icon;
        private Page(IGuiHelper gui) {
            icon=gui.createDrawableItemStack(new ItemStack(IndependentContent.CORE.get()));
            image=gui.createDrawable(IndependentContent.id("textures/gui/jei/dark_energy_transform.png"),0,0,89,44);
        }
        @Override public RecipeType<Transform> getRecipeType() { return TYPE; }
        @Override public ResourceLocation getRegistryName(Transform recipe) {
            return IndependentContent.id("dark_energy_transform/"+BuiltInRegistries.ITEM.getKey(recipe.result()).getPath());
        }
        @Override public Component getTitle() { return Component.translatable("gui.moreplanets.dark_energy_transform"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 145; }
        @Override public int getHeight() { return 44; }
        @Override public void setRecipe(IRecipeLayoutBuilder b,Transform r,IFocusGroup focus) {
            b.addSlot(RecipeIngredientRole.INPUT,27,3).addItemStack(new ItemStack(r.base()));
            b.addSlot(RecipeIngredientRole.INPUT,45,3).addItemStack(new ItemStack(r.additive(),r.parts()));
            b.addSlot(RecipeIngredientRole.OUTPUT,94,3).addItemStack(new ItemStack(r.result()));
        }
        @Override public void draw(Transform recipe,IRecipeSlotsView slots,GuiGraphics gui,double x,double y) {
            image.draw(gui,24,0);
            var font=Minecraft.getInstance().font;
            var text=Component.translatable("gui.moreplanets.transform_time",recipe.ticks()/20);
            gui.drawString(font,text,(getWidth()-font.width(text))/2,29,0xff404040,false);
        }
    }
}
