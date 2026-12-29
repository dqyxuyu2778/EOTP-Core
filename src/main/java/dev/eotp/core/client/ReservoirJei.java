package dev.eotp.core.client;

import dev.eotp.core.EOTPCore;
import flaxbeard.immersivepetroleum.api.crafting.IPRecipeTypes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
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
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;

@JeiPlugin
public final class ReservoirJei implements IModPlugin {
    private static final String IP = "immersivepetroleum";
    private static final RecipeType<Sheet> TYPE = RecipeType.create(EOTPCore.MOD_ID, "fluid_reservoirs", Sheet.class);

    private record Sheet(ResourceLocation id, Component title, FluidStack fluid, Component fluidName,
                         Component capacity, Component weight, Component extraction, Component flow,
                         Component detail, Rule dimensions, Rule biomes) {}
    private record Rule(Component row, List<String> entries) {}

    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("reservoir_jei"); }

    private static ItemStack machine(String name) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(IP, name)).getDefaultInstance();
    }

    @Override public void registerCategories(IRecipeCategoryRegistration registration) {
        if (ModList.get().isLoaded(IP)) {
            registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
        }
    }

    @Override public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!ModList.get().isLoaded(IP)) return;
        BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("mmcr:reservoir_drill_controller"))
                .ifPresent(item -> registration.addRecipeCatalyst(item.getDefaultInstance(), TYPE));
        for (String name : List.of("seismic_survey", "derrick", "pumpjack")) {
            ItemStack stack = machine(name);
            if (!stack.isEmpty()) registration.addRecipeCatalyst(stack, TYPE);
        }
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (ModList.get().isLoaded(IP) && level != null) {
            registration.addRecipes(TYPE, Petroleum.read(level.getRecipeManager()));
        }
    }

    // Keep optional IP classes out of the outer plugin and category signatures.
    private static final class Petroleum {
        static List<Sheet> read(RecipeManager recipes) {
            List<Sheet> sheets = new ArrayList<>();
            for (var holder : recipes.getAllRecipesFor(IPRecipeTypes.RESERVOIR.get())) {
                var r = holder.value();
                Fluid fluid = r.getFluid();
                if (fluid == null || fluid == Fluids.EMPTY) continue;
                var dimensions = new ArrayList<String>();
                var biomes = new ArrayList<String>();
                r.getDimensions().forEach(d -> dimensions.add(d.location().toString()));
                r.getBiomes().forEach(b -> biomes.add(b.getString()));
                var title = Component.translatableWithFallback("desc.immersivepetroleum.info.reservoir." + r.name, r.name);
                var stack = new FluidStack(fluid, 1000);
                sheets.add(new Sheet(holder.id(), title, stack, stack.getHoverName(), tr("infinite"),
                        tr("weight", r.weight), tr("extraction"), tr("constant"), tr("unlimited_detail"),
                        restriction(dimensions, r.getDimensions().isBlacklist(), true),
                        restriction(biomes, r.getBiomes().isBlacklist(), false)));
            }
            sheets.sort(Comparator.comparing(Sheet::id));
            return sheets;
        }
    }

    private static Component tr(String suffix, Object... args) {
        return Component.translatable("jei.eotp_core.reservoir." + suffix, args);
    }

    private static Component label(String id, boolean dimension) {
        if (dimension) {
            String realm = switch (id) {
                case "minecraft:overworld" -> "overworld";
                case "minecraft:the_nether" -> "nether";
                case "minecraft:the_end" -> "end";
                case "twilightforest:twilight_forest" -> "twilight";
                default -> null;
            };
            if (realm != null) return Component.translatable("jei.eotp_core.realm." + realm);
        }
        boolean tag = id.startsWith("#");
        String prefix = dimension ? "dimension." : tag ? "tag.worldgen.biome." : "biome.";
        return Component.translatableWithFallback(prefix + ResourceLocation.parse(tag ? id.substring(1) : id).toLanguageKey(), id);
    }

    private static Rule restriction(List<String> entries, boolean exclude, boolean dimension) {
        entries.sort(null);
        Component value;
        if (entries.isEmpty()) {
            value = Component.translatable("jei.eotp_core.vein_unrestricted");
        } else {
            var list = Component.empty();
            for (String id : entries) {
                if (!list.getSiblings().isEmpty()) list.append(Component.translatable("jei.eotp_core.vein_or"));
                list.append(label(id, dimension));
            }
            value = exclude ? tr("exclude", list) : list;
        }
        var row = Component.translatable(dimension ? "jei.eotp_core.vein_realm_row" : "jei.eotp_core.vein_biome_row", value);
        return new Rule(row, List.copyOf(entries));
    }

    private static final class Category implements IRecipeCategory<Sheet> {
        private final IDrawable icon;
        Category(IGuiHelper gui) { icon = gui.createDrawableItemStack(machine("seismic_survey")); }

        @Override public RecipeType<Sheet> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return tr("title"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return 162; }
        @Override public int getHeight() { return 101; }
        @Override public ResourceLocation getRegistryName(Sheet s) { return s.id; }

        @Override public void setRecipe(IRecipeLayoutBuilder builder, Sheet s, IFocusGroup focuses) {
            // The preview fills the gauge. There is no finite reservoir capacity to display.
            int volume = s.fluid.getAmount();
            builder.addOutputSlot(4, 20).setFluidRenderer(volume, false, 32, 48).addFluidStack(s.fluid.getFluid(), volume)
                    .addRichTooltipCallback((view, tips) -> {
                        tips.clear();
                        tips.add(s.fluidName);
                        tips.add(s.capacity);
                    });
        }

        @Override public void draw(Sheet s, IRecipeSlotsView slots, GuiGraphics g, double mx, double my) {
            var font = Minecraft.getInstance().font;
            Component weight = s.weight;
            int end = getWidth() - 2;
            int right = end - font.width(weight);
            boolean secondRow = 2 + font.width(s.title) > right - 6 && 42 + font.width(s.fluidName) <= right - 6;
            drawClipped(g, s.title, 2, 2, secondRow ? end : right - 6, 0x333333);
            g.drawString(font, weight, right, secondRow ? 20 : 2, 0x555555, false);
            g.fill(2, 14, end, 15, 0xff999999);
            g.fill(3, 19, 37, 69, 0xffffffff);
            g.fill(3, 19, 36, 68, 0xff373737);
            drawClipped(g, s.fluidName, 42, 20, secondRow ? right - 6 : end, 0x383838);
            drawClipped(g, s.capacity, 42, 33, end, 0x414141);
            drawClipped(g, s.extraction, 42, 46, end, 0x515151);
            drawClipped(g, s.flow, 42, 59, end, 0x245463);
            g.fill(2, 73, end, 74, 0xff999999);
            drawClipped(g, s.dimensions.row, 2, 78, end, 0x414141);
            drawClipped(g, s.biomes.row, 2, 90, end, 0x414141);
        }

        private static void drawClipped(GuiGraphics g, Component value, int x, int y, int end, int color) {
            var font = Minecraft.getInstance().font;
            String text = value.getString();
            if (font.width(text) > end - x) text = font.plainSubstrByWidth(text, end - x - font.width("…")) + "…";
            g.drawString(font, text, x, y, color, false);
        }

        @Override public void getTooltip(ITooltipBuilder tips, Sheet s, IRecipeSlotsView slots, double x, double y) {
            if (y >= 75) {
                boolean dimension = y < 89;
                Rule rule = dimension ? s.dimensions : s.biomes;
                tips.add(rule.row);
                for (String entry : rule.entries) tips.add(Component.literal(entry));
            } else if (y < 15) {
                tips.add(s.title);
                tips.add(Component.literal(s.id.toString()));
            } else if (x >= 39 && y < 44) {
                tips.add(s.fluidName);
                tips.add(s.capacity);
            } else if (x >= 39) {
                tips.add(s.detail);
            }
        }
    }
}
