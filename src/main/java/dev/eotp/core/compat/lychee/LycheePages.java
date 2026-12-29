package dev.eotp.core.compat.lychee;

import dev.eotp.core.engraving.CircuitScene;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector2f;
import snownee.lychee.RecipeTypes;
import snownee.lychee.action.DropItem;
import snownee.lychee.action.PlaceBlock;
import snownee.lychee.compat.recipeviewer.category.RvCategory;
import snownee.lychee.compat.recipeviewer.category.RvCategoryInstanceImpl;
import snownee.lychee.compat.recipeviewer.category.RvCategoryInstanceProviders;
import snownee.lychee.compat.recipeviewer.category.RvCategoryLayoutBuilder;
import snownee.lychee.compat.recipeviewer.category.RvCategoryWidgetBuilder;
import snownee.lychee.compat.recipeviewer.jei.category.JeiRvHelper;
import snownee.lychee.util.context.LycheeContext;
import snownee.lychee.util.predicates.BlockPredicateExtensions;
import snownee.lychee.util.recipe.BlockKeyableRecipe;
import snownee.lychee.util.recipe.ILycheeRecipe;
import snownee.lychee.util.recipe.LycheeRecipeType;

import java.util.List;

/** One Lychee recipe, one normal JEI adapter. No second JEI plugin or mirrored recipe registry. */
final class LycheePages {
    private LycheePages() {}

    static void install() {
        attach(RecipeTypes.BLOCK_INTERACTING);
        attach(RecipeTypes.BLOCK_EXPLODING);
        attach(RecipeTypes.ITEM_INSIDE);
    }

    private static <R extends ILycheeRecipe<LycheeContext>> void attach(LycheeRecipeType<R> recipeType) {
        var original = RvCategoryInstanceProviders.<R>get(recipeType.categoryId);
        if (original == null) return;
        RvCategoryInstanceProviders.register(recipeType, (type, id, helper) -> {
            var instance = original.get(type, helper).apply(id);
            if (!(helper instanceof JeiRvHelper) || !handled(id) || instance.getClass() != RvCategoryInstanceImpl.class)
                return instance;
            return new RvCategoryInstanceImpl<R>(new Layout<>(type), id, helper) {
                @Override
                public void addRecipe(RecipeHolder<R> holder) {
                    if (!id.getPath().endsWith("/eotp_core/magic_conversion")) {
                        recipes().add(holder);
                        return;
                    }
                    // Keep the three school variants together even when the data-pack order changes.
                    int at = recipes().size();
                    int rank = magicOrder(holder.id());
                    while (at > 0 && magicOrder(recipes().get(at - 1).id()) > rank) --at;
                    recipes().add(at, holder);
                }

                @Override
                public void configureDecorations(RvCategoryWidgetBuilder<R> builder, RecipeHolder<R> holder) {
                    var page = resolve(holder);
                    if (page == null || !builder.renderDefault()) {
                        super.configureDecorations(builder, holder);
                        return;
                    }
                    page.addWidgets(builder, holder);
                }
            };
        });
    }

    private static int magicOrder(ResourceLocation id) {
        return switch (id.toString()) {
            case "kubejs:trinity_material/transmute_holystone_display" -> 0;
            case "kubejs:trinity_spirit/transmute_holystone_display" -> 1;
            case "kubejs:trinity_soul/transmute_holystone_display" -> 2;
            case "eotp_core:lychee_pages/nebula_flare_display" -> 3;
            default -> 4;
        };
    }

    private static boolean handled(ResourceLocation id) {
        return id.getNamespace().equals("lychee") && switch (id.getPath()) {
            case "block_interacting/eotp_core/circuit_assembly", "block_interacting/eotp_core/magic_conversion",
                 "block_exploding/eotp_core/explosion_conversion", "block_interacting/eotp_core/hammer_conversion",
                 "item_inside/minecraft/default", "block_interacting/minecraft/default" -> true;
            default -> false;
        };
    }

    private static final class Layout<R extends ILycheeRecipe<LycheeContext>> extends RvCategory<R> {
        private final RvCategory<R> original;

        private Layout(RvCategory<R> original) {
            this.original = original;
            id = original.id;
            width = 170;
            height = 76;
            conditions = original.conditions;
            decorations = original.decorations;
            iconProvider = original.iconProvider;
            workstationProvider = original.workstationProvider;
        }

        @Override
        public void configureLayout(RvCategoryLayoutBuilder<R> builder, RecipeHolder<R> holder) {
            var page = resolve(holder);
            if (page == null || !builder.renderDefault()) {
                original.configureLayout(builder, holder);
                return;
            }
            R value = holder.value();
            if (!page.explosion()) builder.ingredientGroup(value, new Vector2f(20, page.inputY()));
            builder.actionGroup(value, new Vector2f(page.kind().equals("aurora") ? 149 : 151, 38));
        }
    }

    private static ConversionCard resolve(RecipeHolder<? extends ILycheeRecipe<LycheeContext>> holder) {
        if (!(holder.value() instanceof BlockKeyableRecipe recipe)) return null;
        String kind = switch (holder.id().toString()) {
            case "kubejs:trinity_material/transmute_holystone_display" -> "material";
            case "kubejs:trinity_spirit/transmute_holystone_display" -> "spirit";
            case "kubejs:trinity_soul/transmute_holystone_display" -> "soul";
            case "eotp_core:lychee_pages/nebula_flare_display" -> "nebula";
            case "eotp_core:gem_tnt/andesite", "eotp_core:gem_tnt/granite",
                 "eotp_core:gem_tnt/diorite" -> "gem";
            case "eotp_core:hole_annihilation/fluix_display" -> "annihilation";
            case "kubejs:hammer/aseterite_fragment", "kubejs:hammer/soul_holystone_fragment",
                 "kubejs:hammer/spirit_holystone_fragment", "kubejs:hammer/material_holystone_fragment" -> "hammer";
            case "kubejs:polar/aurora_mother" -> "aurora";
            case "eotp_core:capture/sun_spirit_fireball_display" -> "capture";
            case "kubejs:aether_mining/dissolve_display", "kubejs:aether_coke_oven/mix_fuel",
                 "kubejs:soaking/aseterite_fire_clay_display", "kubejs:gem_fabricator/slurry" -> "immersed";
            default -> "eotp_core:circuit_assembly".equals(recipe.group()) ? "circuit" : null;
        };
        if (kind == null) return null;
        List<BlockState> states = BlockPredicateExtensions.getShowcaseBlockStates(recipe.blockPredicate());
        if (states.isEmpty()) return null;
        if (states.size() > 1 && states.stream().anyMatch(s -> !s.is(states.getFirst().getBlock()))) return null;
        BlockState target = states.getFirst();
        if (kind.equals("circuit") && !CircuitScene.supports(BuiltInRegistries.BLOCK.getKey(target.getBlock())))
            return null;
        BlockState replacement = null;
        ItemStack result = ItemStack.EMPTY;
        for (var action : recipe.postActions()) {
            if (action instanceof PlaceBlock place) {
                var variants = BlockPredicateExtensions.getShowcaseBlockStates(place.block());
                if (!variants.isEmpty()) replacement = variants.getFirst();
            } else if (action instanceof DropItem drop) {
                result = drop.itemStack();
            }
        }
        if (result.isEmpty() && (replacement == null || replacement.isAir())) return null;
        if (replacement == null && switch (kind) {
            case "material", "spirit", "soul", "nebula", "gem", "annihilation", "aurora" -> true;
            default -> false;
        }) return null;
        return new ConversionCard(kind, recipe, target, replacement, result);
    }
}
