package dev.eotp.core.client;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.processing.scripted.*;
import java.util.ArrayList;
import com.chinaex123.create_more_catalysts.data.recipe.FanRecipe;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.compat.jei.DoubleItemIcon;
import com.simibubi.create.compat.jei.EmptyBackground;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.compat.jei.category.ProcessingViaFanCategory;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import mezz.jei.api.*;
import mezz.jei.api.registration.*;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import java.util.List;
@JeiPlugin
public final class ScriptedFanJeiPlugin implements IModPlugin {
    private final List<Category> categories = new ArrayList<>();
    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("scripted_fan_jei"); }
    private static ItemStack catalyst(FanDefinition d) { return BuiltInRegistries.BLOCK.get(d.displayBlock()).asItem().getDefaultInstance(); }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        categories.clear();
        for (var d : ProcessingRegistry.fans()) {
            var type = mezz.jei.api.recipe.RecipeType.<FanRecipe>createRecipeHolderType(d.id);
            var info = new CreateRecipeCategory.Info<FanRecipe>(type, Component.translatable(d.titleKey()), new EmptyBackground(178,72), new DoubleItemIcon(AllItems.PROPELLER::asStack, () -> catalyst(d)), () -> {
                var level = Minecraft.getInstance().level;
                return level == null ? List.of() : level.getRecipeManager().getAllRecipesFor(d.recipes.<SingleRecipeInput,FanRecipe>getType());
            }, List.of(AllBlocks.ENCASED_FAN::asStack, () -> catalyst(d)));
            var category = new Category(d, info); categories.add(category); registration.addRecipeCategories(category);
        }
    }
    @Override public void registerRecipes(IRecipeRegistration registration) { categories.forEach(c -> c.registerRecipes(registration)); }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) { categories.forEach(c -> c.registerCatalysts(registration)); }
    public static final class Category extends ProcessingViaFanCategory.MultiOutput<FanRecipe> {
        private final FanDefinition definition;
        public Category(FanDefinition d, CreateRecipeCategory.Info<FanRecipe> info) { super(info); definition = d; }
        @Override protected AllGuiTextures getBlockShadow() { return AllGuiTextures.JEI_LIGHT; }
        @Override protected void renderAttachedBlock(GuiGraphics graphics) {
            GuiGameElement.of(BuiltInRegistries.BLOCK.get(definition.displayBlock()).defaultBlockState()).scale(24).atLocal(0,0,2).lighting(AnimatedKinetics.DEFAULT_LIGHTING).render(graphics);
        }
    }
}
