package dev.eotp.core.integration.stardust;

import hellfirepvp.astralsorcery.common.integration.jei.ingredient.LumenIngredientRenderer;
import hellfirepvp.astralsorcery.common.integration.jei.ingredient.LumenIngredientType;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.lumen.LumenStack;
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
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/** Combines native Astral Sorcery ingredients with the generator and the four mature clusters. */
@JeiPlugin
public final class ResonanceJei implements IModPlugin {
    private static final ResourceLocation GENERATOR = id("crystal_resonance_generator");
    private static final RecipeType<Batch> TYPE = RecipeType.create("eotp_core", "crystal_resonance", Batch.class);
    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("eotp_core", path); }
    public record Batch(List<ItemStack> crystals, Fluid starlight, LumenStack output) {
        public Batch { crystals = List.copyOf(crystals); }
    }
    @Override public ResourceLocation getPluginUid() { return id("crystal_resonance_jei"); }
    private static ItemStack machine() { return BuiltInRegistries.ITEM.get(GENERATOR).getDefaultInstance(); }
    @Override public void registerCategories(IRecipeCategoryRegistration reg) {
        if (!machine().isEmpty()) reg.addRecipeCategories(new Page(reg.getJeiHelpers().getGuiHelper(), machine()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        if (!machine().isEmpty()) reg.addRecipeCatalyst(machine(), TYPE);
    }
    @Override public void registerRecipes(IRecipeRegistration reg) {
        if (machine().isEmpty()) return;
        var fluid = hellfirepvp.astralsorcery.common.lib.FluidsAS.LIQUID_STARLIGHT.getSource().get();
        var lumen = RegistriesAS.REGISTRY_LUMEN.getOptional(id("stardust_lumen"));
        var inputs = CrystalCycle.MATURE.stream().map(ResourceLocation::parse)
                .map(BuiltInRegistries.ITEM::get).map(item -> item.getDefaultInstance()).toList();
        if (lumen.isEmpty() || inputs.stream().anyMatch(ItemStack::isEmpty)) return;
        reg.addRecipes(TYPE, List.of(new Batch(inputs, fluid, LumenStack.of(lumen.get(), CrystalCycle.YIELD))));
    }
    public static final class Page implements IRecipeCategory<Batch> {
        private final IDrawable page;
        private final IDrawable machine;
        private final LumenIngredientRenderer output = new LumenIngredientRenderer(
                LumenIngredientRenderer.Display.ICON, LumenIngredientRenderer.TooltipMode.SHOW_AMOUNT, CrystalCycle.YIELD);
        Page(IGuiHelper gui, ItemStack stack) {
            page = gui.drawableBuilder(ResourceLocation.parse("astralsorcery:textures/screen/jei/lumen_generation.png"),
                    0, 0, 116, 54).setTextureSize(116, 54).build();
            machine = gui.createDrawableItemStack(stack);
        }
        @Override public int getWidth() { return 116; }
        @Override public int getHeight() { return 54; }
        @Override public Component getTitle() { return Component.translatable(GENERATOR.toLanguageKey("block")); }
        @Override public IDrawable getIcon() { return machine; }
        @Override public RecipeType<Batch> getRecipeType() { return TYPE; }
        @Override public ResourceLocation getRegistryName(Batch batch) { return id("crystal_resonance/stardust"); }
        @Override public void setRecipe(IRecipeLayoutBuilder b, Batch batch, IFocusGroup focuses) {
            for (int i=0;i<batch.crystals.size();i++) {
                var slot = b.addSlot(RecipeIngredientRole.INPUT,4+18*(i%2),9+18*(i/2));
                slot.addItemStack(batch.crystals.get(i));
                slot.addRichTooltipCallback((view,t) -> t.add(Component.translatable("jei.eotp_core.crystal_resonance.mature")));
            }
            var generator = b.addSlot(RecipeIngredientRole.CATALYST,50,9);
            generator.addItemStack(machine());
            generator.addRichTooltipCallback((view,t) -> t.add(Component.translatable("jei.eotp_core.crystal_resonance.cycle",
                    CrystalCycle.RANGE * 2 + 1, CrystalCycle.PERIOD)));
            var source = b.addSlot(RecipeIngredientRole.INPUT,50,29);
            source.setFluidRenderer(1000,false,16,16);
            source.addFluidStack(batch.starlight,1000);
            source.addRichTooltipCallback((view,t) -> t.add(Component.translatable(
                    "jei.eotp_core.crystal_resonance.source",CrystalCycle.SOURCE_PERCENT)));
            var result = b.addSlot(RecipeIngredientRole.OUTPUT,95,19);
            result.addIngredient(LumenIngredientType.INSTANCE,batch.output);
            result.setCustomRenderer(LumenIngredientType.INSTANCE,output);
        }
        @Override public void draw(Batch batch, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            page.draw(g,0,0);
            var font=Minecraft.getInstance().font;
            String chance=CrystalCycle.SOURCE_PERCENT+"%";
            g.drawString(font,chance,69,37,0xFF454853,false);
            String amount=Integer.toString(CrystalCycle.YIELD);
            g.drawString(font,amount,103-font.width(amount)/2,42,0xFF454853,false);
        }
    }
}
