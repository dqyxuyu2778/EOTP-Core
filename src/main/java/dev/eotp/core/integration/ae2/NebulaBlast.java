package dev.eotp.core.integration.ae2;

import appeng.recipes.transform.TransformLogic;
import appeng.recipes.transform.TransformRecipe;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/** The single-result AE2 serializer stores Orion. This exact recipe delivers four distinct drops. */
public final class NebulaBlast {
    public static final ResourceLocation RECIPE_ID = ResourceLocation.parse("eotp_core:transform/nebula_fragments");
    private static final ResourceLocation INPUT = ResourceLocation.parse("eotp_core:nebula_fragment");
    private static final List<ResourceLocation> RESULTS = List.of(
            ResourceLocation.parse("kubejs:orion_nebula_fragment"),
            ResourceLocation.parse("kubejs:horsehead_nebula_fragment"),
            ResourceLocation.parse("kubejs:veil_nebula_fragment"),
            ResourceLocation.parse("kubejs:eagle_nebula_fragment"));
    // addFreshEntity fires synchronous callbacks. A callback must not re-enter this conversion.
    private static final Set<ItemEntity> ACTIVE = Collections.newSetFromMap(new IdentityHashMap<>());

    private NebulaBlast() {}

    /** Implemented on TransformLogic by the same required mixin that installs the hook. */
    public interface Hook {}

    public static boolean available() {
        return Hook.class.isAssignableFrom(TransformLogic.class)
                && BuiltInRegistries.ITEM.containsKey(INPUT) && !outputs().isEmpty();
    }

    public static List<ItemStack> outputs() {
        List<ItemStack> items = new ArrayList<>(RESULTS.size());
        for (var id : RESULTS) {
            var item = BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (item == null) return List.of();
            items.add(new ItemStack(item));
        }
        return List.copyOf(items);
    }

    /** Leave unrelated recipes, even a datapack replacement with different contents, untouched. */
    public static boolean matches(RecipeHolder<TransformRecipe> holder) {
        if (!RECIPE_ID.equals(holder.id())) return false;
        var recipe = holder.value();
        if (!recipe.circumstance.isExplosion() || recipe.ingredients.size() != 1
                || recipe.output.getCount() != 1 || !recipe.output.getComponentsPatch().isEmpty()
                || !RESULTS.getFirst().equals(BuiltInRegistries.ITEM.getKey(recipe.output.getItem()))) return false;
        var inputs = recipe.ingredients.getFirst().getItems();
        return inputs.length == 1 && INPUT.equals(BuiltInRegistries.ITEM.getKey(inputs[0].getItem()));
    }

    /** Called only after AE2 has matched the explosion and its one ingredient. */
    public static void convert(ItemEntity source) {
        if (!(source.level() instanceof ServerLevel world) || source.isRemoved()
                || !INPUT.equals(BuiltInRegistries.ITEM.getKey(source.getItem().getItem()))
                || !ACTIVE.add(source)) return;
        try {
            var outputs = outputs();
            if (outputs.isEmpty()) return;
            var drops = new ArrayList<ItemEntity>(outputs.size());
            var rng = world.getRandom();
            for (var output : outputs) {
                var drop = new ItemEntity(world, Math.floor(source.getX()) + 0.25 + rng.nextDouble() * 0.5,
                        Math.floor(source.getY()) + 0.25 + rng.nextDouble() * 0.5,
                        Math.floor(source.getZ()) + 0.25 + rng.nextDouble() * 0.5, output.copy());
                drop.setDeltaMovement(rng.nextDouble() * 0.25 - 0.125, rng.nextDouble() * 0.25 - 0.125,
                        rng.nextDouble() * 0.25 - 0.125);
                drops.add(drop);
            }
            var input = source.getItem();
            if (deliver(input, drops, world::addFreshEntity, drop -> !drop.isRemoved()
                    && ItemStack.matches(drop.getItem(), outputs.get(drops.indexOf(drop)))
                    && !source.isRemoved() && source.getItem() == input, ItemEntity::discard)) {
                if (input.isEmpty()) source.discard();
                else source.setItem(input.copy());
            }
        } finally {
            ACTIVE.remove(source);
        }
    }

    // Debit exactly once before any spawn. A veto, removal, or exception rolls the entire set back.
    static <T> boolean deliver(ItemStack input, List<T> drops, Predicate<T> spawn,
                              Predicate<T> intact, Consumer<T> discard) {
        if (input.isEmpty() || drops.size() != RESULTS.size()) return false;
        int original = input.getCount();
        input.shrink(1);
        boolean success = false;
        try {
            for (var drop : drops) if (!spawn.test(drop)) return false;
            for (var drop : drops) if (!intact.test(drop)) return false;
            success = input.getCount() == original - 1;
            return success;
        } finally {
            if (!success) {
                try {
                    for (var drop : drops) discard.accept(drop);
                } finally {
                    input.setCount(original);
                }
            }
        }
    }
}
