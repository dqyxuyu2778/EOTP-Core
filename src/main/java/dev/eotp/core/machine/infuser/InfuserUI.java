package dev.eotp.core.machine.infuser;

import static dev.eotp.core.machine.infuser.InfuserLayout.*;
import static dev.eotp.core.machine.infuser.InfuserLogic.*;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.BlockUIHolder;
import com.lowdragmc.lowdraglib2.gui.slot.ItemHandlerSlot;
import com.lowdragmc.lowdraglib2.gui.sync.rpc.RPCEventBuilder;
import com.lowdragmc.lowdraglib2.gui.texture.*;
import com.lowdragmc.lowdraglib2.gui.ui.*;
import com.lowdragmc.lowdraglib2.gui.ui.data.FillDirection;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.elements.*;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import dev.eotp.core.machine.MachineUiSync;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.IntConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** The only command payload is a button index. Items, power and liquid stay server-owned. */
final class InfuserUI {
    private static final String[] FACES = {"top", "left", "front", "right", "back", "bottom"};
    private static final String[] CHANNELS = {"item", "fluid", "power"};
    private static final String[] MODES = {"disabled", "primary", "material", "output", "both"};
    private final UI main = read(""), sides = read("_sides"), transfer = read("_transfer"), upgrades = read("_upgrades");
    private final UI[] windows = {main, sides, transfer, upgrades};
    private final UIElement shade = new UIElement(), charge, progress;
    private final Label channelLegend;
    private final Label[] counts = new Label[2];
    private final int[] installed = new int[2];
    private final InfuserEntity machine;
    private final IntConsumer send;
    private final boolean client;
    private long config;
    private int panel, channel, selected, fe, cost;
    private double speed = 1, power = 1;

    static MutableComponent tr(String key, Object... args) {
        return Component.translatable("gui.eotp_core.metallurgic_infuser." + key, args);
    }
    static ModularUI open(BlockUIHolder holder) {
        var level = holder.player.level();
        InfuserEntity machine;
        if (level.getBlockEntity(holder.pos) instanceof InfuserEntity loaded) machine = loaded;
        else if (level.isClientSide) {
            machine = new InfuserEntity(holder.pos, holder.blockState);
            machine.setLevel(level);
        } else throw new IllegalStateException("Missing metallurgic infuser at " + holder.pos);
        var view = new InfuserUI(holder, machine);
        return ModularUI.of(view.main, holder.player);
    }
    private InfuserUI(BlockUIHolder holder, InfuserEntity machine) {
        this.machine = machine;
        client = holder.player.level().isClientSide;
        var command = main.rootElement.addRPCEvent(RPCEventBuilder.simple(Integer.class, (Integer id) -> {
            if (client || !holder.isStillValid(holder.player)
                    || holder.player.level().getBlockEntity(holder.pos) != machine) return;
            if (id >= SHOW && id <= SHOW + UPGRADES) display(id - SHOW);
            else if (accept(panel, id)) machine.action(id);
        }));
        send = id -> command.send(id);
        bindSlots();
        charge = decoration(main.rootElement, 190, 15, 6, 54);
        progress = decoration(main.rootElement, 98, 47, 32, 8);
        button(main, "sides").setOnClick(e -> show(SIDES)).style(s -> s.tooltips(tr("sides")));
        button(main, "transfer").setOnClick(e -> show(TRANSFER_TAB)).style(s -> s.tooltips(tr("transfer")));
        button(main, "upgrades").setOnClick(e -> show(UPGRADES)).style(s -> s.tooltips(tr("upgrades")));
        button(main, "redstone").setOnClick(e -> send.accept(REDSTONE));
        button(main, "dump").setOnClick(e -> send.accept(DUMP)).style(s -> s.tooltips(tr("dump")));
        link("recipes", false);
        link("conversion", true);
        channelLegend = makeRoutes();
        upgradeControls();

        // Install every slot on both sides before the menu is built. Visibility never changes slot IDs.
        child(main.rootElement, shade, 0, 0, 228, 166).style(s -> s.background(IGuiTexture.EMPTY));
        mount(SIDES, 10, 15, 182, 135);
        mount(TRANSFER_TAB, 36, 15, 156, 119);
        mount(UPGRADES, 15, 36, 198, 94);
        display(MAIN);
        MachineUiSync.bind(main, "ports", Long.class, DEFAULTS, client, () -> machine.config, mask -> {
            config = mask;
            updateRoutes();
        });
        MachineUiSync.bind(main, "stored", Integer.class, 0, client, machine::stored, amount -> {
            fe = amount;
            updatePower();
        });
        MachineUiSync.bind(main, "draw", Integer.class, 0, client, () -> machine.draw, n -> {
            cost = n;
            updatePower();
        });
        MachineUiSync.bind(main, "progress", Integer.class, 0, client, machine::progressPermille, n -> {
            int width = Math.clamp((int) Math.ceil(32 * n / 1000d), 0, 32);
            progress.setVisible(width > 0);
            if (width > 0) {
                progress.layout(s -> s.width(width));
                progress.style(s -> s.background(art("arrow_32").setSprite(0, 0, width, 8)));
            }
        });
        MachineUiSync.bind(main, "upgrades", Integer.class, 0, client,
                () -> machine.installed(0) | machine.installed(1) << 8, n -> {
                    installed[0] = n & 255;
                    installed[1] = n >>> 8;
                    updateUpgrades();
                });
        MachineUiSync.bind(main, "speed", Double.class, 1d, client, () -> machine.rates().speed(), n -> {
            speed = n;
            updateUpgrades();
        });
        MachineUiSync.bind(main, "power", Double.class, 1d, client, () -> machine.rates().power(), n -> {
            power = n;
            updateUpgrades();
        });
    }

    private void bindSlots() {
        bind(main, "input", InfuserEntity.WORK, MAIN);
        bind(main, "supply", InfuserEntity.SUPPLY, MAIN);
        bind(main, "output", InfuserEntity.RESULT, MAIN);
        bind(main, "battery", InfuserEntity.BATTERY, MAIN);
        bind(upgrades, "install", InfuserEntity.INSTALL, UPGRADES);
        bind(upgrades, "take", InfuserEntity.TAKE, UPGRADES);
        var tank = part(main, "tank", FluidSlot.class);
        tank.bind(machine.tank, 0).setCapacity(TANK_MB)
                .setAllowClickFilled(false).setAllowClickDrained(true)
                .slotStyle(s -> s.fillDirection(FillDirection.DOWN_TO_UP).slotOverlay(IGuiTexture.EMPTY))
                .style(s -> s.background(IGuiTexture.EMPTY));
        tank.amountLabel.setDisplay(false);
    }
    private void bind(UI ui, String id, int index, int tab) {
        var slot = new ItemHandlerSlot(machine.items, index).setCanTake(player -> panel == tab)
                .setCanPlace(stack -> {
                    if (panel != tab) return false;
                    if (!client || index != InfuserEntity.INSTALL) return true;
                    int type = InfuserUpgrades.index(stack);
                    return type >= 0 && installed[type] < LIMIT;
                });
        if (!client) slot.addChangeListener(() -> machine.slotChanged(index));
        part(ui, id, ItemSlot.class).bind(slot).style(s -> s.background(IGuiTexture.EMPTY));
    }
    private void link(String id, boolean conversion) {
        if (!client) return;
        var recipes = InfusionRecipes.of(machine.getLevel());
        boolean empty = conversion ? recipes.conversions().isEmpty() : recipes.infusions().isEmpty();
        var key = tr(conversion ? "conversion" : "infusing");
        button(main, id).setOnClick(e -> {
            if (ModList.get().isLoaded("jei")) InfuserJei.show(conversion);
        }).style(s -> s.tooltips(empty ? new Component[]{key, tr("no_recipes")} : new Component[]{key}));
    }
    private void updatePower() {
        int height = Math.clamp((int) Math.ceil(54d * fe / CAPACITY_FE), 0, 54);
        charge.setVisible(height > 0);
        if (height > 0) {
            charge.layout(s -> s.top(69 - height).height(height));
            charge.style(s -> s.background(art("energy_full").setSprite(0, 54 - height, 6, height)));
        }
        Component[] tips = {tr("charge"), tr("amount", fe, CAPACITY_FE), tr("draw", cost)};
        button(main, "info").style(s -> s.tooltips(tips));
        part(main, "energy", UIElement.class).style(s -> s.tooltips(tips));
    }
    private void mount(int index, int x, int y, int w, int h) {
        var ui = windows[index];
        button(ui, "close").setOnClick(e -> show(MAIN)).style(s -> s.tooltips(Component.translatable("gui.done")));
        child(main.rootElement, ui.rootElement, x, y, w, h);
    }
    private void show(int tab) {
        display(tab);
        send.accept(SHOW + tab);
    }
    private void display(int tab) {
        panel = tab;
        // Keep the hotbar available through the open upgrade panel.
        shade.setAllowHitTest(tab != UPGRADES).setDisplay(tab != MAIN);
        for (int i = SIDES; i <= UPGRADES; i++)
            windows[i].rootElement.setDisplay(i == tab).setActive(i == tab);
        for (String id : new String[]{"sides", "transfer", "upgrades", "redstone", "conversion", "dump", "recipes", "info",
                "supply", "input", "battery", "output", "tank"})
            part(main, id, UIElement.class).setActive(tab == MAIN);
    }
    private Label makeRoutes() {
        for (int i = 0; i < CHANNELS.length; i++) {
            int k = i;
            button(sides, CHANNELS[i]).setOnClick(e -> {
                channel = k;
                updateRoutes();
            }).style(s -> s.tooltips(tr(CHANNELS[k])));
        }
        for (int i = 0; i < FACES.length; i++) {
            int face = i;
            var b = button(sides, FACES[i]);
            b.setOnClick(e -> send.accept(faceCommand(channel, face, false)));
            b.addEventListener(UIEvents.MOUSE_DOWN, e -> {
                if (e.button == 1) send.accept(faceCommand(channel, face, true));
            });
            var route = button(transfer, FACES[i]).setOnClick(e -> send.accept(TRANSFER + face));
            centered(route, tr(FACES[i]), 0xfff9f9f9);
        }
        button(sides, "clear").setOnClick(e -> send.accept(CLEAR + channel)).style(s -> s.tooltips(tr("clear")));
        button(sides, "eject").setOnClick(e -> send.accept(AUTO));
        button(transfer, "auto").setOnClick(e -> send.accept(AUTO));
        button(transfer, "target").style(s -> s.tooltips(tr("auto_face")));
        var legend = child(sides.rootElement, new Label(), 32, 118, 144, 12);
        legend.style(s -> s.background(new ColorRectTexture(0xffbdbdbd)));
        legend.getTextStyle().textColor(TEXT).textShadow(false).textAlignHorizontal(Horizontal.CENTER);
        return legend;
    }
    private void updateRoutes() {
        int red = redstone(config);
        button(main, "redstone").style(s -> s.background(icon(78 + red * 26, 176, 26))
                .tooltips(tr("redstone"), tr("red." + red)));
        for (int i = 0; i < CHANNELS.length; i++) {
            int k = i;
            button(sides, CHANNELS[i]).style(s -> s.background(icon(k * 26, k == channel ? 202 : 176, 26)));
        }
        label(sides, "caption").setValue(tr(CHANNELS[channel]));
        channelLegend.setDisplay(channel != ITEM);
        channelLegend.setValue(tr(channel == POWER ? "power_input" : "fluid_input"));
        for (String id : new String[]{"primary", "material", "output"}) label(sides, id).setVisible(channel == ITEM);
        boolean on = auto(config);
        for (var b : new Button[]{button(sides, "eject"), button(transfer, "auto")})
            b.style(s -> s.background(icon(on ? 174 : 160, 176, 14)).tooltips(tr("auto"), tr(on ? "on" : "off")));
        label(transfer, "caption").setValue(tr("auto"));
        label(transfer, "caption").getTextStyle().textColor(on ? MINT : 0xffc7cacc);
        label(transfer, "routing").setValue(tr(destinations(config) == 0 ? "follow" : "select"));
        for (int i = 0; i < FACES.length; i++) {
            int x = 22 * i, mode = mode(config, channel, i);
            int row = channel == ITEM ? mode : mode == OFF ? 7 : channel == FLUID ? 5 : 6;
            String name = FACES[i];
            String modeName = channel == ITEM || mode == OFF ? MODES[mode] : channel == FLUID ? "fluid_input" : "power_input";
            button(sides, name).style(s -> s.background(icon(x, 22 * row, 22)).tooltips(tr("face." + name), tr(modeName)));
            boolean selectedFace = (destinations(config) & 1 << i) != 0;
            button(transfer, name).style(s -> s.background(icon(selectedFace ? 182 : 160, 202, 22))
                    .tooltips(tr("face." + name), tr(selectedFace ? "on" : "off"), tr("auto_face")));
        }
    }

    private Button row(int i) { return button(upgrades, i == 0 ? "speed" : "efficiency"); }
    private Button support(int i) { return button(upgrades, i == 0 ? "supported_speed" : "supported_energy"); }
    private void upgradeControls() {
        for (int i = 0; i < 2; i++) {
            int index = i;
            var row = row(i).setOnClick(e -> select(index));
            var support = support(i).setOnClick(e -> select(index));
            var stack = new ItemStack(InfuserUpgrades.type(i));
            if (!stack.isEmpty()) {
                decoration(row, 2, 3, 16, 16).style(s -> s.background(new ItemStackTexture(stack)));
                support.style(s -> s.background(new ItemStackTexture(stack)));
            }
            var count = child(row, new Label(), 20, 6, 27, 11);
            count.setAllowHitTest(false);
            count.getTextStyle().textShadow(false).textColor(0xfff5f7f7).textAlignHorizontal(Horizontal.CENTER);
            counts[i] = count;
        }
        button(upgrades, "remove").setOnClick(e -> send.accept(REMOVE_SPEED + selected));
    }
    private void select(int index) {
        selected = index;
        updateUpgrades();
    }
    private static String format(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
    }
    private void updateUpgrades() {
        for (int i = 0; i < 2; i++) {
            var item = new ItemStack(InfuserUpgrades.type(i));
            var name = item.isEmpty() ? tr("support_missing") : item.getHoverName();
            int count = installed[i], effective = i == 0 ? count : effectiveEnergy(installed[0], count);
            var applied = tr("effective", effective);
            var scaling = tr("scaling", format(speed), format(power));
            var n = tr("installed", count, LIMIT);
            Component[] tips = i == 0 ? new Component[]{name, n, applied, scaling}
                    : new Component[]{name, n, applied, tr("rule"), scaling};
            boolean focus = selected == i;
            row(i).style(s -> s.background(focus ? new ColorRectTexture(0xff404b4a) : IGuiTexture.EMPTY).tooltips(tips));
            support(i).style(s -> s.tooltips(tips));
            counts[i].setValue(Component.literal(count + "/" + LIMIT));
            if (!focus) continue;
            label(upgrades, "upgrade_name").setValue(name);
            label(upgrades, "counter").setValue(Component.literal(count + " / " + LIMIT));
            var remove = button(upgrades, "remove");
            centered(remove, tr("uninstall"), count > 0 ? 0xfff8f8f8 : 0xff999999);
            remove.setActive(count > 0);
        }
    }
}
