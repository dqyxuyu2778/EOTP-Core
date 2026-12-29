package dev.eotp.core.dimension.ecology;
import dev.eotp.core.dimension.ForkContent;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.BonemealEvent;

import java.util.Set;

final class PortBonemeal {
    private static final Set<String> SOILS = Set.of(
            "betterend/amber_moss", "betterend/cave_moss", "betterend/chorus_nylium",
            "betterend/crystal_moss", "betterend/end_moss", "betterend/end_mycelium",
            "betterend/jungle_moss", "betterend/mossy_dragon_bone", "betterend/mossy_obsidian",
            "betterend/pink_moss", "betterend/rutiscus", "betterend/sangnum", "betterend/shadow_grass",
            "betternether/ceiling_mushrooms", "betternether/jungle_grass", "betternether/mushroom_grass",
            "betternether/nether_mycelium", "betternether/netherrack_moss", "betternether/sepia_mushroom_grass",
            "betternether/swampland_grass");

    static void apply(BonemealEvent event) {
        var soil = BuiltInRegistries.BLOCK.getKey(event.getState().getBlock());
        String path = soil.getPath().replace("/basic/", "/");
        if (event.getState().is(Blocks.SOUL_SOIL) || event.getState().is(Blocks.SOUL_SAND)) {
            path = "betternether/soul_soil";
        } else if (!ForkContent.owns(soil) || !SOILS.contains(path)) {
            return;
        }

        var level = event.getLevel();
        var pos = event.getPos().above();
        if (!level.isEmptyBlock(pos)) return;
        String feature = path.replace("/", "/bonemeal_");
        if (path.equals("betterend/end_moss") || path.equals("betterend/rutiscus")) {
            var biome = level.getBiome(pos);
            String special = path.endsWith("end_moss") ? "glowing_grasslands" : "lantern_woods";
            boolean matches = biome.unwrapKey().map(key -> key.location().equals(ResourceLocation.parse("betterend:betterend/" + special))).orElse(false);
            feature += (matches ? "_" : "_not_") + special;
        }
        var configured = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .get(ForkContent.id( feature));
        if (configured == null) return;
        if (level instanceof ServerLevel server) {
            configured.place(server, server.getChunkSource().getGenerator(), server.random, pos);
            event.getStack().shrink(1);
        }
        event.setSuccessful(true);
    }
}
