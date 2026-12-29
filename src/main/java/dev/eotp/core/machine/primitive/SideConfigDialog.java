package dev.eotp.core.machine.primitive;

import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.ItemStackTexture;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Dialog;
import net.minecraft.network.chat.Component;

final class SideConfigDialog {
    private final UI contents;
    private final String atlas;
    private final Label caption;
    private Component masterLabel = Component.empty();
    private final Component[] faceLabels = new Component[Direction.values().length];
    private Dialog dialog;

    SideConfigDialog(UI contents, String folder, ItemStack machine) {
        this.contents = contents;
        this.atlas = "eotp_core:textures/gui/" + folder + "/";
        this.caption = ExtractorUI.part(contents, "caption", Label.class);
        ExtractorUI.part(contents, "machine_icon", UIElement.class)
                .style(s -> s.background(new ItemStackTexture(machine)).tooltips(machine.getHoverName()));
        for (Direction d : Direction.values()) {
            var b = ExtractorUI.part(contents, d.getName(), Button.class);
            b.text.setDisplay(true);
            b.setText(ExtractorUI.tr(d.getName()));
            b.addEventListener(UIEvents.MOUSE_ENTER, e -> caption.setValue(faceLabels[d.ordinal()]));
            b.addEventListener(UIEvents.MOUSE_LEAVE, e -> caption.setValue(masterLabel));
        }
        ExtractorUI.part(contents, "close", Button.class).noText().setOnClick(e -> {
            if (dialog != null) dialog.close();
        }).style(s -> s.tooltips(Component.translatable("gui.done")));
    }
    void master(boolean enabled) {
        masterLabel = ExtractorUI.tr(enabled ? "auto_on" : "auto_off");
        caption.setValue(masterLabel);
        var b = ExtractorUI.part(contents, "master", Button.class);
        b.style(s -> s.background(SpriteTexture.of(atlas + (enabled ? "switch_on.png" : "switch_off.png")))
                .tooltips(masterLabel));
    }
    void face(Direction side, String skin, Component mode, boolean darkInk) {
        var b = ExtractorUI.part(contents, side.getName(), Button.class);
        var hint = ExtractorUI.tr(side.getName()).append("  ").append(mode);
        faceLabels[side.ordinal()] = hint;
        b.style(s -> s.background(SpriteTexture.of(atlas + skin + ".png")).tooltips(hint));
        b.textStyle(s -> s.textColor(darkInk ? 0xff635036 : 0xfffffdf4).textShadow(!darkInk));
        if (b.isHover()) caption.setValue(hint);
    }
    void show(UI main) {
        if (dialog != null) return;
        caption.setValue(masterLabel);
        var popup = new Dialog().darkenBackground().setAutoClose(false).setClickOutsideClose(false);
        dialog = popup;
        popup.overlay.clearAllChildren();
        popup.overlay.layout(s -> s.width(156).height(135).paddingAll(0).gapAll(0));
        popup.overlay.style(s -> s.background(IGuiTexture.EMPTY));
        popup.overlay.addChild(contents.rootElement);
        popup.setOnClose(() -> {
            popup.overlay.removeChild(contents.rootElement);
            dialog = null;
        });
        popup.show(main.rootElement);
    }
}
