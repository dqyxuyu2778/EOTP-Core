package dev.eotp.core.machine.infuser;

import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.ITickTimer;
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
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.fluids.FluidStack;

@JeiPlugin
public final class InfuserJei implements IModPlugin {
    private static final String ART = "textures/gui/metallurgic_infuser/";
    private static final RecipeType<RecipeHolder<InfusionRecipes.Infusing>> INFUSE =
            RecipeType.createRecipeHolderType(EOTPCore.id(InfusionRecipes.INFUSING));
    private static final RecipeType<RecipeHolder<InfusionRecipes.Conversion>> CONVERT =
            RecipeType.createRecipeHolderType(EOTPCore.id(InfusionRecipes.CONVERTING));
    private static IJeiRuntime runtime;

    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("metallurgic_infuser_jei"); }
    @Override public void onRuntimeAvailable(IJeiRuntime r) { runtime = r; }
    @Override public void onRuntimeUnavailable() { runtime = null; }

    static void show(boolean conversion) {
        var level = Minecraft.getInstance().level;
        if (runtime == null || level == null) return;
        var index = InfusionRecipes.of(level);
        if (conversion ? index.conversions().isEmpty() : index.infusions().isEmpty()) return;
        runtime.getRecipesGui().showTypes(List.of(conversion ? CONVERT : INFUSE));
    }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new InfusingPage(gui), new ConversionPage(gui));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(MetallurgicInfuser.ITEM.toStack(), INFUSE, CONVERT);
    }
    @Override public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var index = InfusionRecipes.of(level);
        registration.addRecipes(INFUSE, index.infusions());
        registration.addRecipes(CONVERT, index.conversions());
    }
    private static final class InfusingPage implements IRecipeCategory<RecipeHolder<InfusionRecipes.Infusing>> {
        private static final ResourceLocation ARROW = EOTPCore.id(ART + "arrow_32.png");
        private final IDrawable icon, frame;
        private final IGuiHelper gui;
        private final HashMap<Integer, ITickTimer> timers = new HashMap<>();
        InfusingPage(IGuiHelper gui) {
            this.gui = gui;
            icon = gui.createDrawableItemStack(MetallurgicInfuser.ITEM.toStack());
            frame = gui.drawableBuilder(EOTPCore.id(ART + "jei_infusing.png"), 0, 0, 166, 54)
                    .setTextureSize(166, 54).build();
        }
        @Override public RecipeType<RecipeHolder<InfusionRecipes.Infusing>> getRecipeType() { return INFUSE; }
        @Override public int getWidth() { return 166; }
        @Override public int getHeight() { return 54; }
        @Override public Component getTitle() { return InfuserUI.tr("infusing"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public void setRecipe(IRecipeLayoutBuilder layout, RecipeHolder<InfusionRecipes.Infusing> entry, IFocusGroup focuses) {
            var r = entry.value();
            layout.addSlot(RecipeIngredientRole.INPUT, 46, 28).addItemStacks(Arrays.asList(r.input().getItems()));
            var tank = layout.addSlot(RecipeIngredientRole.INPUT, 3, 1);
            for (FluidStack f : r.fluid().getFluids())
                tank.addFluidStack(f.getFluid(), r.fluid().amount(), f.getComponentsPatch());
            tank.setFluidRenderer(r.fluid().amount(), false, 4, 52);
            layout.addSlot(RecipeIngredientRole.OUTPUT, 104, 28).addItemStack(r.output());
            // A feed is an alternative route to the same fluid, never a second mandatory input.
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            List<ItemStack> feeds = new ArrayList<>();
            for (var c : InfusionRecipes.of(level).conversions()) {
                if (r.fluid().ingredient().test(c.value().output()))
                    feeds.addAll(Arrays.asList(c.value().input().getItems()));
            }
            if (!feeds.isEmpty()) layout.addSlot(RecipeIngredientRole.CATALYST, 12, 20).addItemStacks(feeds);
        }
        @Override public void draw(RecipeHolder<InfusionRecipes.Infusing> entry, IRecipeSlotsView view,
                                   GuiGraphics graphics, double mx, double my) {
            // Mekanism uses (-5,-16) for this category, including the bar edge at -1.
            frame.draw(graphics);
            int w = timers.computeIfAbsent(entry.value().duration(), t -> gui.createTickTimer(t, 32, false)).getValue();
            if (w > 0) graphics.blit(ARROW, 67, 32, 0, 0, w, 8, 32, 8);
        }
        @Override public void getTooltip(ITooltipBuilder tips, RecipeHolder<InfusionRecipes.Infusing> entry,
                                         IRecipeSlotsView view, double x, double y) {
            if (x >= 67 && x < 99 && y >= 32 && y < 40 || x >= 159 && x < 165) {
                tips.add(InfuserUI.tr("duration", entry.value().duration()));
                tips.add(InfuserUI.tr("draw", entry.value().power()));
            }
        }
    }
    /** Tick marks must be rendered over the fluid, not behind an opaque fluid sprite. */
    private enum GaugeMarks implements IDrawable {
        INSTANCE;
        @Override public int getWidth() { return 16; }
        @Override public int getHeight() { return 58; }
        @Override public void draw(GuiGraphics g, int x, int y) {
            for (int i = 0; i < 15; i++) {
                int line = y + 1 + i * 4;
                int length = (i % 5 == 0 ? 5 : 3);
                g.fill(x, line, x + length, line + 1, 0xb9b4bac4);
                g.fill(x + 16 - length, line, x + 16, line + 1, 0xb9b4bac4);
            }
        }
    }
    private static final class ConversionPage implements IRecipeCategory<RecipeHolder<InfusionRecipes.Conversion>> {
        private final IDrawable icon, input, arrow, gauge;
        ConversionPage(IGuiHelper gui) {
            icon = gui.drawableBuilder(EOTPCore.id(ART + "main.png"), 207, 39, 16, 16).setTextureSize(228, 166).build();
            var art = EOTPCore.id(ART + "jei_conversion.png");
            input = gui.drawableBuilder(art, 5, 23, 18, 18).setTextureSize(132, 62).build();
            arrow = gui.drawableBuilder(art, 44, 28, 48, 8).setTextureSize(132, 62).build();
            gauge = gui.drawableBuilder(art, 111, 1, 18, 60).setTextureSize(132, 62).build();
        }
        @Override public RecipeType<RecipeHolder<InfusionRecipes.Conversion>> getRecipeType() { return CONVERT; }
        @Override public int getWidth() { return 132; }
        @Override public int getHeight() { return 62; }
        @Override public Component getTitle() { return InfuserUI.tr("conversion"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public void setRecipe(IRecipeLayoutBuilder layout, RecipeHolder<InfusionRecipes.Conversion> entry, IFocusGroup focuses) {
            var r = entry.value();
            layout.addSlot(RecipeIngredientRole.INPUT, 5, 23).addItemStacks(Arrays.asList(r.input().getItems()));
            var f = r.output();
            layout.addSlot(RecipeIngredientRole.OUTPUT, 111, 2).addFluidStack(f.getFluid(), f.getAmount(), f.getComponentsPatch())
                    .setFluidRenderer(f.getAmount(), false, 16, 58).setOverlay(GaugeMarks.INSTANCE, 0, 0);
        }
        @Override public void draw(RecipeHolder<InfusionRecipes.Conversion> entry, IRecipeSlotsView view,
                                   GuiGraphics graphics, double mx, double my) {
            input.draw(graphics, 4, 22);
            arrow.draw(graphics, 42, 27);
            gauge.draw(graphics, 110, 1);
        }
    }
}
