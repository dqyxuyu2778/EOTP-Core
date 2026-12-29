package dev.eotp.core.machine.primitive;

import dev.eotp.core.machine.MachineUiSync;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.BlockUIHolder;
import com.lowdragmc.lowdraglib2.gui.sync.rpc.RPCEventBuilder;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.texture.SpriteTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;

final class PackerUI {
    private static final String[] MODES = {"disabled", "input", "output", "both"};

    static ModularUI open(BlockUIHolder holder) {
        UI main = ExtractorUI.layout("holystone_packer");
        // LDLib2 supplies the state in the open packet. The block entity can arrive later
        // on the client after a dimension change. Always bind the same slots and sync keys.
        var existing = holder.player.level().getBlockEntity(holder.pos);
        final HolystonePackerEntity machine;
        if (existing instanceof HolystonePackerEntity loaded) machine = loaded;
        else if (holder.player.level().isClientSide) machine = new HolystonePackerEntity(holder.pos, holder.blockState);
        else return ModularUI.of(main, holder.player);
        for (int slot = 0; slot < 2; slot++) {
            var widget = ExtractorUI.part(main, slot == 0 ? "input" : "output", ItemSlot.class);
            widget.bind(machine.items, slot).style(s -> s.background(IGuiTexture.EMPTY));
        }
        var recipes = ExtractorUI.part(main, "recipes", Button.class);
        MachineUiSync.bind(main, "packer_arrow", Boolean.class, false, holder.player.level().isClientSide,
                () -> machine.items.getStackInSlot(0).getCount() >= 9 || !machine.items.getStackInSlot(1).isEmpty(),
                ready -> recipes.style(s -> s.background(ready
                        ? SpriteTexture.of("eotp_core:textures/gui/holystone_packer/ready.png") : IGuiTexture.EMPTY)));
        if (holder.player.level().isClientSide && net.neoforged.fml.ModList.get().isLoaded("jei")) {
            recipes.setOnClick(e -> PackerJei.show()).style(s -> s.tooltips(Component.translatable("gui.eotp_core.packer.recipes")));
        }
        UI config = ExtractorUI.layout("holystone_packer_config");
        var window = new SideConfigDialog(config, "holystone_packer", HolystonePacker.ITEM.toStack());
        var command = main.rootElement.addRPCEvent(RPCEventBuilder.simple(Integer.class, (Integer action) -> {
            if (ExtractorUI.valid(holder, machine)) machine.configure(action);
        }));
        var tab = ExtractorUI.part(main, "tab", Button.class);
        tab.noText().setOnClick(e -> window.show(main)).style(s -> s.background(IGuiTexture.EMPTY)
                .tooltips(Component.translatable("gui.eotp_core.packer.configure")));
        var master = ExtractorUI.part(config, "master", Button.class);
        master.setOnClick(e -> command.send(HolystonePackerEntity.AUTO));
        for (var face : Direction.values()) {
            ExtractorUI.part(config, face.getName(), Button.class).setOnClick(e -> command.send(face.ordinal()));
        }
        MachineUiSync.bind(main, "packer_sides", Integer.class, 0, holder.player.level().isClientSide,
                machine::settings, flags -> {
            window.master((flags & HolystonePackerEntity.AUTO) != 0);
            for (var face : Direction.values()) {
                String mode = MODES[(flags >> (face.ordinal() * 2)) & 3];
                window.face(face, mode, Component.translatable("gui.eotp_core.packer." + mode), false);
            }
        });
        return ModularUI.of(main, holder.player);
    }
}
