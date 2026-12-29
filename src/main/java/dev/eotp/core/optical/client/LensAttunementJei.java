package dev.eotp.core.optical.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.optical.LensStar;
import dev.eotp.core.optical.StellarLenses;
import hellfirepvp.astralsorcery.client.util.RenderConstellationUtil;
import hellfirepvp.astralsorcery.common.lib.BlocksAS;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import hellfirepvp.astralsorcery.common.util.data.ColorWrapper;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** One recipe per real attuned stack. The constellation is an environmental requirement. */
@JeiPlugin
public final class LensAttunementJei implements IModPlugin {
    private static final RecipeType<LensStar> TYPE = RecipeType.create("eotp_core","lens_attunement",LensStar.class);
    private static final ResourceLocation RAINBOW = ResourceLocation.parse("appliedas:iridescent_attunement_altar");
    private static boolean enabled() {
        var mods = ModList.get();
        return mods.isLoaded("create_optical") && mods.isLoaded("astralsorcery");
    }
    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("lens_attunement_jei"); }
    @Override public void registerItemSubtypes(ISubtypeRegistration registry) {
        if (!enabled()) return;
        registry.registerSubtypeInterpreter(StellarLenses.RESULT.get(), new ISubtypeInterpreter<ItemStack>() {
            @Override public Object getSubtypeData(ItemStack stack, UidContext context) {
                var star = StellarLenses.read(stack);
                return star == null ? null : star.key();
            }
            @SuppressWarnings("deprecation") // Required abstract method in the JEI 19 API.
            @Override public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                var id = getSubtypeData(stack, context);
                return id == null ? "" : id.toString();
            }
        });
    }
    @Override public void registerExtraIngredients(IExtraIngredientRegistration reg) {
        if (enabled()) reg.addExtraItemStacks(LensStar.ALL.stream().map(StellarLenses::stack).filter(s -> !s.isEmpty()).toList());
    }
    @Override public void registerCategories(IRecipeCategoryRegistration reg) {
        if (enabled()) reg.addRecipeCategories(new Category(reg.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration reg) {
        if (!enabled()) return;
        reg.addRecipeCatalyst(new ItemStack(BlocksAS.ATTUNEMENT_ALTAR.get()), TYPE);
        BuiltInRegistries.ITEM.getOptional(RAINBOW).ifPresent(item -> reg.addRecipeCatalyst(new ItemStack(item), TYPE));
    }
    @Override public void registerRecipes(IRecipeRegistration reg) {
        if (enabled()) reg.addRecipes(TYPE, LensStar.ALL.stream().filter(star -> !StellarLenses.stack(star).isEmpty()).toList());
    }
    static final class Category implements IRecipeCategory<LensStar> {
        private static final ResourceLocation PAGE = ResourceLocation.parse("astralsorcery:textures/screen/jei/lightwell.png");
        private final IDrawable left, right, shaft, point, altar;
        Category(IGuiHelper helper) {
            // Sample only uncontaminated parts of the original slot/arrow art.
            // Cropping the whole middle would leave cut-off lightwell stars in both margins.
            left = helper.drawableBuilder(PAGE,0,0,21,54).setTextureSize(116,54).build();
            right = helper.drawableBuilder(PAGE,89,0,27,54).setTextureSize(116,54).build();
            shaft = helper.drawableBuilder(PAGE,21,25,14,3).setTextureSize(116,54).build();
            point = helper.drawableBuilder(PAGE,81,19,8,15).setTextureSize(116,54).build();
            altar = helper.createDrawableItemStack(new ItemStack(BlocksAS.ATTUNEMENT_ALTAR.get()));
        }
        @Override public int getWidth() { return 132; }
        @Override public int getHeight() { return 54; }
        @Override public Component getTitle() { return Component.translatable("jei.eotp_core.lens_attunement"); }
        @Override public IDrawable getIcon() { return altar; }
        @Override public RecipeType<LensStar> getRecipeType() { return TYPE; }
        @Override public ResourceLocation getRegistryName(LensStar star) { return EOTPCore.id("lens_attunement/"+star.key().getPath()); }
        @Override public void setRecipe(IRecipeLayoutBuilder b, LensStar star, IFocusGroup focuses) {
            b.addSlot(RecipeIngredientRole.INPUT, 3, 19).addItemStack(new ItemStack(StellarLenses.BLANK.get()));
            b.addSlot(RecipeIngredientRole.OUTPUT, 111, 19).addItemStack(StellarLenses.stack(star));
        }
        @Override public void draw(LensStar star, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            var type = RegistriesAS.REGISTRY_CONSTELLATIONS.get(star.key());
            if (type == null) return;
            left.draw(g,0,0);
            right.draw(g,105,0);
            g.fill(21,0,105,54,0xFFC6C6C6);
            shaft.draw(g,21,25);
            point.draw(g,35,19);
            shaft.draw(g,83,25);
            point.draw(g,97,19);
            g.fill(43,2,82,41,0xFF444550);
            g.fill(44,3,82,41,0xFFF7F7FE);
            g.fill(44,3,81,40,0xFF10172C);
            var font = Minecraft.getInstance().font;
            var title = type.getName();
            float scale = Math.min(1F, (float)74 / Math.max(1,font.width(title)));
            g.pose().pushPose();
            g.pose().translate(62.5F,47F,0F);
            g.pose().scale(scale, scale, 1F);
            g.drawString(font,title,-font.width(title)/2,-4,0xFF363849,false);
            g.pose().popPose();
            // The original map renderer normally consults the sky. JEI must work in daylight too.
            g.flush();
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            try {
                RenderConstellationUtil.drawConstellationUI(ColorWrapper.opaque(star.lens().color()),type,
                        g.pose(),45.5F,4.5F,34,34,1.1F,()->1F,true,false);
            } finally {
                RenderSystem.defaultBlendFunc();
                RenderSystem.disableBlend();
            }
        }
        @Override public void getTooltip(ITooltipBuilder tip, LensStar star, IRecipeSlotsView slots, double mx, double my) {
            if (mx<43 || mx>=82 || my<2 || my>=53) return;
            var type = RegistriesAS.REGISTRY_CONSTELLATIONS.get(star.key());
            if (type == null) return;
            tip.add(type.getName().withColor(star.lens().color()));
            tip.add(Component.translatable("jei.eotp_core.lens_attunement.method"));
            tip.add(Component.translatable("jei.eotp_core.lens_attunement.duration"));
            if (BuiltInRegistries.ITEM.containsKey(RAINBOW)) tip.add(Component.translatable("jei.eotp_core.lens_attunement.relay"));
        }
    }
}
