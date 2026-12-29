package dev.eotp.core.fusion;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIContainerScreen;
import java.text.NumberFormat;
import java.util.Collection;
import java.util.ArrayList;
import mezz.jei.api.gui.ingredient.IRecipeSlotDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;
import static dev.eotp.core.fusion.FusionLayout.*;
import static dev.eotp.core.fusion.FusionRecipe.id;

/** JEI 19. No back reference from common-side machine classes to JEI. */
@JeiPlugin
public final class FusionJei implements IModPlugin {
    private static final RecipeType<RecipeHolder<FusionRecipe>> PAGE =
        RecipeType.createRecipeHolderType(FusionRecipe.ID);
    private static final ResourceLocation CORE = id("fusion_core");
    private static final ResourceLocation SKIN = id("textures/gui/jei/fusion.png");
    private static final String PREVIEW = "eotp_fusion_recipe_preview";
    private static final String TEXT = "jei.eotp_core.fusion.";

    private static Optional<Item> core() { return BuiltInRegistries.ITEM.getOptional(CORE); }
    @Override public ResourceLocation getPluginUid() { return id("fusion_jei"); }
    @Override public void registerCategories(IRecipeCategoryRegistration registry) {
        core().ifPresent(item -> registry.addRecipeCategories(new Page(
                registry.getJeiHelpers().getGuiHelper().createDrawableItemLike(item))));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registry) {
        if (core().isEmpty()) return;
        registry.addRecipeCatalysts(PAGE, core().orElseThrow());
    }
    @Override public void registerRecipes(IRecipeRegistration registry) {
        var world = Minecraft.getInstance().level;
        if (world == null || core().isEmpty()) return;
        registry.addRecipes(PAGE, world.getRecipeManager().getAllRecipesFor(FusionRecipe.TYPE));
    }
    @Override public void registerGuiHandlers(IGuiHandlerRegistration registry) {
        if (core().isEmpty()) return;
        registry.addGuiContainerHandler(ModularUIContainerScreen.class, new Access());
    }
    static final class Access implements IGuiContainerHandler<ModularUIContainerScreen> {
        @Override public Collection<IGuiClickableArea> getGuiClickableAreas(
                ModularUIContainerScreen screen, double x, double y) {
            var ui = screen.getMenu().getModularUI();
            if (ui == null || ui.getElementCountById(PREVIEW) != 1) return List.of();
            var area = ui.getElementById(PREVIEW);
            if (area == null || !area.isVisible()) return List.of();
            int width = Math.round(area.getSizeWidth()), height = Math.round(area.getSizeHeight());
            if (width <= 0 || height <= 0) return List.of();
            return List.of(IGuiClickableArea.createBasic(
                Math.round(area.getPositionX()) - screen.getGuiLeft(),
                Math.round(area.getPositionY()) - screen.getGuiTop(), width, height, PAGE));
        }
    }
    private static String name(int index) { return "injector_" + index; }
    private static String cost(FusionRecipe r) {
        return NumberFormat.getIntegerInstance(Locale.US).format(r.energy()) + " FE";
    }
    private static Component type(ResourceLocation key) {
        return Component.translatable(key.toLanguageKey("fusion_type"));
    }
    private record Page(IDrawable icon) implements IRecipeCategory<RecipeHolder<FusionRecipe>> {
        @Override public RecipeType<RecipeHolder<FusionRecipe>> getRecipeType() { return PAGE; }
        @Override public Component getTitle() { return Component.translatable("gui.eotp_core.fusion.core"); }
        @Override public int getWidth() { return WIDTH; }
        @Override public int getHeight() { return HEIGHT; }
        @Override public IDrawable getIcon() { return icon; }
        @Override public ResourceLocation getRegistryName(RecipeHolder<FusionRecipe> row) { return row.id(); }
        @Override public void setRecipe(IRecipeLayoutBuilder b, RecipeHolder<FusionRecipe> holder, IFocusGroup focus) {
            var r = holder.value();
            b.addInputSlot(CORE_X, INPUT_Y).setSlotName("catalyst").addIngredients(r.catalyst());
            b.addOutputSlot(CORE_X, OUTPUT_Y).setSlotName("output").addItemStack(r.result().copy());
            int n = r.injectors().size();
            for (Entry p : jei(n)) {
                var ingredient = r.injectors().get(p.index());
                var slot = scroll(n) ? b.addInputSlot() : b.addInputSlot(p.x(), p.y());
                slot.setSlotName(name(p.index())).addIngredients(ingredient.item());
            }
        }
        @Override public void createRecipeExtras(IRecipeExtrasBuilder b, RecipeHolder<FusionRecipe> row, IFocusGroup f) {
            int n = row.value().injectors().size();
            if (!scroll(n)) return;
            var l = new ArrayList<IRecipeSlotDrawable>();
            var r = new ArrayList<IRecipeSlotDrawable>();
            for (Entry p : jei(n))
                b.getRecipeSlots().findSlotByName(name(p.index())).ifPresent((p.side() < 0 ? l : r)::add);
            b.addScrollGridWidget(l,2,5).setPosition(3,10);
            b.addScrollGridWidget(r,2,5).setPosition(114,10);
        }
        private static void sideRail(GuiGraphics g, Rail box) {
            int x = box.left(), y = box.top(), r = x + box.width(), b = y + box.height();
            g.fill(x, y, r, b, 0xffa197dc);
            g.fill(x+1, y+1, r-1, b-1, 0xff323347);
        }
        private static void centered(GuiGraphics g, Component text, int y, int color, int maxWidth) {
            var font = Minecraft.getInstance().font;
            int px = font.width(text);
            float scale = Math.min(1.0F, (float)maxWidth / Math.max(1, px));
            g.pose().pushPose();
            try {
                g.pose().translate(WIDTH/2F, y + (1-scale)*4.0F, 0);
                g.pose().scale(scale,scale,1F);
                g.drawString(font, text, -(px/2), 0, color, false);
            } finally { g.pose().popPose(); }
        }
        @Override public void draw(RecipeHolder<FusionRecipe> holder, IRecipeSlotsView slots, GuiGraphics g, double x, double y) {
            var r = holder.value();
            int n = r.injectors().size();
            g.blit(SKIN,0,0,0,0,WIDTH,HEIGHT,WIDTH,HEIGHT);
            if (!scroll(n)) for (var rail : rails(n)) sideRail(g,rail);
            var first = r.injectors().getFirst().injector();
            var label = r.injectors().stream().allMatch(p -> p.injector().equals(first))
                ? type(first) : Component.translatable(TEXT+"mixed");
            centered(g,Component.translatable(TEXT+"type",label),LABEL_Y,0xff9bdfff,80);
            centered(g,Component.translatable(TEXT+"energy"),ENERGY_Y,0xffb2b6cf,80);
            centered(g,Component.literal(cost(r)),COST_Y,0xff8bf1ca,80);
        }
        @Override public void getTooltip(ITooltipBuilder t, RecipeHolder<FusionRecipe> holder,
                IRecipeSlotsView view,double x,double y) {
            if (x>=42 && x<122 && y>=ENERGY_Y && y<HEIGHT)
                t.add(Component.literal(cost(holder.value())));
        }
    }
}
