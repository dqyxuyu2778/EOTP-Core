package dev.eotp.core.compat.lychee;

import dev.eotp.core.engraving.CircuitScene;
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
import snownee.lychee.client.gui.InteractiveRenderElement;
import snownee.lychee.client.gui.RenderElement;
import snownee.lychee.compat.recipeviewer.SlotType;
import snownee.lychee.compat.recipeviewer.category.RvCategory;
import snownee.lychee.compat.recipeviewer.category.RvCategoryWidgetBuilder;
import snownee.lychee.compat.recipeviewer.jei.LycheeJEIPlugin;
import snownee.lychee.util.context.LycheeContext;
import snownee.lychee.util.predicates.BlockPredicateExtensions;
import snownee.lychee.util.recipe.BlockKeyableRecipe;
import snownee.lychee.util.recipe.ILycheeRecipe;

import static net.minecraft.client.gui.screens.Screen.getTooltipFromItem;

/** Block lookups belong to Lychee. Only the visual sequence lives inside a Ponder level. */
record ConversionCard(String kind, BlockKeyableRecipe recipe, BlockState target, BlockState replacement,
                      ItemStack result) {
    boolean explosion() { return kind.equals("gem") || kind.equals("annihilation"); }
    boolean multiple() { return kind.equals("immersed") && recipe.getIngredients().size() > 1; }
    int inputY() { return kind.equals("capture") ? 38 : multiple() ? 25 : 26; }

    <R extends ILycheeRecipe<LycheeContext>> void addWidgets(RvCategoryWidgetBuilder<R> builder, RecipeHolder<R> holder) {
        switch (kind) {
            case "annihilation" -> {
                catalyst(builder, "black_hole_tnt", 10);
                catalyst(builder, "white_hole_tnt", 29);
            }
            case "gem" -> catalyst(builder, "gem_tnt", 20);
        }
        // The display recipe's mob_jar block predicate is a placeholder, not a second jar.
        if (!kind.equals("capture")) block(builder, target, 20, multiple() ? 58 : 50, false);
        if (RvCategory.needInfo(recipe)) builder.addElement(RvCategory.infoIcon(holder).at(158, 4));
        builder.addElement(new View(this).at(37, 2).withSize(96, 72));
    }

    private void catalyst(RvCategoryWidgetBuilder<?> builder, String id, int x) {
        var tnt = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("eotp_core", id));
        block(builder, tnt.defaultBlockState(), x, 26, true);
    }

    private void block(RvCategoryWidgetBuilder<?> b, BlockState state, int x, int y, boolean catalyst) {
        var fluid = state.getFluidState();
        var item = new ItemStack(fluid.isEmpty() ? state.getBlock().asItem() : fluid.getType().getBucket());
        var slot = LycheeJEIPlugin.slot(SlotType.NORMAL);
        var icon = InteractiveRenderElement.create(g -> {
            slot.draw(g, 0, 0);
            g.renderItem(item, 1, 1);
        });
        icon.onInput(b.helper().inputOnBlock(() -> state));
        icon.onTooltip(() -> catalyst || kind.equals("circuit")
                ? getTooltipFromItem(Minecraft.getInstance(), item)
                : BlockPredicateExtensions.getTooltips(state, recipe.blockPredicate(), b.helper()));
        b.addElement(icon.at(x - 9, y - 9).withSize(18));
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
