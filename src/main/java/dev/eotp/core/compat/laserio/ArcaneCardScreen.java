package dev.eotp.core.compat.laserio;

import com.direwolf20.laserio.client.screens.CardItemScreen;
import com.direwolf20.laserio.client.screens.widgets.NumberButton;
import com.direwolf20.laserio.client.screens.widgets.ToggleButton;
import com.direwolf20.laserio.common.containers.CardItemContainer;
import com.direwolf20.laserio.common.items.cards.BaseCard;
import com.direwolf20.laserio.common.network.data.UpdateCardPayload;
import dev.eotp.core.compat.laserio.LaserEndpoints.Family;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Inherits the real 1.9.11 container screen, textures, channels, access side, redstone,
 * priority, round robin, exact, tick, card holder, tooltips and node-return actions.
 * The 5x3 item ghost area is an ID selector — it never accepts, stores or sends items. */
final class ArcaneCardScreen extends CardItemScreen {
    private final Family family;
    private final List<ResourceLocation> types;
    private final Set<ResourceLocation> selected;
    private boolean allow;
    private int quantity;
    private int page;

    ArcaneCardScreen(CardItemContainer menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        var item = (ArcaneCard)card.getItem();
        family = item.family;
        var rule = item.rule(card);
        selected = new LinkedHashSet<>(rule.selection());
        allow = rule.allow();
        quantity = rule.quantity();
        types = LaserEndpoints.types(inventory.player.registryAccess(), family);
    }

    @Override public void init() {
        buttons.clear();
        showAllow = false;
        super.init();
        showFilter = true;
        showAllow = true;
        isAllowList = allow ? 1 : 0;
        var toggle = (ToggleButton)buttons.get("allowList");
        toggle.setTexturePosition(isAllowList);
        addRenderableWidget(toggle);
        var clear = addRenderableWidget(Button.builder(Component.literal("×"), b -> {
            selected.clear();
            isAllowList = 0;
            toggle.setTexturePosition(0);
        }).bounds(leftPos + 153, topPos + 61, 16, 16).build());
        clear.setTooltip(Tooltip.create(Component.translatable("gui.eotp_core.laser.clear")));
        if (types.size() > 15) {
            int pages = (types.size() + 14) / 15;
            addRenderableWidget(Button.builder(Component.literal("‹"), b -> page = Math.floorMod(page-1, pages))
                .bounds(leftPos + 5, topPos + 45, 16, 16).build());
            addRenderableWidget(Button.builder(Component.literal("›"), b -> page = (page+1) % pages)
                .bounds(leftPos + 25, topPos + 45, 16, 16).build());
        }
    }

    @Override public void resize(Minecraft mc, int width, int height) {
        if (buttons.containsKey("mode")) {
            allow = isAllowList == 1;
            BaseCard.setPriority(card, currentPriority);
            BaseCard.setRedstoneMode(card, currentRedstoneMode);
            BaseCard.setExact(card, currentExact);
            BaseCard.setRoundRobin(card, currentRoundRobin);
            BaseCard.setExtractSpeed(card, currentTicks);
        }
        super.resize(mc, width, height);
    }

    @Override public void addModeButton() {
        ResourceLocation[] modes = {
            ResourceLocation.fromNamespaceAndPath("laserio", "textures/gui/buttons/modeinserter.png"),
            ResourceLocation.fromNamespaceAndPath("laserio", "textures/gui/buttons/modeextractor.png")
        };
        buttons.put("mode", new ToggleButton(leftPos + 5, topPos + 5, 16, 16, modes, currentMode, button -> {
            if (card.has(LaserCards.CARGO.get())) return;
            currentMode = BaseCard.setTransferMode(card, (byte)(1-currentMode));
            ((ToggleButton)button).setTexturePosition(currentMode);
            ((NumberButton)buttons.get("amount")).setValue(shownAmount());
            modeChange();
        }));
    }

    private int shownAmount() { return currentMode == 0 ? currentPriority : quantity; }

    @Override public void addAmtButton() {
        buttons.put("amount", new NumberButton(leftPos + 141, topPos + 25, 30, 12, shownAmount(),
            button -> setExtract((NumberButton)button, 1)));
    }

    @Override public void setExtract(NumberButton button, int mouse) {
        int delta = (mouse == 0 ? 1 : -1) * (hasShiftDown() ? 10 : 1) * (hasControlDown() ? 100 : 1);
        if (currentMode == 0) currentPriority = (short)Math.clamp(currentPriority + delta, -4096, 4096);
        else quantity = Math.clamp(quantity + delta, 1, CardRule.max(family, container.getSlot(1).getItem().getCount()));
        button.setValue(shownAmount());
        button.playDownSound(Minecraft.getInstance().getSoundManager());
    }

    @Override public void toggleFilterSlots() {
        // The parent renders its 90x54 filter background. There are no mutable ghost slots.
        int upgrades = container.getSlot(1).getItem().getCount();
        quantity = Math.min(quantity, CardRule.max(family, upgrades));
        currentTicks = Math.clamp(currentTicks, CardRule.minimumPeriod(upgrades), 1200);
        ((NumberButton)buttons.get("amount")).setValue(shownAmount());
        ((NumberButton)buttons.get("speed")).setValue(currentTicks);
    }

    @Override public void updateItemCounts() {}

    @Override protected void renderBg(GuiGraphics g, float partial, int mx, int my) {
        super.renderBg(g, partial, mx, my);
        g.renderItem(card, leftPos + 80, topPos + 5);
        if (types.size() > 15) g.drawCenteredString(font, (page+1) + "/" + ((types.size()+14)/15),
            leftPos + 60, topPos + 9, 0xFFF7F7F7);
        for (int i = 0; i < 15 && page*15+i < types.size(); i++) {
            int x = leftPos + Grid.x(i);
            int y = topPos + Grid.y(i);
            var key = types.get(page*15+i);
            CardIcons.draw(family, key, g, x, y);
            if (selected.contains(key)) g.renderOutline(x, y, 16, 16, isAllowList == 1 ? 0xFF75EDAF : 0xFFFF856D);
            if (mx >= x && mx < x+16 && my >= y && my < y+16) g.fill(x,y,x+16,y+16,0x44FFFFFF);
        }
    }

    static final class Grid {
        static int x(int slot) { return 44 + slot%5*18; }
        static int y(int slot) { return 25 + slot/5*18; }
        static int index(double mouseX, double mouseY, int page, int size) {
            int x = (int)Math.floor(mouseX-x(0)), y = (int)Math.floor(mouseY-y(0));
            if (x < 0 || y < 0 || x >= 90 || y >= 54 || x%18 >= 16 || y%18 >= 16) return -1;
            int index = page*15 + x/18 + (y/18)*5;
            return index < size ? index : -1;
        }
    }

    private ResourceLocation hit(double mx, double my) {
        int index = Grid.index(mx-leftPos, my-topPos, page, types.size());
        return index < 0 ? null : types.get(index);
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        var hovered = hit(mx, my);
        if (hovered != null) g.renderTooltip(font, List.of(CardIcons.name(family, hovered),
            Component.literal(hovered.toString()).withStyle(net.minecraft.ChatFormatting.GRAY),
            Component.translatable("gui.eotp_core.laser.select")), java.util.Optional.empty(), mx, my);
        else if (isHovering(80, 5, 16, 16, mx, my)) g.renderTooltip(font,
            Component.translatable(isAllowList == 1 ? "gui.eotp_core.laser.allow" : "gui.eotp_core.laser.deny",
                selected.size()), mx, my);
    }

    @Override public boolean mouseClicked(double x, double y, int mouse) {
        var key = hit(x,y);
        if (key != null) {
            if ((mouse == 0 || mouse == 1) && menu.getCarried().isEmpty()) {
                if (!selected.remove(key) && mouse == 0 && selected.size() < CardRule.LIMIT) selected.add(key);
            }
            return true;
        }
        if (currentMode == 0 && buttons.get("speed").isMouseOver(x, y)) return true;
        return super.mouseClicked(x, y, mouse);
    }

    @Override public void saveSettings() {
        var settings = new UpdateCardPayload(currentMode, currentChannel, quantity, currentPriority,
            currentSneaky, (short)currentTicks, currentExact, false, (byte)currentRoundRobin,
            0, 0, currentRedstoneMode, currentRedstoneChannel, false);
        PacketDistributor.sendToServer(new EditCard(menu.containerId, settings, isAllowList == 1, List.copyOf(selected)));
    }
}