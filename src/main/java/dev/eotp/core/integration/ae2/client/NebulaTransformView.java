package dev.eotp.core.integration.ae2.client;

import appeng.recipes.transform.TransformRecipe;
import dev.eotp.core.integration.ae2.NebulaBlast;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.placement.HorizontalAlignment;
import mezz.jei.api.gui.placement.VerticalAlignment;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;

/** Special-case one AE2 world-interaction entry inside its original 130 x 62 category. */
public final class NebulaTransformView {
    private static final ResourceLocation TINY_TNT = ResourceLocation.fromNamespaceAndPath("ae2", "tiny_tnt");
    private static final int TEXT_COLOR = 0x4c4c4c;

    private NebulaTransformView() {}

    public static boolean slots(IRecipeLayoutBuilder builder, RecipeHolder<TransformRecipe> holder) {
        if (!NebulaBlast.matches(holder)) return false;
        List<ItemStack> results = NebulaBlast.outputs();
        if (results.size() != 4) return false;
        builder.addInputSlot(4, 23).setStandardSlotBackground()
                .addIngredients(holder.value().getIngredients().getFirst());
        // These are alternative explosion icons in the original category, not consumed ingredients.
        var catalyst = builder.addSlot(RecipeIngredientRole.CATALYST, 49, 23);
        catalyst.addItemLike(Items.TNT);
        BuiltInRegistries.ITEM.getOptional(TINY_TNT).ifPresent(catalyst::addItemLike);
        for (int i = 0; i < results.size(); i++) {
            // Four independent OUTPUT slots are required for lookup by any of the four items.
            builder.addOutputSlot(93 + (i & 1) * 18, 14 + (i >> 1) * 18)
                    .setStandardSlotBackground().addItemStack(results.get(i));
        }
        return true;
    }

    public static boolean extras(IRecipeExtrasBuilder builder, RecipeHolder<TransformRecipe> holder) {
        if (!NebulaBlast.matches(holder) || NebulaBlast.outputs().size() != 4) return false;
        builder.addRecipeArrowWidget().setPosition(24, 23);
        builder.addRecipeArrowWidget().setPosition(68, 23);
        label(builder, Component.translatable("ae2.rei_jei_integration.explosion"), 0);
        label(builder, Component.translatable("jei.eotp_core.nebula_blast.each"), 50);
        return true;
    }

    private static void label(IRecipeExtrasBuilder builder, Component text, int y) {
        builder.addText(text, 130, 12).setPosition(0, y)
                .setTextAlignment(HorizontalAlignment.CENTER).setTextAlignment(VerticalAlignment.CENTER)
                .setColor(TEXT_COLOR);
    }
}
