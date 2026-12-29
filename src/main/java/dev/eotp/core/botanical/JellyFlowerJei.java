package dev.eotp.core.botanical;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.eotp.core.EOTPCore;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;
import velrondevs.botania.client.gui.HUDHandler;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.stream.Collectors;

@JeiPlugin
public final class JellyFlowerJei implements IModPlugin {
    private static final RecipeType<RecipeHolder<JellyRecipe>> TYPE =
            RecipeType.createRecipeHolderType(EOTPCore.id("jelly_flower"));

    // Retain the existing plugin id. Only the recipe category is new.
    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("jelly_flower_info"); }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        if (!ModList.get().isLoaded("botania")) return;
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new Page(gui), new AlfheimJei(gui, AlfheimJei.TYPE));
        for (var type : AlfheimJei.PAGES.values()) registration.addRecipeCategories(new AlfheimJei(gui, type));
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!ModList.get().isLoaded("botania")) return;
        registration.addRecipeCatalyst(BotanicalContent.ITEM.toStack(), TYPE);
        registration.addRecipeCatalyst(ManaDevices.JELLY_ITEM.toStack(), TYPE);
        registration.addRecipeCatalyst(ManaDevices.POOL.toStack(), velrondevs.botania.client.integration.jei.ManaPoolRecipeCategory.TYPE);
        var core = new ItemStack(velrondevs.botania.registry.BotaniaBlocks.alfPortal);
        registration.addRecipeCatalyst(core, AlfheimJei.TYPE);
        for (var type : AlfheimJei.PAGES.values()) registration.addRecipeCatalyst(core.copy(), type);
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        if (!ModList.get().isLoaded("botania")) return;
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        registration.addRecipes(TYPE, level.getRecipeManager().getAllRecipesFor(BotanicalContent.JELLY_TYPE.get()));
        level.getRecipeManager().getAllRecipesFor(BotanicalContent.ALFHEIM_TYPE.get()).stream()
                .collect(Collectors.groupingBy(AlfheimJei::category))
                .forEach(registration::addRecipes);
    }

    /** Same dimensions, slots, overlay and mana scale as Botania Revived's mana infusion page. */
    static final class Page implements IRecipeCategory<RecipeHolder<JellyRecipe>> {
        private static final int MANA_X = 20, MANA_Y = 50;
        private final ItemStack flower = BotanicalContent.ITEM.toStack();
        private final IDrawable icon;
        private final IDrawable overlay;
        // This worldless instance reads Orechid's live configuration and Garden of Glass override.
        private final JellyFlowerEntity costSource =
                new JellyFlowerEntity(BlockPos.ZERO, BotanicalContent.FLOWER.get().defaultBlockState());

        Page(IGuiHelper gui) {
            icon = gui.createDrawableItemStack(flower);
            overlay = gui.createDrawable(ResourceLocation.fromNamespaceAndPath("botania", "textures/gui/pure_daisy_overlay.png"),
                    0, 0, 64, 46);
        }

        @Override public RecipeType<RecipeHolder<JellyRecipe>> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return flower.getHoverName(); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 142; }
        @Override public int getHeight() { return 55; }
        @Override public ResourceLocation getRegistryName(RecipeHolder<JellyRecipe> holder) { return holder.id(); }

        @Override public void setRecipe(IRecipeLayoutBuilder layout, RecipeHolder<JellyRecipe> holder, IFocusGroup focuses) {
            var recipe = holder.value();
            layout.addSlot(RecipeIngredientRole.INPUT, 32, 12).addIngredients(recipe.input());
            layout.addSlot(RecipeIngredientRole.CATALYST, 62, 12).addItemStack(flower);
            layout.addSlot(RecipeIngredientRole.OUTPUT, 93, 12).addItemStack(recipe.getResultItem(RegistryAccess.EMPTY));
        }

        @Override public void draw(RecipeHolder<JellyRecipe> holder, IRecipeSlotsView slots, GuiGraphics g, double x, double y) {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            overlay.draw(g, 40, 0);
            HUDHandler.renderManaBar(g, MANA_X, MANA_Y, 0x0000ff, .75f, costSource.getCost(), 100_000);
            RenderSystem.disableBlend();
        }

        @Override public void getTooltip(ITooltipBuilder tooltip, RecipeHolder<JellyRecipe> holder, IRecipeSlotsView slots,
                                         double x, double y) {
            if (x >= MANA_X && x < MANA_X + 102 && y >= MANA_Y && y < MANA_Y + 5) {
                tooltip.add(Component.translatable("jei.eotp_core.jelly_cost",
                        NumberFormat.getIntegerInstance(Locale.ROOT).format(costSource.getCost())));
            }
        }
    }
}
