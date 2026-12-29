package dev.eotp.core.compat.aurora.client;

import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.ISubtypeRegistration;

import appeng.api.client.AEKeyRendering;
import appeng.api.stacks.GenericStack;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import com.hollingsworth.arsnouveau.common.block.tile.VolcanicSourcelinkTile;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.AuroraKeys;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.sourcelink.AmbrosiumSourcelink;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.IIngredientRenderer;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** One JEI entry per link, without synthetic crafting recipes. */
@JeiPlugin
public final class SourcelinkJei implements IModPlugin {
    private static final RecipeType<Entry> TYPE = RecipeType.create(EOTPCore.MOD_ID, "sourcelink", Entry.class);
    private static final String LANG = "jei.eotp_core.sourcelink.";
    private record Entry(SourcelinkPage page, ItemStack link, List<ItemStack> inputs) {}

    @Override public ResourceLocation getPluginUid() { return EOTPCore.id("sourcelink_jei"); }
    // JEI collects the actual Ars tab. A subtype is sufficient; adding a second list would duplicate it.
    @Override public void registerItemSubtypes(ISubtypeRegistration registry) {
        registry.registerSubtypeInterpreter(BlockRegistry.CREATIVE_SOURCE_JAR.get().asItem(), new ISubtypeInterpreter<ItemStack>() {
            @Override public Object getSubtypeData(ItemStack stack, UidContext context) {
                var type = SpecialSource.in(stack);
                return type == null ? null : type.id;
            }
            @Override public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                var type = SpecialSource.in(stack);
                return type == null ? "" : type.id.toString();
            }
        });
    }

    @Override public void registerCategories(IRecipeCategoryRegistration r) {
        r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper()));
    }

    @Override public void registerRecipes(IRecipeRegistration r) {
        List<Entry> entries = new ArrayList<>();
        for (var page : SourcelinkPage.values()) {
            var stack = item(page.id);
            if (!stack.isEmpty()) entries.add(new Entry(page, stack, inputs(page,r)));
        }
        r.addRecipes(TYPE, entries);
    }

    private static ItemStack item(String key) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(key)).getDefaultInstance();
    }
    private static List<ItemStack> inputs(SourcelinkPage page, IRecipeRegistration r) {
        return switch (page.role) {
            case LIQUID -> List.of();
            case FUEL -> {
                // Ars increments progress inside getSourceValue, so use a detached probe only
                // while JEI builds its index. Never touch a placed link or repeat this in draw().
                var state = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(page.id)).defaultBlockState();
                var probe = new VolcanicSourcelinkTile(net.minecraft.core.BlockPos.ZERO, state);
                yield r.getIngredientManager().getAllItemStacks().stream()
                        .filter(stack -> !stack.isEmpty() && probe.getSourceValue(stack) > 0).toList();
            }
            case TOWERS -> BuiltInRegistries.BLOCK.getTag(TagKey.create(Registries.BLOCK,
                            EOTPCore.id("distillation_tower_controllers")))
                    .map(set -> set.stream().map(h -> new ItemStack(h.value())).filter(s -> !s.isEmpty()).toList())
                    .orElse(List.of());
            case ALTAR_FUEL -> BuiltInRegistries.ITEM.holders()
                    .filter(h -> h.getData(com.aetherteam.aether.data.resources.registries.AetherDataMaps.ALTAR_FUEL) != null)
                    .map(ItemStack::new).filter(s -> AmbrosiumSourcelink.Tile.sourceFor(s) > 0)
                    .sorted(Comparator.comparingInt(AmbrosiumSourcelink.Tile::sourceFor)).toList();
            default -> page.ids.stream().map(SourcelinkJei::item).filter(s -> !s.isEmpty()).toList();
        };
    }
    private static ItemStack output(SourcelinkPage page) {
        var kind = switch (page) {
            case AURORIAN -> SpecialSource.AURORIAN;
            case DISTILLATION -> SpecialSource.STEAM;
            case DRAGON -> SpecialSource.DRAGON;
            case BUBBLE -> SpecialSource.BUBBLE;
            case FERMENTATION -> SpecialSource.FERMENTATION;
            case CELEBRATION -> SpecialSource.CELEBRATION;
            case RADIATION -> SpecialSource.RADIATION;
            default -> null;
        };
        // For variable sources the stack is an identity for JEI lookup, not a fixed recipe yield.
        return GenericStack.wrapInItemStack(AuroraKeys.key(kind), Math.max(1, page.amount));
    }

    private static final class Category implements IRecipeCategory<Entry> {
        private final IDrawable icon, dragon, fire;
        private final SourcelinkScene scenes = new SourcelinkScene();

        private Category(IGuiHelper gui) {
            icon = gui.createDrawableItemStack(item(SourcelinkPage.AGRONOMIC.id));
            // Same PNG, source rectangle and 50-tick sweep as Ice and Fire's FireDragonForgeRecipeCategory.
            // The two furnace item slots start immediately after this 54-pixel viewport.
            var fireForge = ResourceLocation.fromNamespaceAndPath("iceandfire", "textures/gui/dragonforge_fire.png");
            dragon = gui.drawableBuilder(fireForge, 12, 23, 54, 38).setTextureSize(256, 256).build();
            fire = gui.createAnimatedDrawable(gui.drawableBuilder(fireForge, 0, 166, 126, 38)
                    .setTextureSize(256, 256).build(), 50, IDrawableAnimated.StartDirection.LEFT, false);
        }
        @Override public RecipeType<Entry> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable(LANG + "title"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return SourcelinkPage.WIDTH; }
        @Override public int getHeight() {
            var config = mezz.jei.common.Internal.getClientConfigs().getClientConfig();
            return SourcelinkPage.rowHeight(Minecraft.getInstance().getWindow().getGuiScaledHeight(),
                    config.searchBarPosition().get().isCentered(), config.maxRecipeGuiHeight().get());
        }
        @Override public ResourceLocation getRegistryName(Entry e) { return EOTPCore.id("sourcelink/" + e.page.key()); }

        @Override public void setRecipe(IRecipeLayoutBuilder b, Entry e, IFocusGroup focuses) {
            var page = e.page;
            int cy = getHeight()/2;
            var frame = CreateRecipeCategory.getRenderedSlot();
            // Global catalysts make U on one sourcelink find every page. Index each link individually.
            var link = b.addSlot(RecipeIngredientRole.CATALYST, SourcelinkPage.LINK_X - SourcelinkPage.LINK_SIZE/2,
                    cy - SourcelinkPage.LINK_SIZE/2)
                    .setCustomRenderer(VanillaTypes.ITEM_STACK, e.page == SourcelinkPage.CELEBRATION
                            ? LinkIcon.STAGED_LINK : LinkIcon.INSTANCE).addItemStack(e.link);
            if (e.page == SourcelinkPage.RADIATION)
                link.addRichTooltipCallback((view,tips) -> tips.add(Component.translatable(LANG+"radiation_rate", page.amount)));
            if (e.page == SourcelinkPage.CELEBRATION) {
                int offset = -CelebrationScene.DISTANCE;
                int radius = LinkIcon.SPREADER.getWidth()/2;
                b.addSlot(RecipeIngredientRole.CATALYST, Math.round(CelebrationScene.x(offset))-radius,
                                cy + Math.round(CelebrationScene.y(offset))-radius)
                        .setCustomRenderer(VanillaTypes.ITEM_STACK, LinkIcon.SPREADER)
                        .addItemStack(item(CelebrationScene.SPREADER));
            }
            if (page.role == SourcelinkPage.Role.LIQUID) {
                var fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(page.ids.getFirst()));
                if (fluid != Fluids.EMPTY) b.addInputSlot(18,cy-8).setBackground(frame,-1,-1)
                        .setFluidRenderer(100,false,16,16).addIngredient(NeoForgeTypes.FLUID_STACK,new FluidStack(fluid,100));
            } else if (!e.inputs.isEmpty()) {
                if (page.role == SourcelinkPage.Role.SCENE) {
                    b.addInvisibleIngredients(RecipeIngredientRole.CATALYST).addItemStacks(e.inputs);
                } else {
                    boolean equipment = page.role == SourcelinkPage.Role.TOWERS || page.role == SourcelinkPage.Role.BARREL
                            || page.role == SourcelinkPage.Role.FIREWORK;
                    var role = equipment ? RecipeIngredientRole.CATALYST : RecipeIngredientRole.INPUT;
                    var sample = b.addSlot(role, SourcelinkPage.INPUT_X, cy-8).setSlotName("sample");
                    sample.setBackground(frame,-1,-1).addItemStacks(e.inputs);
                    if (page.role == SourcelinkPage.Role.FIREWORK) {
                        sample.addRichTooltipCallback((view, tips) -> tips.add(
                                Component.translatable(LANG + "celebration", page.amount)));
                    } else if (page.role == SourcelinkPage.Role.BARREL) {
                        sample.addRichTooltipCallback((view, tips) -> tips.add(Component.translatable(
                                LANG + "fermentation", dev.eotp.core.compat.aurora.NearbyProduction.RADIUS, page.amount)));
                    }
                }
            }
            b.addOutputSlot(SourcelinkPage.OUTPUT_X,cy-8).setBackground(frame,-1,-1)
                    .setCustomRenderer(VanillaTypes.ITEM_STACK,SourceIcon.INSTANCE).addItemStack(output(page));
        }

        @Override public void draw(Entry e, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            int h = getHeight(), cy = h/2;
            AllGuiTextures.JEI_ARROW.render(g, 101, cy-5);
            if (e.page.carousel()) {
                // Show the required machine as a catalyst, with no consumed item.
                AllGuiTextures.JEI_ARROW.render(g, 25, cy-5);
                return;
            }
            if (e.page == SourcelinkPage.DRAGON) {
                drawFire(g, cy);
                return;
            }
            int time = (int)((net.minecraft.Util.getMillis()/50) % 14400);
            scenes.draw(g, e.page, time, h, slots);
        }

        @Override public void getTooltip(mezz.jei.api.gui.builder.ITooltipBuilder tips, Entry entry, IRecipeSlotsView slots, double x, double y) {
            if (entry.page == SourcelinkPage.RADIATION && x>=3 && x<64 && y>=0 && y<getHeight()) {
                tips.add(Component.translatable(LANG+"radiation", dev.eotp.core.compat.aurora.ChunkRadiation.MICRO_RAD));
                tips.add(Component.translatable(LANG+"radiation_chunk"));
                tips.add(Component.translatable(LANG+"radiation_meter"));
            }
        }

        private void drawFire(GuiGraphics g, int cy) {
            // Retain the animation's original speed and hold; clip only the forge's input slots and progress arrow.
            float scale = Math.min(1F, (cy-1) / 19F);
            var p = g.pose();
            p.pushPose();
            try {
                p.translate(64 - 54*scale, cy - 19*scale, 0);
                p.scale(scale, scale, 1);
                dragon.draw(g);
                g.enableScissor(0,0,54,38);
                try { fire.draw(g); } finally { g.disableScissor(); }
            } finally { p.popPose(); }
        }
    }

    // Staged slots retain JEI focus, tooltip and R/U handling without drawing a duplicate item.
    private record LinkIcon(int size, boolean staged) implements IIngredientRenderer<ItemStack> {
        static final LinkIcon INSTANCE = new LinkIcon(SourcelinkPage.LINK_SIZE, false);
        static final LinkIcon STAGED_LINK = new LinkIcon(SourcelinkPage.LINK_SIZE, true);
        static final LinkIcon SPREADER = new LinkIcon(CelebrationScene.SPREADER_SIZE, true);

        @Override public int getWidth() { return size; }
        @Override public int getHeight() { return size; }
        @Override public void render(GuiGraphics g, ItemStack stack) {
            if (staged && Minecraft.getInstance().level != null) return;
            g.pose().pushPose();
            try {
                g.pose().scale(getWidth()/16f, getHeight()/16f, 1);
                g.renderItem(stack, 0, 0);
            } finally { g.pose().popPose(); }
        }
        @SuppressWarnings("removal")
        @Override public List<Component> getTooltip(ItemStack stack, TooltipFlag flag) {
            return Screen.getTooltipFromItem(Minecraft.getInstance(), stack);
        }
    }
    enum SourceIcon implements IIngredientRenderer<ItemStack> {
        INSTANCE;
        @Override public void render(GuiGraphics g, ItemStack stack) {
            var key = GenericStack.unwrapItemStack(stack);
            if (key != null) AEKeyRendering.drawInGui(Minecraft.getInstance(), g, 0, 0, key.what());
        }
        @SuppressWarnings("removal")
        @Override public List<Component> getTooltip(ItemStack stack, TooltipFlag flag) {
            var key = GenericStack.unwrapItemStack(stack);
            if (key == null) return List.of();
            var name = key.what().getDisplayName();
            return key.amount() > 1 ? List.of(name, Component.literal(Long.toString(key.amount()))) : List.of(name);
        }
    }
}
