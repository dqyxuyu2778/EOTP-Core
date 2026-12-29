package dev.eotp.core.machine.primitive;

import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;

@JeiPlugin
public final class PackerJei implements IModPlugin {
    public record Packing(ItemStack input, ItemStack output) {}
    public static final RecipeType<Packing> TYPE = RecipeType.create(EOTPCore.MOD_ID, "packing", Packing.class);
    private static IJeiRuntime runtime;

    public ResourceLocation getPluginUid() { return EOTPCore.id("holystone_packer_jei"); }
    public void registerCategories(IRecipeCategoryRegistration r) {
        r.addRecipeCategories(new Page(r.getJeiHelpers().getGuiHelper()));
    }
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        r.addRecipeCatalyst(HolystonePacker.ITEM.toStack(), TYPE);
    }
    public void onRuntimeAvailable(IJeiRuntime r) { runtime = r; }
    public void onRuntimeUnavailable() { runtime = null; }
    public static void show() {
        if (runtime != null) runtime.getRecipesGui().showTypes(List.of(TYPE));
    }

    public void registerRecipes(IRecipeRegistration r) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var seen = ItemStackLinkedSet.createTypeAndComponentsSet();
        var rows = new ArrayList<Packing>();
        for (var holder : PackerRecipes.candidates(level.getRecipeManager())) {
            var recipe = holder.value();
            var ingredients = recipe.getIngredients();
            // A homogeneous input must be accepted by every slot. Use the narrowest ingredient
            // to enumerate it, including exact-component examples exposed by NeoForge ingredients.
            var narrowest = ingredients.stream().min(Comparator.comparingInt(i -> i.getItems().length)).orElseThrow();
            for (var stack : narrowest.getItems()) {
                if (seen.contains(stack) || !ingredients.stream().allMatch(i -> i.test(stack))) continue;
                var result = PackerRecipes.assemble(recipe, PackerRecipes.grid(stack), level);
                if (!result.isEmpty()) {
                    seen.add(stack.copyWithCount(1));
                    rows.add(new Packing(stack.copyWithCount(9), result));
                }
            }
        }
        rows.sort(Comparator.comparing(row -> BuiltInRegistries.ITEM.getKey(row.input().getItem())));
        r.addRecipes(TYPE, rows);
    }

    private static final class Page implements IRecipeCategory<Packing> {
        private final IDrawable icon, panel;
        Page(IGuiHelper gui) {
            icon = gui.createDrawableItemStack(HolystonePacker.ITEM.toStack());
            panel = gui.drawableBuilder(EOTPCore.id("textures/gui/holystone_packer/recipe.png"), 0, 0, 166, 42)
                    .setTextureSize(166, 42).build();
        }
        public RecipeType<Packing> getRecipeType() { return TYPE; }
        public Component getTitle() { return HolystonePacker.ITEM.toStack().getHoverName(); }
        public IDrawable getIcon() { return icon; }
        public int getWidth() { return panel.getWidth(); }
        public int getHeight() { return panel.getHeight(); }
        public void setRecipe(IRecipeLayoutBuilder b, Packing row, IFocusGroup focus) {
            b.addSlot(RecipeIngredientRole.INPUT, 35, 13).addItemStack(row.input());
            b.addSlot(RecipeIngredientRole.OUTPUT, 115, 13).addItemStack(row.output());
        }
        public void draw(Packing row, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            panel.draw(g);
        }
    }
}
