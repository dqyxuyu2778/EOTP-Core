package dev.eotp.core.client;

import com.github.ysbbbbbb.kaleidoscopetavern.block.plant.*;
import com.github.ysbbbbbb.kaleidoscopetavern.block.properties.TrellisType;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.grape.GrapeVarieties;
import java.text.NumberFormat;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import java.util.*;
import mezz.jei.api.*;
import mezz.jei.api.gui.ITickTimer;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.*;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;

@JeiPlugin
public final class GrapePlantingJei implements IModPlugin {
    private static final RecipeType<Row> TYPE = new RecipeType<>(EOTPCore.id("grape_planting"), Row.class);
    private static ResourceLocation tavern(String path) { return ResourceLocation.fromNamespaceAndPath(GrapeVarieties.TAVERN, path); }
    private static ItemStack item(ResourceLocation id) { return BuiltInRegistries.ITEM.get(id).getDefaultInstance(); }
    private static boolean enabled() { return ModList.get().isLoaded(GrapeVarieties.TAVERN); }
    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("grape_planting_jei"); }
    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        if (enabled()) registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
    }
    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (enabled()) registration.addRecipeCatalyst(item(tavern("trellis")), TYPE);
    }
    public record Row(List<Block> soils, Block crop, Block vine, ItemStack harvest, Float chance) {}
    private static Row row(GrapeVarieties.Soil soil, ResourceLocation crop, ResourceLocation vine, ResourceLocation yield, Float chance) {
        return new Row(soil.blocks(), BuiltInRegistries.BLOCK.get(crop), BuiltInRegistries.BLOCK.get(vine), item(yield), chance);
    }
    @Override public void registerRecipes(IRecipeRegistration registration) {
        if (!enabled()) return;
        List<Row> rows = new ArrayList<>();
        for (String prefix : List.of("", "ice_", "gold_")) {
            rows.add(row(new GrapeVarieties.Soil(tavern("can_grow_" + prefix + "grape"), true),
                tavern(prefix + "grape_crop"), tavern(prefix + "grapevine_trellis"), tavern(prefix + "grape"), null));
        }
        for (var v : GrapeVarieties.all()) rows.add(row(v.soil(), v.crop(), v.trellis(), v.harvest(), v.chance()));
        registration.addRecipes(TYPE, rows);
    }
    private static class Category implements IRecipeCategory<Row> {
        private final ITickTimer timer;
        private Level source;
        private final Map<Row, PonderLevel> stages = new HashMap<>();
        private static final BlockPos SOIL = new BlockPos(0, 0, 0), POST = SOIL.above(),
                JOINT = POST.above(), ARM = JOINT.east(), GRAPES = ARM.below();
        private static final int[] SPARKS = {18,76,33, 48,66,17, 76,101,12, 128,103,36};
        private final IDrawable icon;
        Category(IGuiHelper gui) {
            icon = gui.createDrawableItemStack(item(tavern("grape")));
            timer = gui.createTickTimer(180, 179, false);
        }
        @Override public RecipeType<Row> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return label("title"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 166; }
        @Override public int getHeight() { return 102; }
        @Override public void setRecipe(IRecipeLayoutBuilder layout, Row row, IFocusGroup focus) {
            var soil = layout.addSlot(RecipeIngredientRole.CATALYST, 5, 80).setSlotName("soil")
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1);
            row.soils.stream().map(Block::asItem).filter(i -> i != Items.AIR).distinct().forEach(soil::addItemLike);
            layout.addSlot(RecipeIngredientRole.INPUT, 27, 80)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1).addItemStack(item(tavern("grapevine")));
            layout.addSlot(RecipeIngredientRole.CATALYST, 49, 80)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1).addItemLike(Items.SHEARS);
            var output = layout.addSlot(RecipeIngredientRole.OUTPUT, 145, 80)
                    .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1).addItemStack(row.harvest);
            if (row.chance != null) {
                var percent = NumberFormat.getPercentInstance(Locale.ROOT);
                percent.setMaximumFractionDigits(4);
                var tip = label("chance", percent.format(row.chance));
                output.addRichTooltipCallback((view, tooltip) -> tooltip.add(tip));
            }
        }
        private static Component label(String key, Object... args) { return Component.translatable("jei.eotp_core.grape." + key, args); }
        @Override public void draw(Row row, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            AllGuiTextures.JEI_LONG_ARROW.render(graphics, 69, 83);
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            if (source != level) { stages.clear(); source = level; }
            var scene = stages.computeIfAbsent(row, ignored -> new PonderLevel(BlockPos.ZERO, level));
            int t = timer.getValue();
            var soil = slots.findSlotByName("soil").flatMap(IRecipeSlotView::getDisplayedItemStack)
                .map(ItemStack::getItem).filter(BlockItem.class::isInstance).map(i -> ((BlockItem)i).getBlock())
                .orElseGet(() -> row.soils.isEmpty() ? Blocks.AIR : row.soils.getFirst());
            var bare = BuiltInRegistries.BLOCK.get(tavern("trellis")).defaultBlockState();
            var planted = row.vine.defaultBlockState();
            stage(scene, SOIL, soil.defaultBlockState());
            stage(scene, POST, t < 18 ? bare : planted.setValue(GrapevineTrellisBlock.AGE, Math.min(3, (t-18)/7)));
            stage(scene, JOINT, (t < 48 ? bare : planted.setValue(GrapevineTrellisBlock.AGE, Math.min(3, (t-48)/7)))
                    .setValue(ITrellis.TYPE, TrellisType.CROSS_EAST_WEST));
            stage(scene, ARM, (t < 75 ? bare : planted.setValue(GrapevineTrellisBlock.AGE, 3))
                    .setValue(ITrellis.TYPE, TrellisType.EAST_WEST));
            stage(scene, GRAPES, t < 82 || t >= 154 ? Blocks.AIR.defaultBlockState()
                    : row.crop.defaultBlockState().setValue(GrapeCropBlock.AGE, Math.min(5, (t-82)/9)));
            var pose = graphics.pose();
            graphics.flush();
            pose.pushPose();
            try {
                pose.translate(70, 47, 110);
                pose.mulPose(Axis.XP.rotationDegrees(-15.5F));
                pose.mulPose(Axis.YP.rotationDegrees(-21F));
                block(graphics, scene, SOIL);
                block(graphics, scene, POST);
                block(graphics, scene, JOINT);
                block(graphics, scene, ARM);
                block(graphics, scene, GRAPES);
                graphics.flush();
            } finally { pose.popPose(); }
            if (t >= 2 && t <= 22) {
                float u = Math.min(1, (t-2)/16f);
                drawItem(graphics, item(tavern("grapevine")), 40+15*u, 32+6*u, 1);
            }
            for (int i=0; i<SPARKS.length; i+=3) {
                int age = t - SPARKS[i];
                if (age <= 0 || age >= 18) continue;
                for (int j=0; j<3; j++) {
                    int step = age - j*3;
                    if (step <= 0 || step >= 12) continue;
                    int x = SPARKS[i+1] + (j==0 ? -5 : j==1 ? 5 : 0);
                    int y = SPARKS[i+2] + (j==0 ? 3 : j==1 ? 6 : -3) - step/2;
                    int r = step >= 4 && step <= 8 ? 2 : 1;
                    int color = t < 120 ? 0xffeeff91 : 0xfffff5c3;
                    graphics.fill(x-r,y,x+r+1,y+1,250,color);
                    graphics.fill(x,y-r,x+1,y+r+1,250,color);
                }
            }
            if (t >= 139 && t < 158) {
                float u = Math.min(1,(t-139)/14f);
                drawItem(graphics, Items.SHEARS.getDefaultInstance(), 113-20*u, 23+5*u, -1);
            }
            if (t >= 154) {
                float u = (t-154)/26f;
                drawItem(graphics, row.harvest, 92+34*u, 36+20*u-11*(float)Math.sin(u*Math.PI), Math.min(1, (1-u)/.14f));
            }
        }
        private static void drawItem(GuiGraphics g, ItemStack stack, float x, float y, float scale) {
            var p = g.pose();
            p.pushPose();
            try {
                p.translate(x + 8, y + 8, 110);
                p.scale(scale, Math.abs(scale), 1);
                g.renderItem(stack, -8, -8);
            } finally { p.popPose(); }
        }
        private static void stage(PonderLevel world, BlockPos pos, BlockState state) {
            if (world.getBlockState(pos) != state) world.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
        private static void block(GuiGraphics g, PonderLevel scene, BlockPos pos) {
            var state = scene.getBlockState(pos);
            if (!state.isAir()) GuiGameElement.of(state).atLocal(pos.getX()-.5, 1-pos.getY(), -.5)
                    .scale(22).lighting(AnimatedKinetics.DEFAULT_LIGHTING).render(g);
        }
    }
}
