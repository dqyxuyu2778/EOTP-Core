package dev.eotp.core.integration.hymn;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.eotp.core.EOTPCore;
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
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public final class HymnVoidJei implements IModPlugin {
    private record Conversion(ResourceLocation id, List<ItemStack> inputs, ItemStack output) {}
    private static final RecipeType<Conversion> TYPE =
            RecipeType.create(EOTPCore.MOD_ID, "void_conversion", Conversion.class);

    public ResourceLocation getPluginUid() { return EOTPCore.id("hymn_void_jei"); }

    private static List<HymnVoidConversion.Recipe> available() {
        return HymnVoidConversion.RECIPES.stream().filter(HymnVoidConversion.Recipe::available).toList();
    }

    private static ItemStack stack(ResourceLocation id) {
        return BuiltInRegistries.ITEM.get(id).getDefaultInstance();
    }

    public void registerCategories(IRecipeCategoryRegistration registration) {
        var recipes = available();
        if (!recipes.isEmpty()) registration.addRecipeCategories(
                new Page(registration.getJeiHelpers().getGuiHelper(), recipes.getFirst().result()));
    }

    public void registerRecipes(IRecipeRegistration registration) {
        var recipes = available().stream().map(r -> new Conversion(r.id(),
                r.inputs().stream().map(HymnVoidJei::stack).toList(), stack(r.result()))).toList();
        if (!recipes.isEmpty()) registration.addRecipes(TYPE, recipes);
    }

    private static final class Page implements IRecipeCategory<Conversion> {
        private static final int LEFT = 16, TOP = 10, SLOT = 18, GAP = 6;
        private static final int ARROW_X = LEFT + 4 * SLOT + GAP, OUTPUT_X = ARROW_X + 22 + GAP;
        private static final ResourceLocation ARROW = ResourceLocation.fromNamespaceAndPath("jei", "recipe_arrow");
        private final IDrawable icon, frame;

        Page(IGuiHelper gui, ResourceLocation iconItem) {
            icon = gui.createDrawableItemStack(stack(iconItem));
            frame = gui.drawableBuilder(EOTPCore.id("textures/gui/hymn_void/slot.png"), 0, 0, SLOT, SLOT)
                    .setTextureSize(SLOT, SLOT).build();
        }

        public RecipeType<Conversion> getRecipeType() { return TYPE; }
        public Component getTitle() { return Component.translatable("jei.eotp_core.void_conversion"); }
        public IDrawable getIcon() { return icon; }
        public int getWidth() { return 156; }
        public int getHeight() { return 38; }

        public void setRecipe(IRecipeLayoutBuilder builder, Conversion recipe, IFocusGroup focus) {
            int startX = LEFT + (4 - recipe.inputs().size()) * SLOT / 2;
            IDrawable orbit = recipe.id().equals(HymnVoidConversion.APPLE.id()) ? AppleVoidOrbit.INSTANCE : Orbit.INSTANCE;
            for (int i = 0; i < recipe.inputs().size(); i++) {
                builder.addSlot(RecipeIngredientRole.INPUT, startX + SLOT * i + 1, TOP + 1)
                        .setBackground(frame, -1, -1).addItemStack(recipe.inputs().get(i));
            }
            builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X + 1, TOP + 1)
                    .setBackground(frame, -1, -1).setOverlay(orbit, -6, -6)
                    .addItemStack(recipe.output());
        }

        public void draw(Conversion recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mx, double my) {
            graphics.blitSprite(ARROW, ARROW_X, TOP + 1, 22, 16);
        }

        public ResourceLocation getRegistryName(Conversion recipe) { return recipe.id(); }
    }

    private enum Orbit implements IDrawable {
        INSTANCE;
        private static final ResourceLocation TEXTURE = EOTPCore.id("textures/gui/hymn_void/orbits.png");
        public int getWidth() { return 28; }
        public int getHeight() { return 28; }
        public void draw(GuiGraphics graphics, int x, int y) {
            int frame = (int) ((Util.getMillis() % 2400L) / 40L);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            graphics.blit(TEXTURE, x, y, 28, 28, (frame % 8) * 56f, (frame / 8) * 56f, 56, 56, 448, 448);
            RenderSystem.disableBlend();
        }
    }
}
