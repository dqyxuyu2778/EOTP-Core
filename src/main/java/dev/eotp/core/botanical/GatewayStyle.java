package dev.eotp.core.botanical;

import java.util.List;
import net.minecraft.resources.ResourceLocation;

/** Optional bespoke skins and legacy pool names. Other reusable frames are discovered from recipes. */
public record GatewayStyle(String name, ResourceLocation plain, ResourceLocation glimmering, int ink) {
    public static final List<GatewayStyle> STYLES = List.of(
            new GatewayStyle("crataegium", AlfheimFrame.CRATAEGIUM_BLOCK, AlfheimFrame.CRATAEGIUM_BLOCK, 0x83162C),
            new GatewayStyle("blazing_starcore", AlfheimFrame.SOLAR_BLOCK, AlfheimFrame.SOLAR_BLOCK, 0x763100),
            new GatewayStyle("steel", ResourceLocation.parse("immersiveengineering:storage_steel"),
                    ResourceLocation.parse("alltheores:invar_block"), 0x334F64),
            new GatewayStyle("terraria", ResourceLocation.parse("kubejs:hallowed_block"),
                    ResourceLocation.parse("botania:terrasteel_block"), 0x266A29));

    public ResourceLocation pool() { return ResourceLocation.fromNamespaceAndPath("kubejs","elven_gateway_" + name); }

    public static GatewayStyle find(ResourceLocation plain, ResourceLocation glimmering) {
        for (var style : STYLES)
            if (style.plain.equals(plain) && style.glimmering.equals(glimmering)) return style;
        return null;
    }

    public static GatewayStyle veneer(ResourceLocation plain) {
        for (var style : STYLES) if (style.plain.equals(plain)) return style;
        return null;
    }
}
