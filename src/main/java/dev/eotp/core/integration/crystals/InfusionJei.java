package dev.eotp.core.integration.crystals;

import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import dev.eotp.core.EOTPCore;
import java.math.BigDecimal;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.ITickTimer;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.gui.widgets.ScrollbarVisibility;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

@JeiPlugin
public final class InfusionJei implements IModPlugin {
    private static final RecipeType<RecipeHolder<InfusionRecipe>> TYPE =
            RecipeType.createRecipeHolderType(EOTPCore.id("crystal_infusion"));

    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("crystal_infusion_jei"); }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        var gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new Page(gui), new DepthPage(gui));
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        var manager = level.getRecipeManager();
        registration.addRecipes(TYPE, manager.getAllRecipesFor(InfusionRecipe.TYPE.get()));
        registration.addRecipes(DepthPage.TYPE, growthEntries(manager));
    }

    static java.util.List<RecipeHolder<Recipe<?>>> growthEntries(RecipeManager manager) {
        var rows = new java.util.ArrayList<RecipeHolder<Recipe<?>>>();
        manager.getAllRecipesFor(DepthGrowthRecipe.TYPE.get()).stream()
                .sorted(java.util.Comparator.comparingInt(holder -> holder.value().enchanting()
                        .map(req -> 1 + req.stat().ordinal()).orElse(0)))
                .forEach(h -> rows.add(new RecipeHolder<>(h.id(), h.value())));
        for (var h : manager.getAllRecipesFor(RadiationRecipe.TYPE.get()))
            rows.add(new RecipeHolder<>(h.id(), h.value()));
        return rows;
    }

    private static final class Page implements IRecipeCategory<RecipeHolder<InfusionRecipe>> {
        private static final int WIDTH = 177;
        private static final int SLOT_Y = 58;
        private static final int INPUT_X = 6;
        private static final int OUTPUT_X = 154;
        private final boolean createLoaded = ModList.get().isLoaded("create");
        private final IDrawable icon;
        private final ITickTimer timer;

        Page(IGuiHelper gui) {
            timer = gui.createTickTimer(138, 137, false);
            icon = gui.createDrawableItemStack(new ItemStack(BuiltInRegistries.BLOCK.getOptional(EOTPCore.id("crystal_cluster/certus_quartz")).orElse(Blocks.AMETHYST_CLUSTER)));
        }

        @Override public RecipeType<RecipeHolder<InfusionRecipe>> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("jei.eotp_core.crystal_infusion"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return WIDTH; }
        @Override public int getHeight() { return 80; }

        @Override public void setRecipe(IRecipeLayoutBuilder layout, RecipeHolder<InfusionRecipe> holder, IFocusGroup focuses) {
            var recipe = holder.value();
            var first = layout.addSlot(RecipeIngredientRole.INPUT, INPUT_X, 8);
            var second = layout.addSlot(RecipeIngredientRole.INPUT, INPUT_X, 56);
            var result = layout.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, 32);
            if (createLoaded) {
                CreateStyle.slots(first, second, result, recipe.chance());
            } else {
                first.setStandardSlotBackground();
                second.setStandardSlotBackground();
                result.setOutputSlotBackground();
            }
            first.addItemStack(new ItemStack(recipe.first()));
            second.addItemStack(new ItemStack(recipe.second()));
            String chance = BigDecimal.valueOf(recipe.chance()).movePointRight(2).stripTrailingZeros().toPlainString() + "%";
            result.addItemStack(new ItemStack(recipe.cluster()))
                    .addRichTooltipCallback((s, tip) -> tip.add(Component.translatable("jei.eotp_core.infusion_chance", chance)));
        }

        @Override public void createRecipeExtras(IRecipeExtrasBuilder extras, RecipeHolder<InfusionRecipe> holder, IFocusGroup focuses) {
            if (!createLoaded) {
                extras.addRecipeArrowWidget().setPosition(119, 33);
            }
        }

        @Override public void draw(RecipeHolder<InfusionRecipe> recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            int tick = timer.getValue();
            var r = recipe.value();
            drawFeeds(graphics, tick);
            if (createLoaded) {
                Scene.draw(graphics, r, tick);
                CreateStyle.arrow(graphics);
            } else {
                graphics.renderItem(new ItemStack(r.first()), 59, 22);
                graphics.renderItem(new ItemStack(r.second()), 78, 41);
                graphics.renderItem(new ItemStack(r.cluster()), 78, 25);
            }
            String chance = BigDecimal.valueOf(r.chance()).movePointRight(2).stripTrailingZeros().toPlainString() + "%";
            var font = Minecraft.getInstance().font;
            graphics.drawString(font, chance, 132 - font.width(chance) / 2, 24, 0xff7439a1, false);
        }

        private static void drawFeeds(GuiGraphics g, int tick) {
            for (int y = 15; y <= 63; y += 48) {
                g.fill(24, y, 38, y + 2, 0xff9d9d9d);
                g.fill(24, y, 38, y + 1, 0xffeeeeee);
            }
            g.fill(37, 16, 38, 65, 0xffe8e8e8);
            g.fill(38, 16, 39, 65, 0xff999999);
            g.fill(38, 39, 50, 41, 0xff9d9d9d);
            g.fill(38, 39, 50, 40, 0xffeeeeee);
            for (int j = 0; j < 3; j++) g.fill(48+j, 37+j, 49+j, 43-j, 0xfffafafa);
            // Two signals meet at the same bud. Three full passes per growth cycle.
            int step = tick % 46 * 49 / 46;
            int x = 24 + Math.min(step, 13) + Math.max(0, step - 37);
            int d = Math.clamp(step - 13, 0, 24);
            g.fill(x, 15+d, x+2, 17+d, 0xffb0fff7);
            g.fill(x, 63-d, x+2, 65-d, 0xffebe1ff);
        }
    }

    /** Both altitude rules and bookshelf rules are indexed by the mature cluster and the configured drop. */
    private static final class DepthPage implements IRecipeCategory<RecipeHolder<Recipe<?>>> {
        private static final RecipeType<RecipeHolder<Recipe<?>>> TYPE =
                RecipeType.createRecipeHolderType(EOTPCore.id("crystal_depth_growth"));
        private static final int INPUT = 27, OUTPUT = 132;
        private final boolean createLoaded = ModList.get().isLoaded("create");
        private final IDrawable icon;
        private final ITickTimer timer;

        private final ITickTimer irradiation;

        DepthPage(IGuiHelper gui) {
            irradiation = gui.createTickTimer(180, 179, false);
            timer = gui.createTickTimer(138, 137, false);
            icon = gui.createDrawableItemStack(new ItemStack(BuiltInRegistries.BLOCK
                    .getOptional(EOTPCore.id("crystal_cluster/void")).orElse(Blocks.AMETHYST_CLUSTER)));
        }

        @Override public RecipeType<RecipeHolder<Recipe<?>>> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("jei.eotp_core.crystal_depth_growth"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return Page.WIDTH; }
        @Override public int getHeight() { return 78; }

        @Override public void setRecipe(IRecipeLayoutBuilder layout, RecipeHolder<Recipe<?>> holder, IFocusGroup focuses) {
            var input = layout.addSlot(RecipeIngredientRole.INPUT, INPUT, Page.SLOT_Y);
            var output = layout.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT, Page.SLOT_Y);
            var r = holder.value() instanceof DepthGrowthRecipe rule ? rule : null;
            if (createLoaded) CreateStyle.depthSlots(input, output, r == null ? 1 : r.chance());
            else {
                input.setStandardSlotBackground();
                output.setOutputSlotBackground();
            }
            if (r == null) {
                var change = (RadiationRecipe) holder.value();
                input.addItemStack(new ItemStack(change.mother()))
                        .addRichTooltipCallback((s, tip) -> tip.add(Irradiation.requirement(change)));
                output.addItemStack(new ItemStack(change.result()))
                        .addRichTooltipCallback((s, tip) -> tip.add(Irradiation.duration(change)));
                return;
            }
            input.addItemStack(new ItemStack(r.mother())).addRichTooltipCallback((s, tip) -> {
                r.dimension().ifPresent(id -> tip.add(dimension(id)));
                if (r.hasHeightLimit()) tip.add(Component.literal(altitude(r)));
                r.enchanting().ifPresent(req -> tip.add(minimum(req)));
                r.requirements().ifPresent(req -> showLimits(req, tip));
            });
            output.addItemStack(new ItemStack(r.cluster()));
            output.addRichTooltipCallback((s, tip) ->
                    tip.add(Component.translatable("jei.eotp_core.growth_chance", percent(r))));
            var def = CrystalTypes.catalog().clusters().get(((CrystalTypes.Mature)r.cluster()).crystal);
            if (def != null) BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(def.drop())).ifPresent(drop ->
                    layout.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStack(new ItemStack(drop)));
        }

        @Override public void createRecipeExtras(IRecipeExtrasBuilder extras, RecipeHolder<Recipe<?>> holder, IFocusGroup focuses) {
            if (!createLoaded) extras.addRecipeArrowWidget().setPosition(77, Page.SLOT_Y+1);
            if (holder.value() instanceof DepthGrowthRecipe r && r.requirements().isPresent()) {
                // Only extended recipes need scrolling. Let JEI wrap long translations inside its clip.
                var lines = new java.util.ArrayList<net.minecraft.network.chat.FormattedText>();
                r.dimension().ifPresent(id -> lines.add(dimension(id)));
                if (r.hasHeightLimit()) lines.add(Component.literal(altitude(r)));
                r.enchanting().ifPresent(req -> lines.add(minimum(req)));
                lines.addAll(r.requirements().get().compactLines());
                extras.addScrollBoxWidget(95, 33, 79, 3)
                        .setScrollbarVisibility(ScrollbarVisibility.AUTO_HIDE).setContents(lines);
            }
        }

        private static void showLimits(DepthGrowthRecipe.Requirements req, mezz.jei.api.gui.builder.ITooltipBuilder tip) {
            int count = req.size();
            if (count <= 3) {
                for (var line : req.lines()) tip.add(line);
            } else tip.add(Component.translatable("jei.eotp_core.crystal_scroll", count));
        }

        private static Component dimension(ResourceLocation id) {
            return Component.translatableWithFallback(id.toLanguageKey("dimension"), id.toString());
        }
        private static String altitude(DepthGrowthRecipe r) {
            if (r.minY() == Integer.MIN_VALUE) return "Y ≤ " + r.maxY();
            if (r.maxY() == Integer.MAX_VALUE) return "Y ≥ " + r.minY();
            return "Y " + r.minY() + (r.minY()==r.maxY() ? "" : " … " + r.maxY());
        }
        private static String percent(DepthGrowthRecipe r) {
            return BigDecimal.valueOf(r.chance()).movePointRight(2).stripTrailingZeros().toPlainString() + "%";
        }

        @Override public void draw(RecipeHolder<Recipe<?>> holder, IRecipeSlotsView slots, GuiGraphics g, double x, double y) {
            if (holder.value() instanceof RadiationRecipe change) {
                Irradiation.draw(g, change, irradiation.getValue(), createLoaded);
                if (createLoaded) CreateStyle.depthArrow(g);
                return;
            }
            var r = (DepthGrowthRecipe)holder.value();
            var font = Minecraft.getInstance().font;
            if (createLoaded) {
                Scene.growth(g, null, r.mother().defaultBlockState(), (CrystalTypes.Mature)r.cluster(), timer.getValue());
                CreateStyle.depthArrow(g);
            } else {
                g.renderItem(new ItemStack(r.mother()), 43, 30);
                g.renderItem(new ItemStack(r.cluster()), 43, 14);
            }
            if (r.requirements().isPresent()) {
                g.drawString(font, Component.translatable("jei.eotp_core.growth_chance", percent(r)), 79, 41, 0xff7439a1, false);
                return;
            }
            boolean constrained = r.dimension().isPresent() || r.hasHeightLimit();
            int cursor = r.enchanting().isPresent() ? (constrained ? 3 : 13) : (r.dimension().isPresent() ? 12 : 19);
            if (r.dimension().isPresent()) {
                g.drawString(font, font.plainSubstrByWidth(dimension(r.dimension().get()).getString(), 92),
                        79, cursor, 0xff40384e, false);
                cursor += r.enchanting().isPresent() ? 10 : 13;
            }
            if (r.hasHeightLimit()) {
                g.drawString(font, altitude(r), 79, cursor, 0xff454553, false);
                cursor += r.enchanting().isPresent() ? 10 : 13;
            }
            if (r.enchanting().isPresent()) {
                var req = r.enchanting().get();
                if (ModList.get().isLoaded("apothic_enchanting")) StatBar.draw(g, req, cursor);
                else g.drawString(font, minimum(req), 79, cursor, 0xff454553, false);
                cursor += 23;
            }
            g.drawString(font, Component.translatable("jei.eotp_core.growth_chance", percent(r)), 79, cursor, 0xff7439a1, false);
        }

        private static Component statName(DepthGrowthRecipe.Enchanting req) {
            return Component.translatable("jei.eotp_core.crystal_stat." + req.stat().getSerializedName());
        }
        private static String threshold(DepthGrowthRecipe.Enchanting req) {
            return BigDecimal.valueOf(req.minimum()).stripTrailingZeros().toPlainString() + "%";
        }
        private static Component minimum(DepthGrowthRecipe.Enchanting req) {
            return Component.translatable("jei.eotp_core.crystal_stat.minimum", statName(req), threshold(req));
        }
        @Override public void getTooltip(mezz.jei.api.gui.builder.ITooltipBuilder tooltip, RecipeHolder<Recipe<?>> holder,
                                         IRecipeSlotsView slots, double x, double y) {
            if (holder.value() instanceof RadiationRecipe change) {
                if (x >= 66 && x < 170 && y >= 2 && y < 50) {
                    tooltip.add(Irradiation.requirement(change));
                    tooltip.add(Irradiation.duration(change));
                    tooltip.add(Component.translatable("jei.eotp_core.irradiation.reset"));
                }
                return;
            }
            var r = (DepthGrowthRecipe)holder.value();
            if (r.requirements().isPresent()) {
                // Keep the scrollable text unobstructed. A long list explains scrolling at the track.
                if (x >= 79 && x < 174 && y >= 3 && y < 36) {
                    var limits = r.requirements().get();
                    if (x >= 161 || limits.size() <= 3) showLimits(limits, tooltip);
                }
                return;
            }
            if (r.enchanting().isEmpty()) return;
            int n = (r.dimension().isPresent() ? 1 : 0) + (r.hasHeightLimit() ? 1 : 0);
            int top = n == 0 ? 13 : 3 + 10 * n;
            if (x >= 79 && x < 154 && y >= top && y < top + 18) tooltip.add(minimum(r.enchanting().get()));
        }
    }

    private static final class Irradiation {
        private static final ResourceLocation HUD = ResourceLocation.fromNamespaceAndPath(
                "nuclearcraftneohaul", "textures/gui/sprites/hud/rads_bar.png");

        static String threshold(RadiationRecipe r) {
            return "≥ " + com.nred.nuclearcraft.util.UnitHelper.prefix(r.minimum(), 3, "Rad/t");
        }

        static Component duration(RadiationRecipe r) {
            var seconds = BigDecimal.valueOf(r.duration()).divide(BigDecimal.valueOf(20)).stripTrailingZeros();
            return Component.translatable("jei.eotp_core.irradiation.duration", seconds.toPlainString());
        }

        static Component requirement(RadiationRecipe r) {
            return Component.translatable("jei.eotp_core.irradiation.chunk").append(" ").append(threshold(r));
        }

        // Six seconds of filling plus a short hold on each block. This never reads the client's chunk.
        static void draw(GuiGraphics g, RadiationRecipe r, int tick, boolean create) {
            int progress = Math.clamp(tick - 12, 0, 120);
            var block = progress == 120 ? r.result() : r.mother();
            if (create) Scene.mother(g, block.defaultBlockState());
            else g.renderItem(new ItemStack(block), 32, 20);
            motes(g, tick);
            var font = Minecraft.getInstance().font;
            var title = Component.translatable("jei.eotp_core.irradiation.chunk");
            var value = threshold(r);
            int left = 170 - font.width(value);
            int labelY = 11;
            if (66 + font.width(title) + 2 > left) labelY = 2;
            g.drawString(font, title, 66, labelY, 0xff41434c, false);
            g.drawString(font, value, left, 11, 0xff406223, false);
            int width = 100 * progress / 120;
            g.blit(HUD, 66, 24, 0, 0, 104, 10, 256, 256);
            if (width > 0) g.blit(HUD, 68, 26, 0, 10, width, 6, 256, 256);
            g.drawString(font, duration(r), 66, 40, 0xff7439a1, false);
        }

        private static void motes(GuiGraphics g, int tick) {
            for (int i = 0; i < 11; i++) {
                double f = ((tick + i * 7) % 48) / 48d;
                if (f < .12 || f > .91) continue;
                double angle = 2 * Math.PI * (i * .382 + f * .11);
                double dx = Math.cos(angle) * (21.2 + Math.sin(i) * 2);
                double dy = 8 - f * 32 + Math.sin(angle) * 3;
                if (Math.abs(dx) < 17 && dy > -18) continue;
                int color = f < .23 || f > .79 ? 0xff9baf83 : i % 3 == 0 ? 0xfff3ffb9 : 0xff72a53e;
                dot(g, dx, dy, f > .31 && f < .68 ? 2 : 1, color);
            }
            if (tick >= 132 && tick < 146) {
                double radius = 18 + 6d * (tick - 132) / 14;
                for (int j = 0; j < 9; j++) {
                    double angle = 2 * Math.PI * j / 9;
                    dot(g, Math.cos(angle) * radius, Math.sin(angle) * radius, 2, 0xfffcffd2);
                }
            }
        }

        private static void dot(GuiGraphics g, double x, double y, int size, int color) {
            int left = 40 + (int)Math.round(x), top = 28 + (int)Math.round(y);
            g.fill(left, top, left + size, top + size, color);
        }
    }

    private static final class StatBar {
        private static final ResourceLocation TEX = dev.shadowsoffire.apothic_enchanting.compat.InfusionRecipeCategory.TEXTURES;
        static void draw(GuiGraphics g, DepthGrowthRecipe.Enchanting req, int y) {
            var font = Minecraft.getInstance().font;
            boolean quanta = req.stat() == DepthGrowthRecipe.Stat.QUANTA;
            int i = quanta ? 1 : 2;
            int color = quanta ? 0xffa32c33 : 0xff782185;
            int v = 26 + 10*i;
            g.blit(TEX, 81, y,   7, v,   3, 1, 256, 256);
            g.blit(TEX, 80, y+1, 6, v+1, 5, 1, 256, 256);
            g.blit(TEX, 79, y+2, 5, v+2, 7, 3, 256, 256);
            g.blit(TEX, 80, y+5, 6, v+5, 5, 1, 256, 256);
            g.blit(TEX, 81, y+6, 7, v+6, 3, 1, 256, 256);
            var title = DepthPage.statName(req);
            String percent = DepthPage.threshold(req);
            int x = Math.max(129, 90 + font.width(title) + 3);
            g.drawString(font, title, 90, y, color, false);
            g.drawString(font, percent, Math.min(x, 176 - font.width(percent)), y, color, false);
            int length = Math.round(74 * req.minimum() / 100f);
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
            if (length < 74) g.fill(79, y+12, 153, y+17, 0xff787381);
            if (length > 0) g.blit(TEX, 79, y+12, length, 5, 0f, 56f+5*i, Math.max(1, Math.round(110*req.minimum()/100f)), 5, 256, 256);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
    }

    private static final class CreateStyle {
        static void depthSlots(IRecipeSlotBuilder input, IRecipeSlotBuilder result, double chance) {
            input.setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1);
            result.setBackground(CreateRecipeCategory.getRenderedSlot((float)chance), -1, -1);
        }
        static void depthArrow(GuiGraphics graphics) {
            AllGuiTextures.JEI_LONG_ARROW.render(graphics, 52, Page.SLOT_Y+3);
        }

        static void slots(IRecipeSlotBuilder first, IRecipeSlotBuilder second, IRecipeSlotBuilder result, double chance) {
            var slot = CreateRecipeCategory.getRenderedSlot();
            first.setBackground(slot, -1, -1);
            second.setBackground(slot, -1, -1);
            result.setBackground(CreateRecipeCategory.getRenderedSlot((float) chance), -1, -1);
        }

        static void arrow(GuiGraphics graphics) {
            // Use the rightmost 31px of Create's arrow without resampling its head.
            com.mojang.blaze3d.systems.RenderSystem.enableBlend();
            graphics.blit(ResourceLocation.fromNamespaceAndPath("create", "textures/gui/jei/widgets.png"),
                    116, 35, 59, 0, 31, 10, 256, 256);
            com.mojang.blaze3d.systems.RenderSystem.disableBlend();
        }
    }

    private static final class Scene {
        static void draw(GuiGraphics graphics, InfusionRecipe recipe, int tick) {
            growth(graphics, recipe.first().defaultBlockState(), recipe.second().defaultBlockState(),
                    (CrystalTypes.Mature)recipe.cluster(), tick);
        }

        static void mother(GuiGraphics graphics, BlockState state) {
            var pose = graphics.pose();
            pose.pushPose();
            try {
                pose.translate(40, 28, 110);
                pose.mulPose(Axis.XP.rotationDegrees(-22));
                pose.mulPose(Axis.YP.rotationDegrees(32));
                pose.scale(27, 27, 27);
                pose.translate(-.5, .5, -.5);
                block(graphics, state, 0, 0, 0);
            } finally {
                pose.popPose();
            }
        }

        static void growth(GuiGraphics graphics, BlockState side, BlockState base, CrystalTypes.Mature mature, int tick) {
            var pose = graphics.pose();
            pose.pushPose();
            try {
                boolean pair = side != null;
                pose.translate(pair ? 92.35f : 50, pair ? 45.97f : 28, 110);
                pose.mulPose(Axis.XP.rotationDegrees(-22));
                pose.mulPose(Axis.YP.rotationDegrees(pair ? -32 : 32));
                int scale = pair ? 24 : 19;
                pose.scale(scale, scale, scale);
                // Catnip flips model Y after applying local coordinates. Centre the two-block-tall scene.
                pose.translate(-.5, 1, -.5);
                if (side != null) block(graphics, side, -1, -1, 0);
                block(graphics, base, 0, 0, 0);
                if (tick < 22) {
                    drawGrowthOutline(graphics);
                } else {
                    int stage = Math.min(3, (tick - 22) / 22);
                    block(graphics, CrystalTypes.stageBlock(mature, stage).defaultBlockState(), 0, -1, 0);
                }
            } finally {
                pose.popPose();
            }
        }

        private static void drawGrowthOutline(GuiGraphics graphics) {
            float width = .04f;
            var pose = graphics.pose();
            for (int edge = 0; edge < 4; edge++) {
                pose.pushPose();
                pose.translate(edge == 1 ? 1 - width : 0, -1.002f, edge == 3 ? 1 - width : 0);
                pose.scale(edge < 2 ? width : 1, .012f, edge < 2 ? 1 : width);
                block(graphics, Blocks.SEA_LANTERN.defaultBlockState(), 0, 0, 0);
                pose.popPose();
            }
        }

        private static void block(GuiGraphics graphics, BlockState state, double x, double y, double z) {
            GuiGameElement.of(state).atLocal(x, y, z).scale(1)
                    .lighting(AnimatedKinetics.DEFAULT_LIGHTING).render(graphics);
        }
    }
}
