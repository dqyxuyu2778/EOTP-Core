package dev.eotp.core.integration.crystals;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;

/** One ordered list per possible parent. Never cache a world, a position or a random result. */
final class InfusionIndex {
    private static final Direction[] FACES = Direction.values();
    private static volatile InfusionIndex current;

    private final WeakReference<Collection<?>> revision;
    private final Map<Block, List<Route>> parents = new IdentityHashMap<>();

    private final Map<Block, List<DepthGrowthRecipe>> growth = new IdentityHashMap<>();

    record Route(Block partner, Block cluster, double chance) {}

    private InfusionIndex(RecipeManager manager, Collection<?> snapshot) {
        revision = new WeakReference<>(snapshot);
        for (var holder : manager.getAllRecipesFor(InfusionRecipe.TYPE.get())) {
            var recipe = holder.value();
            add(recipe.first(), recipe.second(), recipe);
            if (recipe.first() != recipe.second()) add(recipe.second(), recipe.first(), recipe);
        }
        parents.replaceAll((parent, routes) -> List.copyOf(routes));
        for (var holder : manager.getAllRecipesFor(DepthGrowthRecipe.TYPE.get())) {
            var rule = holder.value();
            growth.computeIfAbsent(rule.mother(), ignored -> new ArrayList<>()).add(rule);
        }
        growth.replaceAll((parent, rules) -> List.copyOf(rules));
    }

    private void add(Block mother, Block partner, InfusionRecipe recipe) {
        parents.computeIfAbsent(mother, ignored -> new ArrayList<>())
                .add(new Route(partner, recipe.cluster(), recipe.chance()));
    }

    private static InfusionIndex index(RecipeManager manager) {
        // 1.21.1 and KubeJS replace the recipe map (and its values view) on reload,
        // even when they reuse the manager. Do not keep the rest of the pack alive.
        var snapshot = manager.getRecipes();
        var index = current;
        if (index == null || !index.revision.refersTo(snapshot)) {
            index = new InfusionIndex(manager, snapshot);
            current = index;
        }
        return index;
    }

    static List<Route> routes(RecipeManager manager, Block mother) {
        return index(manager).parents.getOrDefault(mother, List.of());
    }

    static List<DepthGrowthRecipe> growth(RecipeManager manager, Block mother) {
        return index(manager).growth.getOrDefault(mother, List.of());
    }

    static Block choose(List<Route> routes, BlockPos origin, BlockPos target, Block fallback,
                        RandomSource random, Function<BlockPos, Block> read) {
        if (routes.isEmpty()) return fallback;
        var cursor = new BlockPos.MutableBlockPos();
        if (routes.size() == 1) {
            var route = routes.getFirst();
            for (Direction face : FACES) {
                cursor.setWithOffset(target, face);
                if (!cursor.equals(origin) && read.apply(cursor) == route.partner()) {
                    return random.nextDouble() < route.chance() ? route.cluster() : fallback;
                }
            }
            return fallback;
        }

        // Read each position once. Match recipes in their original order, one vote per
        // recipe even when several positions contain the same partner.
        var neighbors = new ArrayList<Block>(FACES.length - 1);
        for (Direction face : FACES) {
            cursor.setWithOffset(target, face);
            if (cursor.equals(origin)) continue;
            Block neighbor = read.apply(cursor);
            if (neighbor instanceof CrystalTypes.MotherBlock) neighbors.add(neighbor);
        }
        if (neighbors.isEmpty()) return fallback;
        Route selected = null;
        int count = 0;
        for (Route route : routes) {
            if (neighbors.contains(route.partner()) && (++count == 1 || random.nextInt(count) == 0)) {
                selected = route;
            }
        }
        return selected != null && random.nextDouble() < selected.chance() ? selected.cluster() : fallback;
    }
}
