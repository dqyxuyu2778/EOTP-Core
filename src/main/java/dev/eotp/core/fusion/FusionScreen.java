package dev.eotp.core.fusion;

import dev.eotp.core.machine.MachineItemHints;
import dev.eotp.core.machine.MachineInventory;
import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.BlockUIHolder;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import dev.eotp.core.machine.MachineUiSync;
import java.util.ArrayList;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/** The side banks mirror world injectors. They are never additional container slots. */
final class FusionScreen {
    final BlockUIHolder holder;
    private final FusionCore core;
    private final UI ui;
    String status = "empty";
    int progress;
    List<ItemStack> sides = List.of();
    ItemStack preview = ItemStack.EMPTY, hoveredSide = ItemStack.EMPTY;

    static Component text(String id, Object... args) {
        return Component.translatable("gui.eotp_core.fusion." + id, args);
    }
    static ModularUI open(BlockUIHolder holder) {
        return new FusionScreen(holder).create();
    }
    private FusionScreen(BlockUIHolder holder) {
        this.holder = holder;
        var world = holder.player.level();
        // A client may receive the menu before the block entity update. Slot data comes from the server.
        core = world.getBlockEntity(holder.pos) instanceof FusionCore target ? target
                : new FusionCore(holder.pos, FusionMachines.CORE.get().defaultBlockState());
        try (var stream = FusionScreen.class.getResourceAsStream("/assets/eotp_core/ui/fusion.xml")) {
            ui = UI.of(DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(stream));
        } catch (Exception e) {
            throw new IllegalStateException("Could not load the fusion panel",e);
        }
    }
    private ItemSlot bind(String key, Slot slot) {
        var element = ui.selectId(key,ItemSlot.class).findFirst().orElseThrow();
        element.bind(slot).style(s -> s.background(IGuiTexture.EMPTY));
        return element;
    }
    private boolean valid() {
        return !core.isRemoved() && holder.isStillValid(holder.player)
                && holder.player.level().getBlockEntity(holder.pos) == core;
    }
    private void inventory() {
        MachineInventory.align(ui, "inventory");
    }
    private void phase(String value) {
        if (value.isEmpty()) return;
        int split = value.indexOf(':');
        status = split < 0 ? value : value.substring(0,split);
        progress = split < 0 ? 0 : Integer.parseInt(value.substring(split+1));
    }
    private void bank(CompoundTag tag) {
        if (!holder.player.level().isClientSide) return;
        var registry = holder.player.registryAccess();
        var items = new ArrayList<ItemStack>();
        var list = tag.getList("Sides",Tag.TAG_COMPOUND);
        for (int i=0; i<Math.min(FusionLayout.MATERIAL_LIMIT,list.size()); i++)
            items.add(ItemStack.parseOptional(registry,list.getCompound(i)));
        int previousWidth = FusionLayout.screenWidth(sides.size());
        sides = List.copyOf(items);
        hoveredSide = ItemStack.EMPTY;
        preview = ItemStack.parseOptional(registry,tag.getCompound("Preview"));
        if (previousWidth != FusionLayout.screenWidth(sides.size())) {
            int inset = FusionLayout.margin(sides.size());
            ui.rootElement.layout(l -> l.width(FusionLayout.screenWidth(sides.size())));
            element("injectors").layout(l -> l.width(162 + 2 * inset));
            element("catalyst").layout(l -> l.left(79 + inset));
            element("eotp_fusion_recipe_preview").layout(l -> l.left(78 + inset));
            element("output").layout(l -> l.left(79 + inset));
            element("craft").layout(l -> l.left(FusionLayout.CRAFT_X + inset));
            element("inventory").layout(l -> l.left(FusionLayout.INVENTORY_X + inset));
            FusionPanel.refit(ui.rootElement.getModularUI());
        }
    }
    private UIElement element(String id) {
        return ui.selectId(id,UIElement.class).findFirst().orElseThrow();
    }
    boolean showsPreview() {
        return !preview.isEmpty() && ("ready".equals(status) || "mix".equals(status) || "charge".equals(status));
    }
    private ModularUI create() {
        var client = holder.player.level().isClientSide();
        bind("catalyst",new SlotItemHandler(core.items,0,0,0) {
            private boolean writable() {
                return client ? !"charge".equals(status) && !"mix".equals(status) : valid() && !core.running();
            }
            @Override public boolean mayPlace(ItemStack stack) { return writable() && super.mayPlace(stack); }
            @Override public boolean mayPickup(Player player) { return writable() && super.mayPickup(player); }
        });
        bind("output",new SlotItemHandler(core.items,1,0,0));
        inventory();
        var craft = ui.selectId("craft",Button.class).findFirst().orElseThrow();
        craft.noText().buttonStyle(s -> s.baseTexture(IGuiTexture.EMPTY)
                .hoverTexture(IGuiTexture.EMPTY).pressedTexture(IGuiTexture.EMPTY));
        craft.style(s -> s.background(IGuiTexture.EMPTY));
        craft.setOnServerClick(event -> {
            if (holder.player instanceof ServerPlayer && valid()) core.fusionControl().start();
        });
        MachineUiSync.bind(ui,"fusion_phase",String.class,"",client,core::view,this::phase);
        MachineUiSync.bind(ui,"fusion_injectors",CompoundTag.class,new CompoundTag(),client,core::bankView,this::bank);
        if (client) {
            ui.rootElement.style(s -> s.background(new FusionPanel(this)));
            MachineItemHints.preview(ui.selectId("injectors",UIElement.class).findFirst().orElseThrow(), () -> hoveredSide);
            MachineItemHints.preview(ui.selectId("eotp_fusion_recipe_preview",UIElement.class).findFirst().orElseThrow(),
                    () -> showsPreview() ? preview : ItemStack.EMPTY);
        }
        return ModularUI.of(ui,holder.player);
    }
}
