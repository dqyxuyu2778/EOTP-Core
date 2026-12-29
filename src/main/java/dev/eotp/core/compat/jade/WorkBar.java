package dev.eotp.core.compat.jade;

import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.ITooltip;
import snownee.jade.api.ui.*;

/** Client-only work display. Let Jade reserve space for its icon, borders and widest text. */
public final class WorkBar {
    public static IElement make(WorkReading row, IElementHelper helper, BoxStyle box, IElement fill) {
        var style = helper.progressStyle().fitContentX(true).overlay(fill).textColor(0xffffffff);
        return helper.progress(row.fraction(), row.label(), style, box, false);
    }

    public static void add(ITooltip tip, ResourceLocation uid, WorkReading row, IElement fill) {
        tip.add(make(row, IElementHelper.get(), BoxStyle.getNestedBox(), fill).tag(uid));
    }

    private WorkBar() {}
}
