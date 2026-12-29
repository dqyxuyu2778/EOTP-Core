package dev.eotp.core.compat.essentiaarray;

import appeng.api.stacks.AEKey;
import com.appliedastralsorcery.lumen.LumenKey;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.emberae.EmberKey;
import hellfirepvp.astralsorcery.common.lib.RegistriesAS;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import thaumicenergistics_ce.integration.ae2.AEssentiaKey;

/** Existing aspect IDs stay readable in older port NBT. New families have a typed ID. */
final class ArcaneResource {
    private static final String PREFIX = "arcane_key/";
    static ResourceLocation encode(AEKey key) {
        String family;
        if (key instanceof AEssentiaKey) {
            if (!typed(key.getId())) return key.getId();
            family = "essentia";
        } else if (key instanceof LumenKey) family = "lumen";
        else if (key instanceof EmberKey) family = "ember";
        else if (ModList.get().isLoaded("arseng") && key instanceof gripe._90.arseng.me.key.SourceKey) family = "source";
        else return null;
        var id = key.getId();
        return EOTPCore.id(PREFIX + family + "/" + id.getNamespace() + "/" + id.getPath());
    }
    static boolean typed(ResourceLocation id) {
        return id.getNamespace().equals(EOTPCore.MOD_ID) && id.getPath().startsWith(PREFIX);
    }
    static AEKey decode(ResourceLocation id) {
        if (!typed(id)) return AEssentiaKey.of(id);
        var parts = id.getPath().substring(PREFIX.length()).split("/", 3);
        if (parts.length != 3) return null;
        var resource = ResourceLocation.tryBuild(parts[1], parts[2]);
        if (resource == null) return null;
        return switch (parts[0]) {
            case "essentia" -> AEssentiaKey.of(resource);
            case "ember" -> ModList.get().isLoaded("embers") ? EmberKey.INSTANCE : null;
            case "source" -> ModList.get().isLoaded("arseng") ? dev.eotp.core.compat.aurora.AuroraKeys.byId(resource) : null;
            case "lumen" -> RegistriesAS.REGISTRY_LUMEN.containsKey(resource) ? LumenKey.of(RegistriesAS.REGISTRY_LUMEN.get(resource)) : null;
            default -> null;
        };
    }
}
