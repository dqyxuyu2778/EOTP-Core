package dev.eotp.core.optical.client;

import dev.eotp.core.optical.LensCatalog;
import dev.eotp.core.optical.LensTypes;
import dev.eotp.core.optical.VeilOptics;
import dev.eotp.core.optical.focus.FocusAttributes;
import java.util.List;
import net.lpcamors.optical.recipes.FocusingRecipe;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

/** Display requirements only on hover. Leave the focuser's filter and all Create steps intact. */
public final class FocusText {
    private FocusText() {}

    private static final ResourceLocation HYMN = ResourceLocation.fromNamespaceAndPath("eotp_core", "optical_hymn");
    private static final int LEFT = 117, RIGHT = 173, TOP = 80, BOTTOM = 99;
    private static final Component LABEL = Component.translatableWithFallback("jei.eotp_core.optical.attributes", "Beam Attributes");

    private static MutableComponent names(List<String> ids) {
        MutableComponent names = Component.empty();
        for (int i = 0; i < ids.size(); ++i) {
            String id = ids.get(i);
            if (i > 0) names.append(Component.literal("·").withColor(0xAAAAAA));
            if (VeilOptics.ATTRIBUTE.equals(id)) {
                names.append(VeilOptics.name());
            } else if (LensCatalog.URANIUM.equals(id)) {
                names.append(dev.eotp.core.optical.AlloyText.name());
            } else if (LensCatalog.TRICOLOR.equals(id)) {
                // The two Chinese characters share one gradient. White prevents parent tints
                // (especially Create's dark green step title) from multiplying the glyph colors.
                names.append(Component.translatableWithFallback("jei.eotp_core.optical.hymn", "Hymn")
                        .withStyle(Style.EMPTY.withFont(HYMN).withColor(0xFFFFFF)));
            } else {
                var lens = LensTypes.byAttribute(id);
                names.append(Component.translatableWithFallback("beam_attribute." + id.replace(':', '.'), id)
                        .withColor(lens == null ? 0xAAAAAA : lens.color()));
            }
        }
        return names;
    }

    public static boolean hit(double x, double y) {
        return x >= LEFT && x < RIGHT && y >= TOP && y < BOTTOM;
    }

    @org.jetbrains.annotations.Nullable
    public static Component label(FocusingRecipe recipe) {
        return FocusAttributes.of(recipe).isEmpty() ? null : LABEL;
    }

    public static void drawLabel(GuiGraphics graphics, Font font, FocusingRecipe recipe,
                                 int bandEnd, int y, double mx, double my) {
        Component label = label(recipe);
        if (label == null) return;
        int start = Math.max(LEFT + 3, bandEnd + 4);
        int end = RIGHT - 5;
        int width = font.width(label);
        if (width <= 0 || start >= end) return;
        float scale = Math.min(1.0F, (float)(end - start) / width);
        float x = end - width * scale;
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(x, y + (1 - scale) * 4, 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.drawString(font, label, 0, 0, hit(mx, my) ? 0x554191 : 0x48435C, false);
        } finally {
            graphics.pose().popPose();
        }
    }

    public static List<Component> hover(FocusingRecipe recipe, double x, double y, List<Component> original) {
        if (!hit(x, y)) return original;
        var ids = FocusAttributes.of(recipe);
        if (ids.isEmpty()) return original;
        var lines = new java.util.ArrayList<>(original);
        lines.add(Component.translatableWithFallback("jei.eotp_core.optical.requires",
                "Required attributes: %s", names(ids)));
        return lines;
    }

    public static Component step(FocusingRecipe recipe, Component description) {
        var ids = FocusAttributes.of(recipe);
        if (ids.isEmpty()) return description;
        // Create uses plainCopy() before styling. Keep both parts as translation arguments.
        return Component.translatableWithFallback("jei.eotp_core.optical.step", "%s·%s",
                description, names(ids));
    }
}
