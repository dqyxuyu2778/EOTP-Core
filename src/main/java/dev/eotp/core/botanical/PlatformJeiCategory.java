package dev.eotp.core.botanical;

import com.mojang.blaze3d.systems.RenderSystem;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import velrondevs.botania.api.recipe.TerrestrialAgglomerationRecipe;
import velrondevs.botania.client.gui.HUDHandler;
import velrondevs.botania.client.integration.jei.PetalApothecaryRecipeCategory;
import velrondevs.botania.client.integration.jei.TerrestrialAgglomerationRecipeCategory;
import velrondevs.botania.registry.BotaniaBlocks;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;

/** A separate JEI category for EOTP's custom supports, sharing Botania's own ring, title, icon and HUD. */
public final class PlatformJeiCategory implements IRecipeCategory<PlatformRecipe> {
    public static final RecipeType<PlatformRecipe> TYPE = RecipeType.create("eotp_core", "terra_plate", PlatformRecipe.class);
    private static final int WIDTH = 170, HEIGHT = 157, OFFSET = (WIDTH - 114) / 2;
    private static final int MANA_X = OFFSET + 6, MANA_Y = HEIGHT - 5;
    private static final int PLATE_Y = 91, SUPPORT_Y = 125;
    private final TerrestrialAgglomerationRecipeCategory nativePage;
    private final IDrawable ring;

    public PlatformJeiCategory(IGuiHelper gui) {
        nativePage = new TerrestrialAgglomerationRecipeCategory(gui);
        ring = gui.createDrawable(ResourceLocation.fromNamespaceAndPath("botania", "textures/gui/terrasteel_jei_overlay.png"),
                42, 29, 64, 64);
    }

    public record Split(List<TerrestrialAgglomerationRecipe> nativePlates, List<PlatformRecipe> custom) {}
    public static Split split(List<TerrestrialAgglomerationRecipe> sorted) {
        var nativePlates = new ArrayList<TerrestrialAgglomerationRecipe>();
        var custom = new ArrayList<PlatformRecipe>();
        for (var plate : sorted) {
            if (plate instanceof PlatformRecipe core) custom.add(core);
            else nativePlates.add(plate);
        }
        return new Split(nativePlates, custom);
    }

    @Override public RecipeType<PlatformRecipe> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return nativePage.getTitle(); }
    @Override public IDrawable getIcon() { return nativePage.getIcon(); }
    @Override public int getWidth() { return WIDTH; }
    @Override public int getHeight() { return HEIGHT; }
    @Override public ResourceLocation getRegistryName(PlatformRecipe recipe) { return nativePage.getRegistryName(recipe); }

    static boolean converts(PlatformRecipe.Rules rules) {
        var change = rules.replace();
        return change.center().isPresent() || change.edge().isPresent() || change.corner().isPresent();
    }

    static LinkedHashMap<PlatformRecipe.Support, Integer> materials(PlatformRecipe.Platform base) {
        var counts = new LinkedHashMap<PlatformRecipe.Support, Integer>();
        counts.merge(base.corner(), 4, Integer::sum);
        counts.merge(base.edge(), 4, Integer::sum);
        counts.merge(base.center(), 1, Integer::sum);
        return counts;
    }

    private static Component mana(PlatformRecipe recipe) {
        return Component.translatable("jei.eotp_core.plate_mana", NumberFormat.getIntegerInstance(Locale.ROOT).format(recipe.getMana()));
    }
    @Override public void setRecipe(IRecipeLayoutBuilder layout, PlatformRecipe recipe, IFocusGroup focuses) {
        layout.addSlot(RecipeIngredientRole.OUTPUT, OFFSET + 48, 37).addItemStack(recipe.getResultItem(RegistryAccess.EMPTY));
        Vec2 point = new Vec2(48, 5);
        Vec2 center = new Vec2(48, 37);
        double angle = 360.0 / recipe.getIngredients().size();
        for (var ingredient : recipe.getIngredients()) {
            layout.addSlot(RecipeIngredientRole.INPUT, OFFSET + (int)point.x, (int)point.y).addIngredients(ingredient);
            point = PetalApothecaryRecipeCategory.rotatePointAbout(point, center, angle);
        }
        if (converts(recipe.rules())) {
            platform(layout, recipe, 41, false);
            platform(layout, recipe, 129, true);
        } else {
            platform(layout, recipe, 85, false);
            var counts = materials(recipe.rules().platform());
            int row = 0;
            for (var support : counts.keySet()) {
                var items = stacks(support);
                if (!items.isEmpty()) layout.addSlot(RecipeIngredientRole.CATALYST, 142, legendY(counts.size(), row)).addItemStacks(items);
                row++;
            }
        }
    }

    static List<ItemStack> stacks(PlatformRecipe.Support support) {
        if (support.tag() == null) {
            var item = support.display();
            return item.isEmpty() ? List.of() : List.of(item);
        }
        var result = new ArrayList<ItemStack>();
        for (var holder : BuiltInRegistries.BLOCK.getTagOrEmpty(support.tag())) {
            var stack = new ItemStack(holder.value());
            if (!stack.isEmpty()) result.add(stack);
        }
        return result;
    }

    private static void platform(IRecipeLayoutBuilder layout, PlatformRecipe recipe, int centerX, boolean after) {
        layout.addSlot(RecipeIngredientRole.CATALYST, centerX - 8, PLATE_Y).addItemStack(new ItemStack(BotaniaBlocks.terraPlate))
                .addRichTooltipCallback((slot, tips) -> tips.add(mana(recipe)));
        var rules = recipe.rules();
        for (int row = -2; row <= 2; row++) {
            for (int x = -1; x <= 1; x++) {
                int z = row - x;
                if (Math.abs(z) > 1) continue;
                var replacement = rules.replace().at(x,z);
                BlockState change = replacement.orElse(null);
                var items = after && change != null ? List.of(new ItemStack(change.getBlock())) : stacks(rules.platform().at(x,z));
                if (items.isEmpty() || items.getFirst().isEmpty()) continue;
                var role = change == null ? RecipeIngredientRole.CATALYST :
                        after ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT;
                int position = Math.abs(x) + Math.abs(z);
                layout.addSlot(role, centerX + 16 * (x-z) - 8, SUPPORT_Y + 8 * row - 8)
                        .addItemStacks(items).addRichTooltipCallback((slot, tips) -> {
                            tips.add(Component.translatable("jei.eotp_core.plate_position_" + position));
                            if (!after && change != null) tips.add(Component.translatable("jei.eotp_core.plate_replaces", change.getBlock().getName()));
                        });
            }
        }
    }
    private static int legendY(int rows, int index) { return 105 + (2 - rows) * 10 + index * (rows == 3 ? 18 : 23); }
    static void roman(GuiGraphics g, int x, int y, int n) {
        int left = x - n*2 + 1;
        int c = 0xff444052;
        g.fill(left, y, left+n*3, y+1, c);
        g.fill(left, y+6, left+n*3, y+7, c);
        for (int i = 0; i < n; i++) g.fill(left+1+3*i, y, left+2+3*i, y+7, c);
    }
    @Override public void draw(PlatformRecipe recipe, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        ring.draw(g, OFFSET + 25, 14);
        HUDHandler.renderManaBar(g, MANA_X, MANA_Y, 0x0000ff, .75f, recipe.getMana(), 100_000);
        RenderSystem.disableBlend();
        if (converts(recipe.rules())) {
            roman(g, 8, 96, 1);
            roman(g, 161, 96, 2);
        } else {
            var counts = materials(recipe.rules().platform());
            int row = 0;
            for (int count : counts.values()) {
                int y = legendY(counts.size(), row) + 5;
                roman(g, 135, y, row+1);
                g.drawString(Minecraft.getInstance().font, Integer.toString(count), 161, y, 0xff3e3d4b, false);
                row++;
            }
        }
    }
    @Override public void getTooltip(ITooltipBuilder tooltip, PlatformRecipe recipe, IRecipeSlotsView slots, double x, double y) {
        if (x >= MANA_X && x < MANA_X+102 && y >= MANA_Y && y < HEIGHT) tooltip.add(mana(recipe));
    }
}
