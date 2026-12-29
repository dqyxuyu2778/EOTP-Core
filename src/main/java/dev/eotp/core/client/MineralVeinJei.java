package dev.eotp.core.client;

import blusunrize.immersiveengineering.api.crafting.StackWithChance;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import dev.eotp.core.EOTPCore;
import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import mezz.jei.api.*;
import mezz.jei.api.gui.builder.*;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.*;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.ModList;

@JeiPlugin
public final class MineralVeinJei implements IModPlugin {
    private record Output(ItemStack item, float chance, boolean spoil) {}
    private record Sheet(RecipeHolder<MineralMix> vein, List<Output> entries, int index) {}
    private static final int PER_PAGE = 12;
    private static final RecipeType<Sheet> TYPE = RecipeType.create(EOTPCore.MOD_ID, "mineral_veins", Sheet.class);
    public ResourceLocation getPluginUid() { return EOTPCore.id("mineral_vein_jei"); }
    private static boolean available() { return ModList.get().isLoaded("immersiveengineering"); }
    private static ItemStack machine(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("immersiveengineering", path)).getDefaultInstance();
    }
    public void registerCategories(IRecipeCategoryRegistration r) {
        if (available()) r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper()));
    }
    public void registerRecipeCatalysts(IRecipeCatalystRegistration r) {
        if (available()) {
            r.addRecipeCatalyst(machine("sample_drill"), TYPE);
            r.addRecipeCatalyst(machine("excavator"), TYPE);
            var wheel = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("mmcr:vein_excavator_controller"));
            wheel.ifPresent(item -> r.addRecipeCatalyst(item.getDefaultInstance(), TYPE));
        }
    }
    public void registerRecipes(IRecipeRegistration r) {
        var level = Minecraft.getInstance().level;
        if (!available() || level == null) return;
        List<Sheet> sheets = new ArrayList<>();
        for (var h : MineralMix.RECIPES.getRecipes(level).stream().sorted(java.util.Comparator.comparing(RecipeHolder::id)).toList()) {
            List<Output> outputs = new ArrayList<>();
            append(outputs, h.value().outputs, false);
            append(outputs, h.value().spoils, true);
            for (int i = 0; i < outputs.size(); i += PER_PAGE)
                sheets.add(new Sheet(h, List.copyOf(outputs.subList(i, Math.min(i + PER_PAGE, outputs.size()))), i / PER_PAGE));
        }
        r.addRecipes(TYPE, sheets);
    }
    private static void append(List<Output> into, List<StackWithChance> group, boolean spoil) {
        for (var entry : group) {
            var stack = entry.stack().get();
            if (!stack.isEmpty() && entry.chance() > 0) into.add(new Output(stack, entry.chance(), spoil));
        }
    }
    private static String percent(double value) {
        NumberFormat fmt = NumberFormat.getPercentInstance(Locale.ROOT);
        fmt.setMaximumFractionDigits(2);
        return fmt.format(value);
    }

    private static final class Category implements IRecipeCategory<Sheet> {
        private final IDrawable icon, slot;
        Category(IGuiHelper gui) {
            icon = gui.createDrawableItemStack(machine("coresample"));
            slot = gui.getSlotDrawable();
        }
        public RecipeType<Sheet> getRecipeType() { return TYPE; }
        public Component getTitle() { return Component.translatable("jei.eotp_core.veins"); }
        public IDrawable getIcon() { return icon; }
        public int getWidth() { return 162; }
        public int getHeight() { return 135; }
        public ResourceLocation getRegistryName(Sheet sheet) {
            var id = sheet.vein.id();
            return sheet.index == 0 ? id : id.withSuffix("/page_" + (sheet.index + 1));
        }
        public void setRecipe(IRecipeLayoutBuilder b, Sheet sheet, IFocusGroup focus) {
            for (int i = 0; i < sheet.entries.size(); ++i) {
                var out = sheet.entries.get(i);
                var label = Component.translatable(out.spoil ? "jei.eotp_core.vein_spoil" : "jei.eotp_core.vein_ore", percent(out.chance));
                b.addSlot(RecipeIngredientRole.OUTPUT, 4 + i % 4 * 40, 25 + i / 4 * 30)
                    .setBackground(slot, -1, -1).addItemStack(out.item)
                    .addRichTooltipCallback((view, tooltip) -> {
                        tooltip.add(label);
                        if (blusunrize.immersiveengineering.api.excavator.ExcavatorHandler.mineralVeinYield <= 0)
                            tooltip.add(Component.translatable("jei.eotp_core.reservoir.infinite"));
                    });
            }
        }
        public void draw(Sheet sheet, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            var font = Minecraft.getInstance().font;
            var mix = sheet.vein.value();
            g.drawString(font, Component.translatableWithFallback(MineralMix.getTranslationKey(sheet.vein.id()),
                    MineralMix.getPlainName(sheet.vein.id())), 2, 1, 0x393939, false);
            g.drawString(font, Component.translatable("jei.eotp_core.vein_summary", mix.weight, percent(mix.failChance)),
                    2, 13, 0x555555, false);
            for (int i = 0; i < sheet.entries.size(); ++i) {
                var out = sheet.entries.get(i);
                g.drawString(font, percent(out.chance), 3 + i % 4 * 40, 43 + i / 4 * 30,
                        out.spoil ? 0x845929 : 0x303030, false);
            }
            showRule(g, sheet, true, 111);
            showRule(g, sheet, false, 123);
        }

        // MineralMix.validBiome tests every group; BiomeTagPredicate tests any tag in its group.
        // Realm tags describe biome membership, including in packs which reuse a biome elsewhere.
        private static final Map<String, String> REALMS = Map.of(
                "minecraft:is_overworld", "overworld", "minecraft:is_nether", "nether",
                "minecraft:is_end", "end", "twilightforest:in_twilight_forest", "twilight",
                "kubejs:in_fruit_realm", "fruit_realm");

        private List<List<ResourceLocation>> groups(Sheet sheet, boolean realms) {
            return sheet.vein.value().biomeTagPredicates.stream()
                    .map(group -> group.tags().stream().map(tag -> tag.location()).sorted().toList())
                    .filter(tags -> (!tags.isEmpty() && tags.stream().allMatch(id -> REALMS.containsKey(id.toString()))) == realms)
                    .sorted(java.util.Comparator.comparing(Object::toString)).toList();
        }

        private String tagLabel(ResourceLocation id) {
            String realm = REALMS.get(id.toString());
            if (realm != null) return Component.translatable("jei.eotp_core.realm." + realm).getString();
            return Component.translatableWithFallback("tag.worldgen.biome." + id.toLanguageKey(),
                    "#" + id).getString();
        }

        private void showRule(GuiGraphics graphics, Sheet sheet, boolean realm, int y) {
            var groups = groups(sheet, realm);
            String or = Component.translatable("jei.eotp_core.vein_or").getString();
            String and = Component.translatable("jei.eotp_core.vein_and").getString();
            String text = groups.stream().map(group -> group.stream().map(this::tagLabel).collect(Collectors.joining(or)))
                    .collect(Collectors.joining(and));
            if (groups.isEmpty()) text = Component.translatable("jei.eotp_core.vein_unrestricted").getString();
            String row = Component.translatable(realm ? "jei.eotp_core.vein_realm_row" : "jei.eotp_core.vein_biome_row", text).getString();
            var font = Minecraft.getInstance().font;
            int width = getWidth() - 4;
            if (font.width(row) > width) row = font.plainSubstrByWidth(row, width - font.width("…")) + "…";
            graphics.drawString(font, row, 2, y, 0x455b67, false);
        }

        public void getTooltip(ITooltipBuilder tips, Sheet sheet, IRecipeSlotsView slots, double x, double y) {
            if (x < 2 || x >= getWidth()-2 || y < 109 || y >= 134) return;
            boolean realm = y < 121;
            if (realm) tips.add(Component.translatable("jei.eotp_core.vein_realm_note"));
            var groups = groups(sheet, realm);
            if (groups.isEmpty()) tips.add(Component.translatable("jei.eotp_core.vein_unrestricted"));
            for (var group : groups) tips.add(Component.literal(group.stream().map(tag -> "#" + tag)
                    .collect(Collectors.joining(Component.translatable("jei.eotp_core.vein_or").getString()))));
        }
    }
}
