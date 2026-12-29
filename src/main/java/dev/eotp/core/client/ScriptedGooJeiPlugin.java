package dev.eotp.core.client;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.processing.scripted.*;
import com.direwolf20.justdirethings.client.jei.*;
import com.direwolf20.justdirethings.datagen.recipes.GooSpreadRecipeTag;
import mezz.jei.api.*;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.registration.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import java.util.*;
@JeiPlugin
public final class ScriptedGooJeiPlugin implements IModPlugin {
    private static RecipeType<GooSpreadRecipeTag> type(GooDefinition d) { return new RecipeType<>(d.jeiGroup(), GooSpreadRecipeTag.class); }
    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("scripted_goo_jei"); }
    @Override public void registerCategories(IRecipeCategoryRegistration r) {
        var groups = new HashSet<ResourceLocation>();
        for (var d : ProcessingRegistry.goos()) {
            if (groups.add(d.jeiGroup())) r.addRecipeCategories(new Category(d,r.getJeiHelpers().getGuiHelper()));
        }
    }
    @Override public void registerRecipes(IRecipeRegistration r) {
        var level = Minecraft.getInstance().level; if (level == null) return;
        Map<RecipeType<GooSpreadRecipeTag>, List<GooSpreadRecipeTag>> recipes = new LinkedHashMap<>();
        for (var d : ProcessingRegistry.goos()) {
            var group = recipes.computeIfAbsent(type(d), key -> new ArrayList<>());
            for (var holder : level.getRecipeManager().getAllRecipesFor(d.recipeType)) group.add(holder.value());
        }
        recipes.forEach(r::addRecipes);
        for (var d : ProcessingRegistry.clusters()) r.addRecipes(new RecipeType<>(OreToResourceCategory.UID,OreToResourceRecipe.class), List.of(new OreToResourceRecipe(d.block, d.resource.getDefaultInstance().copyWithCount(d.jeiCount))));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration r) { ProcessingRegistry.goos().forEach(d -> r.addRecipeCatalyst(d.item.getDefaultInstance(),type(d))); }
    public static final class Category extends GooSpreadRecipeTagCategory {
        private final GooDefinition definition;
        private final IDrawable icon;
        public Category(GooDefinition d, IGuiHelper helper) { super(helper); definition = d; icon = helper.createDrawableItemStack(d.item.getDefaultInstance()); }
        @Override public RecipeType<GooSpreadRecipeTag> getRecipeType() { return type(definition); }
        @Override public Component getTitle() { return Component.translatable(definition.titleKey()); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public void setRecipe(IRecipeLayoutBuilder builder, GooSpreadRecipeTag recipe, IFocusGroup focus) {
            builder.addSlot(RecipeIngredientRole.INPUT,9,12).addIngredients(recipe.getInput().toVanilla());
            builder.addSlot(RecipeIngredientRole.CATALYST,29,12).addItemStack(((ScriptedGooRecipe) recipe).definition.item.getDefaultInstance());
            builder.addSlot(RecipeIngredientRole.OUTPUT,88,12).addItemStack(recipe.getOutput().getBlock().asItem().getDefaultInstance());
        }
    }
}
