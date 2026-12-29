package dev.eotp.core.processing.scripted;
import com.direwolf20.justdirethings.common.blockentities.basebe.GooBlockBE_Base;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
/** Native side timers, feeding, conversion, NBT, death chance and sync remain in JDT. */
public final class ScriptedGooEntity extends GooBlockBE_Base {
    public final GooDefinition definition;
    private long cacheEpoch = ProcessingRegistry.recipeEpoch();
    public ScriptedGooEntity(GooDefinition d, BlockPos pos, BlockState state) { super(d.entityType, pos, state); definition = d; }
    @Override public int getTier() { return definition.tier; }
    @Override public int counterReducer() { return definition.counterReducer; }
    private void refreshRecipes() {
        if (cacheEpoch == ProcessingRegistry.recipeEpoch()) return;
        cacheEpoch = ProcessingRegistry.recipeEpoch(); outputCache.clear(); durationCache.clear();
        // Restart only this scripted goo's in-progress sides after a successful recipe reload.
        for (var side : Direction.values()) { updateSideCounter(side, -1); sidedDurations.put(side, -1); }
        markDirtyClient();
    }
    @Override public void tickServer() { refreshRecipes(); super.tickServer(); }
    @Override public BlockState findOutput(BlockState input) { refreshRecipes(); return super.findOutput(input); }
    @Override public int findDuration(BlockState input) { refreshRecipes(); return super.findDuration(input); }
    @Override public void populateCaches(BlockState input) {
        BlockState output = Blocks.AIR.defaultBlockState(); int duration = -1;
        if (level != null) for (var holder : level.getRecipeManager().getAllRecipesFor(definition.recipeType)) {
            var recipe = holder.value(); if (recipe.matches(this, input)) { output = recipe.getOutput(); duration = recipe.getCraftingDuration(); break; }
        }
        outputCache.put(input, output); durationCache.put(input, duration);
    }
}
