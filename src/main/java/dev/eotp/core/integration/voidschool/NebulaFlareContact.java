package dev.eotp.core.integration.voidschool;

import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import snownee.lychee.RecipeTypes;
import snownee.lychee.action.CustomAction;
import snownee.lychee.recipes.EntityTickingRecipe;
import snownee.lychee.util.CommonProxy;
import snownee.lychee.util.context.LycheeContextKey;

/** Lychee 6.7.3 has no projectile-hit trigger. Dispatch its entity recipe at the resolved hit cell. */
final class NebulaFlareContact {
    private static final ResourceLocation RULE = ResourceLocation.parse("eotp_core:nebula_flare/transmute_grimstone");
    private static final String ACTION = "eotp_core:nebula_flare_place";
    private NebulaFlareContact() {}

    static void register() {
        // Native PlaceBlock notifies neighbours before the caster's place event can veto the change.
        CommonProxy.registerCustomActionListener((id, action, recipe) -> {
            if (!ACTION.equals(id) || !(recipe instanceof EntityTickingRecipe)) return false;
            var block = action.data().get("block");
            if (block == null || !block.isJsonPrimitive()) return false;
            var output = ResourceLocation.tryParse(block.getAsString());
            if (!NebulaFlareConversion.OUTPUT.equals(output)) return false;
            action.applyFunc = (owner, context, times) -> {
                if (times != 1 || !RULE.equals(context.getOrNull(LycheeContextKey.RECIPE_ID))) return;
                var entity = context.get(LycheeContextKey.LOOT_PARAMS).getOrNull(LootContextParams.THIS_ENTITY);
                if (entity instanceof Contact contact) contact.place(output);
            };
            return true;
        });
    }

    static boolean process(ServerLevel level, BlockPos pos, Predicate<ResourceLocation> place) {
        var holder = level.getRecipeManager().byKey(RULE).orElse(null);
        // process() omits the type predicate because the normal tick cache already groups by entity type.
        if (holder == null || !(holder.value() instanceof EntityTickingRecipe recipe)
                || recipe.ghost() || recipe.interval() != 1
                || recipe.predicate().entityType().filter(type -> type.matches(EntityType.MARKER)).isEmpty()
                || recipe.postActions().size() != 1 || !(recipe.postActions().getFirst() instanceof CustomAction action)
                || !ACTION.equals(action.id()) || action.repeatable() || action.allowClientRun()) return false;
        var contact = new Contact(level, pos, place);
        try {
            RecipeTypes.ENTITY_TICKING.process(contact, List.of(new RecipeHolder<>(RULE, recipe)));
            return contact.placed;
        } finally {
            contact.pending = null;
        }
    }

    // Never added to the world. Only this synchronous contact holds the original player's guarded write.
    private static final class Contact extends Marker {
        private Predicate<ResourceLocation> pending;
        private boolean placed;

        Contact(ServerLevel level, BlockPos pos, Predicate<ResourceLocation> place) {
            super(EntityType.MARKER, level);
            setPos(Vec3.atCenterOf(pos));
            pending = place;
        }

        void place(ResourceLocation block) {
            var write = pending;
            if (write == null) return;
            pending = null;
            placed = write.test(block);
        }

        @Override protected void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putString("EotpNebulaFlareContact", RULE.toString());
        }
    }
}
