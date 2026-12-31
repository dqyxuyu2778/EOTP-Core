package dev.eotp.core.compat.lychee;

import dev.eotp.core.engraving.CircuitScene;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;
import snownee.lychee.client.gui.RenderElement;
import snownee.lychee.compat.recipeviewer.SlotType;
import snownee.lychee.compat.recipeviewer.category.RvCategory;
import snownee.lychee.compat.recipeviewer.category.RvCategoryLayoutBuilder;
import snownee.lychee.compat.recipeviewer.category.RvCategoryWidgetBuilder;
import snownee.lychee.compat.recipeviewer.jei.LycheeJEIPlugin;
import snownee.lychee.util.context.LycheeContext;
import snownee.lychee.util.predicates.BlockPredicateExtensions;
import snownee.lychee.util.recipe.BlockKeyableRecipe;
import snownee.lychee.util.recipe.ILycheeRecipe;

/** Block lookups belong to Lychee. Only the visual sequence lives inside a Ponder level. */
record ConversionCard(String kind, BlockKeyableRecipe recipe, BlockState target, BlockState replacement,
                      ItemStack result, ItemStack returned) {
    boolean explosion() { return kind.equals("gem") || kind.equals("annihilation"); }
    boolean multiple() { return kind.equals("immersed") && recipe.getIngredients().size() > 1; }
    int inputY() { return kind.equals("capture") ? 38 : multiple() ? 25 : 26; }

    void addSlots(IRecipeLayoutBuilder layout, RvCategoryLayoutBuilder<?> builder) {
        var slots = new ConversionSlots(layout, LycheeJEIPlugin.slot(SlotType.NORMAL));
        switch (kind) {
            case "annihilation" -> {
                slots.trigger(tnt("black_hole_tnt"), 10);
                slots.trigger(tnt("white_hole_tnt"), 29);
            }
            case "gem" -> slots.trigger(tnt("gem_tnt"), 20);
        }
        // The capture recipe uses a dummy mob_jar block predicate. Its one real jar is already in the input group.
        if (!kind.equals("capture")) {
            var helper = builder.helper();
            slots.target(target, multiple(), () -> BlockPredicateExtensions.getTooltips(target, recipe.blockPredicate(), helper));
        }
        slots.results(replacement, result, returned);
    }

    private static ItemStack tnt(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("eotp_core", id)).getDefaultInstance();
    }

    <R extends ILycheeRecipe<LycheeContext>> void addWidgets(RvCategoryWidgetBuilder<R> builder, RecipeHolder<R> holder) {
        if (RvCategory.needInfo(recipe)) builder.addElement(RvCategory.infoIcon(holder).at(158, 4));
        builder.addElement(new View(this).at(37, 2).withSize(96, 72));
    }

    @FunctionalInterface
    interface Motion {
        void draw(GuiGraphics g, PonderLevel level, float t);
    }

    private Motion animate() {
        var in = BuiltInRegistries.BLOCK.getKey(target.getBlock());
        return switch (kind) {
            case "circuit" -> new CircuitScene(in, result.copy())::draw;
            case "hammer", "aurora", "capture", "immersed" -> new WorkshopScene(this)::draw;
            default -> new ImpactScene(kind, in, BuiltInRegistries.BLOCK.getKey(replacement.getBlock()))::draw;
        };
    }

    /** The layout owns the virtual world. No global maps, client-world mutations or gameplay ticks. */
    private static final class View extends RenderElement {
        private final ConversionCard card;
        private net.minecraft.world.level.Level source;
        private PonderLevel level;
        private Motion motion;
        private long start;

        View(ConversionCard card) { this.card = card; }

        @Override public void render(GuiGraphics g) {
            var mc = Minecraft.getInstance();
            if (mc.level == null) return;
            if (mc.level != source) {
                source = mc.level;
                level = new PonderLevel(BlockPos.ZERO, mc.level);
                motion = card.animate();
                start = Util.getMillis();
            }
            float t = ((Util.getMillis() - start) % 5000L) / 50f;
            var pose = g.pose();
            g.flush();
            pose.pushPose();
            try {
                pose.translate(x(), y(), 0);
                Matrix4f m = pose.last().pose();
                int left = Math.round(m.m30()), top = Math.round(m.m31());
                g.enableScissor(left, top, left + Math.round(m.m00() * width()), top + Math.round(m.m11() * height()));
                try {
                    motion.draw(g, level, t);
                    g.flush();
                } finally {
                    g.disableScissor();
                }
            } finally {
                pose.popPose();
            }
        }
    }
}
