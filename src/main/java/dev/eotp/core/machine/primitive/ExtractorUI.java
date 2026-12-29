package dev.eotp.core.machine.primitive;

import dev.eotp.core.machine.MachineInventory;
import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.BlockUIHolder;
import dev.eotp.core.machine.MachineUiSync;
import com.lowdragmc.lowdraglib2.gui.texture.*;
import com.lowdragmc.lowdraglib2.gui.ui.*;
import com.lowdragmc.lowdraglib2.gui.ui.elements.*;
import javax.xml.parsers.DocumentBuilderFactory;
import com.lowdragmc.lowdraglib2.gui.ui.data.FillDirection;
import com.lowdragmc.lowdraglib2.gui.ui.data.Horizontal;
import com.lowdragmc.lowdraglib2.gui.ui.data.TextWrap;
import java.math.BigDecimal;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class ExtractorUI {
    static final String PREFIX = "gui.eotp_core.extractor.";
    static UI layout(String name) {
        try (var stream = ExtractorUI.class.getResourceAsStream("/assets/eotp_core/ui/" + name + ".xml")) {
            var document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(stream);
            var ui = UI.of(document);
            // LDLib2 2.2.44 reads Label content from child nodes, not the text attribute.
            var labels = document.getElementsByTagName("label");
            for (int i = 0; i < labels.getLength(); i++) {
                var node = (org.w3c.dom.Element) labels.item(i);
                String id = node.getAttribute("id");
                var field = part(ui, id, Label.class);
                String key = node.getAttribute("text");
                field.setValue(key.isEmpty() ? Component.empty() : Component.translatable(key));
                boolean center = switch (id) {
                    case "title","status","source_name","elapsed","amount","config_title","caption" -> true;
                    default -> false;
                };
                int color = name.startsWith("holystone") ? 0xff404040 : switch (id) {
                    case "caption" -> 0xff774377;
                    case "amount" -> 0xff31586b;
                    case "source_name", "on", "off" -> 0xff635036;
                    default -> 0xff584737;
                };
                field.getTextStyle().textColor(color).textShadow(false).textWrap(TextWrap.ROLL)
                        .textAlignHorizontal(center ? Horizontal.CENTER : Horizontal.LEFT);
            }
            ui.select("item-slot", ItemSlot.class).forEach(s -> s.style(t -> t.background(IGuiTexture.EMPTY)));
            MachineInventory.align(ui, "inventory");
            ui.select("button", Button.class).forEach(b -> {
                b.noText().buttonStyle(t -> t.baseTexture(IGuiTexture.EMPTY)
                        .hoverTexture(IGuiTexture.EMPTY).pressedTexture(IGuiTexture.EMPTY));
                b.style(s -> s.background(IGuiTexture.EMPTY));
            });
            return ui;
        } catch (Exception ex) { throw new IllegalStateException("Cannot load " + name + " UI", ex); }
    }
    static <T> T part(UI ui, String id, Class<T> type) { return ui.selectId(id, type).findFirst().orElseThrow(); }
    static net.minecraft.network.chat.MutableComponent tr(String key, Object... args) { return Component.translatable(PREFIX + key, args); }

    // The display has one decimal place, with a half tick rounded up.
    static String seconds(int ticks) {
        long tenths = (ticks + 1L) / 2L;
        return tenths / 10 + "." + tenths % 10;
    }
    static String exactSeconds(int ticks) {
        return BigDecimal.valueOf(ticks).divide(BigDecimal.valueOf(20)).stripTrailingZeros().toPlainString();
    }
    static Component risk(double chance) {
        return tr("chance", BigDecimal.valueOf(chance).movePointRight(2).stripTrailingZeros().toPlainString() + "%");
    }
    static Component sourceRate(boolean needsSource) {
        return needsSource ? tr("per_second", PrimitiveExtractorEntity.SOURCE_COST * 20 / PrimitiveExtractorEntity.WORK_INTERVAL)
                : tr("no_source");
    }
    private static SpriteTexture art(String path) {
        return SpriteTexture.of("eotp_core:textures/gui/extractor/" + path + ".png");
    }
    static ModularUI open(BlockUIHolder holder) {
        var level = holder.player.level();
        var ui = layout("primitive_extractor");
        // LDLib2 supplies the state in the open packet. The block entity can arrive later
        // on the client after a dimension change. Always bind the same slots and sync keys.
        var existing = level.getBlockEntity(holder.pos);
        final PrimitiveExtractorEntity be;
        if (existing instanceof PrimitiveExtractorEntity loaded) be = loaded;
        else if (level.isClientSide) be = new PrimitiveExtractorEntity(holder.pos, holder.blockState);
        else return ModularUI.of(ui, holder.player);
        boolean client = level.isClientSide;
        var output = ui.select(".extractor_output", ItemSlot.class).findFirst().orElseThrow();
        output.bind(be.items, 0).style(s -> s.background(IGuiTexture.EMPTY));
        var fluid = part(ui, "tank", FluidSlot.class);
        fluid.bind(be.tank, 0).setCapacity(PrimitiveExtractorEntity.CAPACITY)
                .setAllowClickFilled(true).setAllowClickDrained(false)
                .slotStyle(s -> s.fillDirection(FillDirection.DOWN_TO_UP).slotOverlay(IGuiTexture.EMPTY))
                .style(s -> s.background(IGuiTexture.EMPTY).overlay(art("scale")));
        fluid.amountLabel.setDisplay(false);
        var amount = part(ui, "amount", Label.class);
        MachineUiSync.bind(ui, "stored_mb", Integer.class, 0, client, be.tank::getFluidAmount,
                n -> amount.setValue(Component.literal(String.format(java.util.Locale.ROOT, "%,d mB", n))));
        MachineUiSync.bind(ui, "is_fluid", Boolean.class, false, client, be::fluidDisplay, showFluid -> {
            ui.rootElement.style(s -> s.background(art(showFluid ? "fluid" : "item")));
            amount.setDisplay(showFluid);
            output.setDisplay(!showFluid);
            fluid.setDisplay(showFluid);
        });
        var icon = part(ui, "source_icon", UIElement.class);
        var name = part(ui, "source_name", Label.class);
        class MediumTip {
            double risk = -1;
            void refresh() {
                Component[] tips = risk < 0 ? new Component[]{name.getValue()}
                        : new Component[]{name.getValue(), ExtractorUI.risk(risk)};
                icon.style(s -> s.tooltips(tips));
                name.style(s -> s.tooltips(tips));
            }
        }
        var tip = new MediumTip();
        var below = holder.pos.below();
        MachineUiSync.bind(ui, "medium", String.class, "", client, () -> {
            var state = level.getBlockState(below);
            if (state.isAir()) return "";
            if (!state.getFluidState().isEmpty() && (be.current == null || be.current.input().right().isPresent()))
                return "f" + BuiltInRegistries.FLUID.getKey(state.getFluidState().getType());
            return "b" + BuiltInRegistries.BLOCK.getKey(state.getBlock());
        }, key -> {
            if (key.isEmpty()) { icon.setVisible(false); name.setValue(Component.empty()); tip.refresh(); return; }
            var id = ResourceLocation.parse(key.substring(1));
            icon.setVisible(true);
            if (key.charAt(0) == 'f') {
                var source = BuiltInRegistries.FLUID.get(id);
                icon.style(s -> s.background(new FluidStackTexture(source)));
                name.setValue(source.getFluidType().getDescription());
            } else {
                var source = BuiltInRegistries.BLOCK.get(id);
                icon.style(s -> s.background(new ItemStackTexture(new ItemStack(source))));
                name.setValue(source.getName());
            }
            tip.refresh();
        });
        var bar = part(ui, "progress", UIElement.class);
        var info = part(ui, "progress_info", UIElement.class);
        var elapsed = part(ui, "elapsed", Label.class);
        MachineUiSync.workTime(ui, client, () -> be.current == null ? 0 : be.cycle.ticks(),
                () -> be.current == null ? 0 : be.current.duration(), (ticks, total) -> {
            int width = total <= 0 ? 0 : Math.clamp(Math.round(48d * ticks / total), 0, 48);
            bar.setVisible(width > 0);
            if (width > 0) {
                bar.layout(s -> s.width(width));
                bar.style(s -> s.background(art("progress").setSprite(0, 0, width, 8)));
            }
            elapsed.setValue(total == 0 ? Component.empty() : tr("elapsed", seconds(ticks), exactSeconds(total)));
        });
        MachineUiSync.bind(ui, "break_chance", Double.class, -1d, client,
                () -> be.current == null ? -1d : be.current.breakChance(), value -> {
                    tip.risk = value;
                    tip.refresh();
                });
        MachineUiSync.bind(ui, "source_cost", Integer.class, -1, client,
                () -> be.current == null ? -1 : be.current.requiresSource() ? 1 : 0,
                value -> info.style(s -> s.tooltips(value < 0 ? new Component[0] : new Component[]{sourceRate(value == 1)})));
        var status = part(ui, "status", Label.class);
        MachineUiSync.bind(ui, "work_status", String.class, "waiting", client, be::statusKey,
                key -> {
                    status.setValue(tr(key));
                    status.getTextStyle().textColor(switch (key) {
                        case "running" -> 0xff804389;
                        case "waiting" -> 0xff584737;
                        default -> 0xff993e20;
                    });
                });
        new ExtractorConfigWindow(ui, holder, be);
        return ModularUI.of(ui, holder.player);
    }
    static boolean valid(BlockUIHolder holder, net.minecraft.world.level.block.entity.BlockEntity entity) {
        return !holder.player.level().isClientSide && holder.isStillValid(holder.player)
                && holder.player.level().getBlockEntity(holder.pos) == entity;
    }
}
