package dev.eotp.core.integration.crystals;

import dev.eotp.core.EOTPCore;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;

/** Decode registry names written by the old catalog without creating extra items or blocks. */
final class CrystalRegistryAliases {
    private CrystalRegistryAliases() {}

    static void add(CrystalCatalog catalog) {
        for (String id : catalog.mothers().keySet()) {
            aliasMother(id, EOTPCore.id(CrystalTypes.mother(id)));
        }
        if (ModList.get().isLoaded("ae2")) {
            for (String grade : List.of("flawless","flawed","chipped","damaged")) {
                aliasMother("certus_quartz_" + grade, ResourceLocation.fromNamespaceAndPath("ae2",grade + "_budding_quartz"));
            }
        }
        for (String id : List.of("amethyst","certus_quartz","dravite","olivine","thioquartz","prismarine","citrine","moonstone","onyx","topaz")) {
            var type=catalog.crystals().get(id);
            if (type!=null && type.item()!=null) {
                EOTPCore.ITEMS.addAlias(EOTPCore.id(CrystalTypes.shard(id)), ResourceLocation.parse(type.item()));
            }
        }
    }

    private static void aliasMother(String id, ResourceLocation to) {
        var from=EOTPCore.id("crystal_mother/" + id);
        EOTPCore.BLOCKS.addAlias(from,to);
        EOTPCore.ITEMS.addAlias(from,to);
    }
}
