package dev.eotp.core.machine.infuser;

import dev.eotp.core.machine.MachineInventory;
import com.lowdragmc.lowdraglib2.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import javax.xml.parsers.DocumentBuilderFactory;
import net.minecraft.network.chat.Component;
import org.appliedenergistics.yoga.YogaPositionType;

/** One logical pixel per sprite pixel, including the small controls on each tab. */
final class InfuserLayout {
    static final int MINT = 0xff47f8d0, TEXT = 0xff404040;
    private InfuserLayout() {}

    static UI read(String suffix) {
        String name = MetallurgicInfuser.ID + suffix;
        try (var file = InfuserLayout.class.getResourceAsStream("/assets/eotp_core/ui/" + name + ".xml")) {
            var document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
            var ui = UI.of(document);
            // LDLib2 2.2.44 reads label text from child nodes, not the translation key attribute.
            var labels = document.getElementsByTagName("label");
            for (int i = 0; i < labels.getLength(); i++) {
                var node = (org.w3c.dom.Element) labels.item(i);
                String id = node.getAttribute("id"), key = node.getAttribute("text");
                var field = label(ui, id);
                field.setValue(key.isEmpty() ? Component.empty() : Component.translatable(key));
                int color = switch (id) {
                    case "caption", "upgrade_name" -> MINT;
                    case "counter" -> 0xfff6f8fc;
                    default -> TEXT;
                };
                boolean left = switch (id) {
                    case "inventory_label", "primary", "material", "supports", "take_label", "install_label" -> true;
                    case "output" -> suffix.equals("_sides");
                    default -> false;
                };
                field.getTextStyle().textColor(color).textShadow(false).textWrap(TextWrap.ROLL)
                        .textAlignHorizontal(left ? Horizontal.LEFT : Horizontal.CENTER);
            }
            ui.select("item-slot", ItemSlot.class).forEach(s -> s.style(t -> t.background(IGuiTexture.EMPTY)));
            MachineInventory.align(ui, "inventory");
            ui.select("button", Button.class).forEach(b -> {
                b.noText().buttonStyle(t -> t.baseTexture(IGuiTexture.EMPTY)
                        .hoverTexture(new ColorRectTexture(0x34ffffff)).pressedTexture(new ColorRectTexture(0x25000000)));
                b.style(style -> style.background(IGuiTexture.EMPTY));
            });
            return ui;
        } catch (Exception ex) { throw new IllegalStateException("Cannot load " + name + " UI", ex); }
    }
    static <T> T part(UI ui, String id, Class<T> type) { return ui.selectId(id, type).findFirst().orElseThrow(); }
    static Button button(UI ui, String id) { return part(ui, id, Button.class); }
    static Label label(UI ui, String id) { return part(ui, id, Label.class); }
    static SpriteTexture art(String file) { return SpriteTexture.of("eotp_core:textures/gui/metallurgic_infuser/" + file + ".png"); }
    static SpriteTexture icon(int x, int y, int w) { return art("controls").setSprite(x, y, w, w); }
    static <T extends UIElement> T child(UIElement parent, T node, int x, int y, int w, int h) {
        node.layout(s -> s.setPositionType(YogaPositionType.ABSOLUTE).left(x).top(y).width(w).height(h));
        parent.addChild(node);
        return node;
    }
    static UIElement decoration(UIElement parent, int x, int y, int w, int h) {
        return child(parent, new UIElement(), x, y, w, h).setAllowHitTest(false);
    }
    static void centered(Button b, Component text, int color) {
        b.enableText().setText(text).textStyle(s -> s.textColor(color).textShadow(false).textAlignHorizontal(Horizontal.CENTER));
    }
}
