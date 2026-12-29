package dev.eotp.core.integration.nebula;

import snownee.lychee.util.ui.UIElement;
import snownee.lychee.util.ui.UIElementCommonProperties;
import snownee.lychee.util.ui.UIElementType;

/** Common-side data only. Lychee synchronizes its own position, size and decoration settings. */
record HorseheadElement(UIElementCommonProperties commonProperties) implements UIElement {
    private static UIElementType<HorseheadElement> sceneType;

    static void register() {
        sceneType = UIElementType.register("eotp_core:horsehead_activation",
                UIElementCommonProperties.CODEC.xmap(HorseheadElement::new, HorseheadElement::commonProperties),
                UIElementCommonProperties.STREAM_CODEC.map(HorseheadElement::new, HorseheadElement::commonProperties));
    }

    static UIElementType<HorseheadElement> sceneType() { return sceneType; }
    @Override public UIElementType<HorseheadElement> type() { return sceneType; }
}

