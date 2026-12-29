package dev.eotp.core.compat.aurora;

import com.github.ysbbbbbb.kaleidoscopetavern.blockentity.brew.BarrelBlockEntity;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.recipe.BarrelRecipe;
import com.github.ysbbbbbb.kaleidoscopetavern.crafting.serializer.BarrelRecipeSerializer;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.fml.ModList;

/** The barrel's sole block entity sits in the middle of its bottom layer. */
final class FermentingBarrels {
    private static final boolean PRESENT = ModList.get().isLoaded("kaleidoscope_tavern");

    static boolean runningNear(ServerLevel level, BlockPos origin) {
        return PRESENT && NearbyProduction.any(level, origin, Tavern::active);
    }

    private static final class Tavern {
        // Barrel recipes also include soft drinks. Add-on wines need no registration here.
        private static final TagKey<Item> EXCLUDED = TagKey.create(Registries.ITEM,
                EOTPCore.id("fermentation_sourcelink_exclusions"));

        static boolean active(BlockEntity entity) {
            if (!(entity instanceof BarrelBlockEntity barrel) || barrel.isOpen()
                    || !barrel.isBrewing() || barrel.isMaxBrewLevel()) return false;
            // A recipe is selected once, then ingredients are cleared. The countdown
            // passes through zero between grades, and isBrewing alone stays true at max.
            var id = barrel.getRecipeId();
            if (id == null || BarrelRecipeSerializer.EMPTY_RECIPE_ID.equals(id)) return false;
            var output = barrel.getOutput().getStackInSlot(0);
            if (output.isEmpty() || output.is(EXCLUDED)) return false;
            var level = barrel.getLevel();
            if (level == null) return false;
            var recipe = level.getRecipeManager().byKey(id).orElse(null);
            return recipe != null && recipe.value() instanceof BarrelRecipe;
        }
    }

    private FermentingBarrels() {}
}
