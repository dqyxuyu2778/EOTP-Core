package dev.eotp.core.integration.creeponia;

import dev.eotp.core.EOTPCore;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.advancements.critereon.LocationPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import snownee.lychee.RecipeTypes;
import snownee.lychee.action.PlaceBlock;
import snownee.lychee.recipes.EntityTickingRecipe;
import snownee.lychee.util.predicates.BlockPredicateExtensions;

/** One collision, one unspawned contact, the same Lychee entry point as Trinity's stone contacts. */
final class AnnihilationMother {
    private static final int RADIUS = 16;
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID, "hole_annihilation/fluix");
    private static final ResourceLocation INPUT = ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID, "budding_fluix");
    private static final ResourceLocation OUTPUT = ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID, "budding_annihilation");

    private final ServerLevel level;
    private final Vec3 center;
    private final List<RecipeHolder<EntityTickingRecipe>> rules;
    @Nullable private Contact contact;

    private AnnihilationMother(ServerLevel level, Vec3 center, EntityTickingRecipe recipe) {
        this.level = level;
        this.center = center;
        this.rules = List.of(new RecipeHolder<>(ID, recipe));
    }

    static void convert(ServerLevel level, Vec3 center) {
        // Resolve the live recipe once. Only this in-place action may run for the contact.
        var holder = level.getRecipeManager().byKey(ID).orElse(null);
        if (holder == null || !(holder.value() instanceof EntityTickingRecipe recipe)
                || recipe.ghost() || recipe.interval() != 1 || !recipe.conditions().conditions().isEmpty()
                || recipe.predicate().entityType().filter(t -> t.matches(EntityType.MARKER)).isEmpty()
                || recipe.postActions().size() != 1 || !(recipe.postActions().getFirst() instanceof PlaceBlock place)
                || !place.offset().equals(BlockPos.ZERO) || !place.conditions().conditions().isEmpty()) return;
        var target = recipe.predicate().location().located().flatMap(LocationPredicate::block).orElse(null);
        Block input = single(target, INPUT), output = single(place.block(), OUTPUT);
        // Native PlaceBlock interprets an unresolved output as air (destroy).
        if (input == null || output == null || !BlockPredicateExtensions.anyBlockState(place.block()).is(output)) return;

        var impact = new AnnihilationMother(level, center, recipe);
        // ChunkAccess.findBlocks gates on the section palette before visiting any positions.
        ChunkPos.rangeClosed(new ChunkPos(BlockPos.containing(center)), (RADIUS + 15) >> 4).forEach(pos -> {
            var chunk = level.getChunkSource().getChunkNow(pos.x, pos.z);
            if (chunk != null) chunk.findBlocks(state -> state.is(input), impact::touch);
        });
    }

    private void touch(BlockPos pos, BlockState state) {
        // Native PlaceBlock uses setBlockAndUpdate and notifies the immediately adjacent blocks.
        if (pos.distToCenterSqr(center) > RADIUS * RADIUS || !level.isAreaLoaded(pos, 1)) return;
        if (contact == null) contact = new Contact(level);
        contact.setPos(Vec3.atCenterOf(pos));
        RecipeTypes.ENTITY_TICKING.process(contact, rules);
    }

    @Nullable
    private static Block single(@Nullable BlockPredicate predicate, ResourceLocation id) {
        if (predicate == null || predicate.nbt().isPresent() || predicate.properties().isPresent()) return null;
        var blocks = predicate.blocks().orElse(null);
        if (blocks == null || blocks.size() != 1) return null;
        var block = blocks.get(0).value();
        return id.equals(BuiltInRegistries.BLOCK.getKey(block)) ? block : null;
    }

    // Never added to the world. Vanilla Marker only preserves its nested data tag, so an
    // ordinary marker cannot acquire this top-level NBT predicate via Tags or /data merge.
    private static final class Contact extends Marker {
        Contact(ServerLevel level) { super(EntityType.MARKER, level); }

        @Override protected void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putString("EotpHoleContact", ID.toString());
        }
    }
}
