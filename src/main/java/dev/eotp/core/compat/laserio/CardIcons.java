package dev.eotp.core.compat.laserio;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.client.render.aspect.AspectTagRenderer;
import dev.eotp.core.compat.aurora.SpecialSource;
import dev.eotp.core.compat.laserio.LaserEndpoints.Family;
import hellfirepvp.astralsorcery.client.ClientProxy;
import hellfirepvp.astralsorcery.client.lib.TexturesAS;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

final class CardIcons {
    private static final ResourceLocation MANA = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");

    static void draw(Family type, ResourceLocation id, GuiGraphics g, int x, int y) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        switch (type) {
            case SOURCE -> {
                var kind = SpecialSource.byId(id);
                var icon = kind == null ? MANA : kind.icon();
                g.blit(x, y, 0, 16, 16, mc.getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(icon));
            }
            case ESSENTIA -> Aspects.draw(mc, id, g, x, y);
            case LUMEN -> Lumina.draw(mc, id, g, x, y);
        }
    }

    static Component name(Family type, ResourceLocation key) {
        return switch (type) {
            case SOURCE -> {
                var kind = SpecialSource.byId(key);
                yield Component.translatable(kind == null ? "gui.eotp_core.source.ordinary" : kind.translationKey());
            }
            case ESSENTIA -> Component.translatableWithFallback(key.toLanguageKey("aspect"), Component.translatableWithFallback("aspect.thaumaturge." + key.getPath(), key.toString()).getString());
            case LUMEN -> Lumina.name(key);
        };
    }

    private static final class Aspects {
        static void draw(Minecraft mc, ResourceLocation id, GuiGraphics g, int x, int y) {
            mc.level.registryAccess().lookup(IAspect.REGISTRY_KEY)
                .flatMap(r -> r.get(ResourceKey.create(IAspect.REGISTRY_KEY, id)))
                .ifPresent(aspect -> AspectTagRenderer.render(g, x, y, aspect));
        }
    }

    private static final class Lumina {
        static Component name(ResourceLocation key) {
            var lumen = LaserEndpoints.Lumina.lumen(key);
            return lumen == null ? Component.literal(key.toString()) : lumen.getHoverName();
        }

        static void draw(Minecraft mc, ResourceLocation id, GuiGraphics g, int x, int y) {
            var lumen = LaserEndpoints.Lumina.lumen(id);
            if (lumen == null) return;
            var sprite = mc.getModelManager().getAtlas(TexturesAS.ATLAS_LUMEN).getSprite(id);
            int rgb = lumen.getColor(ClientProxy.getClientTick()).getColor();
            g.blit(x, y, 0, 16, 16, sprite, ((rgb >> 16) & 255) / 255f,
                ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f, 1f);
        }
    }
    private CardIcons() {}
}