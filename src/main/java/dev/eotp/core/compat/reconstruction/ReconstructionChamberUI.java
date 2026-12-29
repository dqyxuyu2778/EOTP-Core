package dev.eotp.core.compat.reconstruction;

import com.lowdragmc.lowdraglib2.gui.factory.IContainerUIHolder;
import com.lowdragmc.lowdraglib2.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Label;
import dev.eotp.core.machine.MachineInventory;
import dev.eotp.core.machine.MachineUiSync;
import javax.xml.parsers.DocumentBuilderFactory;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** Both sides bind exactly the same widgets, even if the client chunk has not arrived yet. */
final class ReconstructionChamberUI implements IContainerUIHolder {
    static final String LAYOUT = "/assets/eotp_core/ui/reconstruction_chamber.xml";
    final ReconstructionChamberEntity entity; // Only the server owns a chamber reference.
    final BlockPos pos;
    final SimpleContainer icons = new SimpleContainer(2);

    ReconstructionChamberUI(BlockPos pos, ReconstructionChamberEntity entity) {
        this.pos = pos;
        this.entity = entity;
    }

    @Override public boolean isStillValid(Player player) {
        if (player.level().isClientSide) return true;
        return entity != null && !entity.isRemoved() && player.level() instanceof ServerLevel server
                && entity.getLevel() == server && player.canInteractWithBlock(pos, 4.0)
                && server.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4) != null
                && server.getBlockEntity(pos) == entity;
    }

    private static <T> T part(UI ui, String id, Class<T> type) {
        return ui.selectId(id, type).findFirst().orElseThrow();
    }

    private static UI layout() {
        try (var file = ReconstructionChamberUI.class.getResourceAsStream(LAYOUT)) {
            var document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file);
            var ui = UI.of(document);
            // 2.2.44 does not translate an XML label's text attribute by itself.
            var labels = document.getElementsByTagName("label");
            for (int n = 0; n < labels.getLength(); n++) {
                var node = (org.w3c.dom.Element) labels.item(n);
                String id = node.getAttribute("id");
                String key = node.getAttribute("text");
                var label = part(ui, id, Label.class);
                label.setValue(key.isEmpty() ? Component.empty() : Component.translatable(key));
                label.getTextStyle().textColor(0xff403d52).textShadow(false).fontSize(9)
                        .adaptiveWidth(false).adaptiveHeight(false).textWrap(TextWrap.ROLL)
                        .textAlignHorizontal(id.endsWith("_amount") ? Horizontal.CENTER : Horizontal.LEFT);
                label.setAllowHitTest(false);
            }
            MachineInventory.align(ui, "inventory");
            return ui;
        } catch (Exception e) {
            throw new IllegalStateException("Cannot load " + LAYOUT, e);
        }
    }

    @Override public ModularUI createUI(Player player) {
        var ui = layout();
        var stock = entity == null ? null : entity.contents;
        var input = part(ui, "input", ItemSlot.class);
        var output = part(ui, "output", ItemSlot.class);
        input.bind(new WindowSlot(icons, ChamberContents.INPUT, stock));
        output.bind(new WindowSlot(icons, ChamberContents.OUTPUT, stock));
        for (var widget : new ItemSlot[]{input, output}) {
            widget.style(s -> s.background(IGuiTexture.EMPTY));
            widget.slotStyle(s -> s.showItemTooltips(true).isPlayerSlot(false).acceptQuickMove(false));
        }
        var in = part(ui, "input_amount", Label.class);
        var out = part(ui, "output_amount", Label.class);
        boolean client = player.level().isClientSide;
        // Both amounts move in a single server-owned sync value. No click RPC or client writes.
        MachineUiSync.bind(ui, "chamber_counts", Integer.class, 0, client,
                () -> stock == null ? 0 : pack(stock.count(0), stock.count(1)), packed -> {
                    in.setValue(Component.literal(amount(packed & 0xffff)));
                    out.setValue(Component.literal(amount(packed >>> 16)));
                });

        var recipes = part(ui, "recipes", Button.class);
        recipes.noText().buttonStyle(s -> s.baseTexture(IGuiTexture.EMPTY)
                .hoverTexture(new ColorRectTexture(0x34ffffff))
                .pressedTexture(new ColorRectTexture(0x25000000)));
        recipes.style(s -> s.background(IGuiTexture.EMPTY));
        if (client && ModList.get().isLoaded("jei")) {
            recipes.setOnClick(event -> ReconstructionChamberJei.show());
            recipes.style(s -> s.tooltips(Component.translatable("gui.eotp_core.reconstruction_chamber.recipes")));
        } else {
            recipes.setAllowHitTest(false);
        }
        return ModularUI.of(ui, player);
    }

    static int pack(int input, int output) { return input | (output << 16); }
    static String amount(int count) { return count == 0 ? "" : Integer.toString(count); }

    /** A normal synced Slot for hover, JEI lookup and click targeting. Never the oversized stock. */
    static final class WindowSlot extends Slot {
        private final ChamberContents stock;
        WindowSlot(SimpleContainer icons, int index, ChamberContents stock) {
            super(icons, index, 0, 0);
            this.stock = stock;
        }
        // Only the client accepts vanilla sync writes. External Slot helpers cannot move an icon.
        @Override public void set(ItemStack item) { if (stock == null) super.set(item); }
        @Override public ItemStack remove(int amount) { return ItemStack.EMPTY; }
        @Override public ItemStack safeInsert(ItemStack stack, int amount) { return stack; }

        @Override public boolean mayPlace(ItemStack stack) {
            return getContainerSlot() == ChamberContents.INPUT && !stack.isEmpty()
                    && (stock == null || stock.isItemValid(ChamberContents.INPUT, stack));
        }
    }
}
