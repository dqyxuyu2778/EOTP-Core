package dev.eotp.core.machine.primitive;

import dev.eotp.core.EOTPCore;
import mezz.jei.api.gui.ITickTimer;
import java.util.HashMap;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public final class ExtractorJei implements IModPlugin {
    private static final RecipeType<RecipeHolder<ExtractionRecipe>> TYPE =
            RecipeType.createRecipeHolderType(EOTPCore.id("primitive_extracting"));
    public ResourceLocation getPluginUid() { return EOTPCore.id("primitive_extractor_jei"); }
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new Page(registration.getJeiHelpers().getGuiHelper()));
    }
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(PrimitiveExtractor.ITEM.toStack(), TYPE);
    }
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level != null) registration.addRecipes(TYPE, level.getRecipeManager().getAllRecipesFor(ExtractionRecipe.TYPE.get()));
    }
    private static final class Page implements IRecipeCategory<RecipeHolder<ExtractionRecipe>> {
        private final IDrawable icon;
        private final IGuiHelper helper;
        private final HashMap<Integer, ITickTimer> timers = new HashMap<>();
        private final IDrawable frame;
        private static final ResourceLocation FILL = EOTPCore.id("textures/gui/extractor/progress.png");
        Page(IGuiHelper gui) {
            helper = gui;
            icon = gui.createDrawableItemStack(PrimitiveExtractor.ITEM.toStack());
            frame = gui.drawableBuilder(EOTPCore.id("textures/gui/extractor/recipe.png"), 0, 0, 166, 53)
                    .setTextureSize(166, 53).build();
        }
        public boolean needsRecipeBorder() { return false; }
        public RecipeType<RecipeHolder<ExtractionRecipe>> getRecipeType() { return TYPE; }
        public Component getTitle() { return PrimitiveExtractor.ITEM.toStack().getHoverName(); }
        public IDrawable getIcon() { return icon; }
        public int getWidth() { return 166; }
        public int getHeight() { return 53; }
        public void setRecipe(IRecipeLayoutBuilder layout, RecipeHolder<ExtractionRecipe> holder, IFocusGroup focuses) {
            var r = holder.value();
            var in = layout.addSlot(RecipeIngredientRole.INPUT, 19, 7);
            r.input().ifLeft(block -> in.addItemStack(new ItemStack(block))).ifRight(fluid ->
                in.addFluidStack(fluid, 1000).setFluidRenderer(1000, false, 16, 16));
            var out = layout.addSlot(RecipeIngredientRole.OUTPUT, 131, 7);
            r.output().ifLeft(out::addItemStack).ifRight(stack -> out.addFluidStack(stack.getFluid(),
                    stack.getAmount(), stack.getComponentsPatch()).setFluidRenderer(stack.getAmount(), false, 16, 16));
        }
        public void draw(RecipeHolder<ExtractionRecipe> holder, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            var r = holder.value();
            var font = Minecraft.getInstance().font;
            int ink = 0xff584737;
            frame.draw(g);
            int fill = timers.computeIfAbsent(r.duration(), t -> helper.createTickTimer(t, 48, false)).getValue();
            if (fill > 0) g.blit(FILL, 59, 11, 0, 0, fill, 8, 48, 8);
            Component seconds = ExtractorUI.tr("seconds", ExtractorUI.exactSeconds(r.duration()));
            g.drawString(font, seconds, 83 - font.width(seconds) / 2, 27, ink, false);
            r.output().ifRight(stack -> {
                String mb = stack.getAmount() + " mB";
                g.drawString(font, mb, 139 - font.width(mb) / 2, 27, 0xff31586b, false);
            });
            Component chance = ExtractorUI.risk(r.breakChance());
            Component cost = ExtractorUI.sourceRate(r.requiresSource());
            int width = font.width(chance) + font.width(cost) + 4;
            float scale = Math.min(1f, 145f / width);
            g.pose().pushPose();
            g.pose().translate(11, 39, 0);
            g.pose().scale(scale, scale, 1);
            g.drawString(font, chance, 0, 0, ink, false);
            g.drawString(font, cost, (int) (144 / scale) - font.width(cost), 0, r.requiresSource() ? 0xff804389 : ink, false);
            g.pose().popPose();
        }
    }
}
