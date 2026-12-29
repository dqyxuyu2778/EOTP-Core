package dev.eotp.core.integration.solarjar;

import com.aetherteam.aether.entity.projectile.crystal.FireCrystal;
import com.hollingsworth.arsnouveau.api.mob_jar.JarBehavior;
import com.hollingsworth.arsnouveau.api.registry.JarBehaviorRegistry;
import com.hollingsworth.arsnouveau.common.block.tile.MobJarTile;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import com.aetherteam.aether.entity.AetherEntityTypes;

final class SolarJarBehavior extends JarBehavior<FireCrystal> {
    private static final String PROGRESS = "eotp_solar_conversion";
    static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> JarBehaviorRegistry.register(AetherEntityTypes.FIRE_CRYSTAL.get(), new SolarJarBehavior()));
    }

    @Override public void tick(MobJarTile jar) {
        if (!(jar.getLevel() instanceof ServerLevel level)) return;
        var recipes = level.getRecipeManager().getAllRecipesFor(SolarJarRecipe.TYPE.get());
        var data = jar.getPersistentData();
        var progress = data.getCompound(PROGRESS);
        // Ars restores this UUID from the contained entity. A newly captured fireball starts fresh.
        var owner = jar.getEntity().getUUID();
        if (!progress.hasUUID("fire") || !owner.equals(progress.getUUID("fire"))) {
            progress = new CompoundTag();
            progress.putUUID("fire", owner);
        }
        boolean changed = false;
        for (int i = 0; i < 9; i++) {
            if (i == 4) continue;
            BlockPos pos = jar.getBlockPos().offset(i % 3 - 1, 0, i / 3 - 1);
            if (!level.hasChunkAt(pos)) continue;
            var state = level.getBlockState(pos);
            RecipeHolder<SolarJarRecipe> selected = null;
            for (var candidate : recipes) {
                if (state.is(candidate.value().input())) { selected = candidate; break; }
            }
            String slot = Integer.toString(i);
            if (selected == null) {
                if (progress.contains(slot)) { progress.remove(slot); changed = true; }
                continue;
            }
            var timer = progress.getCompound(slot);
            String id = selected.id().toString();
            int elapsed = id.equals(timer.getString("recipe")) ? timer.getInt("ticks") + 1 : 1;
            if (elapsed >= selected.value().duration()) {
                level.setBlockAndUpdate(pos, selected.value().result().defaultBlockState());
                progress.remove(slot);
            } else {
                timer.putString("recipe", id);
                timer.putInt("ticks", elapsed);
                progress.put(slot, timer);
            }
            changed = true;
        }
        if (changed) {
            data.put(PROGRESS, progress);
            jar.setChanged();
        }
    }
}
