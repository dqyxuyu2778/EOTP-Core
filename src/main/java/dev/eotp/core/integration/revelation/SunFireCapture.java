package dev.eotp.core.integration.revelation;

import com.aetherteam.aether.entity.monster.dungeon.boss.SunSpirit;
import com.aetherteam.aether.entity.projectile.crystal.FireCrystal;
import com.hollingsworth.arsnouveau.common.items.MobJarItem;
import com.hollingsworth.arsnouveau.common.items.data.MobJarData;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import dev.eotp.core.EOTPCore;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import snownee.lychee.recipes.EntityTickingRecipe;

/** Lychee has a block click trigger and entity predicates, but no entity click trigger. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID)
public final class SunFireCapture {
    private static final String CLICK = "eotp_core.mob_jar_contact";
    private static final String CAPTURE = "eotp_core.jar_capture";
    private SunFireCapture() {}

    @SubscribeEvent
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof FireCrystal fire) || !(fire.getOwner() instanceof SunSpirit)
                || !fire.isAlive()) return;
        var empty = event.getItemStack();
        if (!(empty.getItem() instanceof MobJarItem)) return;
        var component = DataComponentRegistry.MOB_JAR.get();
        var contents = empty.get(component);
        if (contents != null && contents.entityTag().filter(tag -> !tag.isEmpty()).isPresent()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var id = EOTPCore.id("capture/sun_spirit_fireball");
        var holder = level.getRecipeManager().byKey(id).orElse(null);
        if (holder == null || !(holder.value() instanceof EntityTickingRecipe recipe)) return;
        // Dispatch the installed Lychee recipe at the exact click, before the projectile's next movement.
        fire.addTag(CLICK);
        boolean accepted;
        try {
            recipe.getType().process(fire, List.of(new RecipeHolder<>(id, recipe)));
        } finally {
            fire.removeTag(CLICK);
            accepted = fire.removeTag(CAPTURE);
        }
        if (!accepted) return;
        var entityTag = fire.saveWithoutId(new CompoundTag());
        entityTag.putString("id", net.minecraft.world.entity.EntityType.getKey(fire.getType()).toString());
        var filled = empty.copyWithCount(1);
        filled.set(component, new MobJarData(Optional.of(entityTag), Optional.empty()));
        var player = event.getEntity();
        player.setItemInHand(event.getHand(), ItemUtils.createFilledResult(empty, player, filled));
        fire.discard();
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }
}
