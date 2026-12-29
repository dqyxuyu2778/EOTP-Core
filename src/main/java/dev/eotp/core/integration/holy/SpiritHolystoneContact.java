package dev.eotp.core.integration.holy;

import dev.eotp.core.integration.voidschool.FuriosoContent;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.crafting.RecipeHolder;
import snownee.lychee.RecipeTypes;
import snownee.lychee.recipes.EntityTickingRecipe;

final class SpiritHolystoneContact {
    private static final ResourceLocation RECIPE =
            ResourceLocation.fromNamespaceAndPath("kubejs", "trinity_spirit/transmute_holystone");

    private SpiritHolystoneContact() {}

    static void apply(ServerLevel level, BlockPos pos) {
        var contact = new PinkFeatherFlight(FuriosoContent.PINK_FEATHER.get(), level);
        process(level, pos, RECIPE, contact);
    }

    static void applyMaterial(ServerLevel level, BlockPos pos) {
        var contact = new MaterialSlash(FuriosoContent.MATERIAL_SLASH.get(), level);
        process(level, pos, MATERIAL_RECIPE, contact);
    }

    private static final ResourceLocation MATERIAL_RECIPE =
            ResourceLocation.fromNamespaceAndPath("kubejs", "trinity_material/transmute_holystone");

    private static final ResourceLocation SOUL_RECIPE =
            ResourceLocation.fromNamespaceAndPath("kubejs", "trinity_soul/transmute_holystone");

    static void applySoul(ServerLevel level, BlockPos pos) {
        var contact = new SoulOrb(FuriosoContent.SOUL_ORB.get(), level);
        process(level, pos, SOUL_RECIPE, contact);
    }

    private static void process(ServerLevel level, BlockPos pos, ResourceLocation id, net.minecraft.world.entity.Entity contact) {
        var holder = level.getRecipeManager().byKey(id).orElse(null);
        if (holder == null || !(holder.value() instanceof EntityTickingRecipe recipe)) return;
        if (recipe.predicate().entityType().filter(type -> !type.matches(contact.getType())).isPresent()) return;
        contact.setPos(Vec3.atCenterOf(pos));
        contact.addTag("eotp_core.trinity_block_contact");
        RecipeTypes.ENTITY_TICKING.process(contact, List.of(new RecipeHolder<>(holder.id(), recipe)));
    }
}
