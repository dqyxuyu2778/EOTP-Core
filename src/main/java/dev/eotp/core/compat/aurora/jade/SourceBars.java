package dev.eotp.core.compat.aurora.jade;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.SpecialSource;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.ITooltip;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.IElementHelper;

/** Client only. Use the same sizing, border and text pass as Jade's fluid progress element. */
public final class SourceBars {
    static final ResourceLocation ORDINARY = ResourceLocation.fromNamespaceAndPath("ars_nouveau", "block/mana_still");
    private static final String LANG = "jade.eotp_core.source.";

    static String number(int value) {
        if (value < 1000) return Integer.toString(value);
        var text = new StringBuilder(Integer.toString(value));
        for (int i = text.length() - 3; i > 0; i -= 3) text.insert(i, ',');
        return text.toString();
    }

    static Component caption(SourceReading row) {
        Component name = Component.translatable(row.kind() == null ? LANG + "ordinary" : row.kind().translationKey());
        return row.capacity() > 0
                ? Component.translatable(LANG + "amount", name, number(row.amount()), number(row.capacity()))
                : Component.translatable(LANG + "stock", name, number(row.amount()));
    }

    public static void add(ITooltip tip, SourceReading row, int index) {
        var bar = make(row, IElementHelper.get(), BoxStyle.getNestedBox());
        tip.add(bar.tag(EOTPCore.id("source_storage/" + index)));
    }

    static snownee.jade.api.ui.IElement make(SourceReading row, IElementHelper helper, BoxStyle box) {
        var style = helper.progressStyle().overlay(new Fill(row.kind()));
        return helper.progress(row.fill(), caption(row), style, box, true);
    }

    static final class Fill extends dev.eotp.core.compat.jade.WorkTexture {
        Fill(SpecialSource kind) {
            super(kind == null ? ORDINARY : kind.texture(), 0xffffff, ORDINARY,
                    kind == null ? 0xffffff : kind.color());
        }
    }

    private SourceBars() {}
}
