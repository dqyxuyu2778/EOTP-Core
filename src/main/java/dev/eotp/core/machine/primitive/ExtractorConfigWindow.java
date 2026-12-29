package dev.eotp.core.machine.primitive;

import dev.eotp.core.machine.MachineUiSync;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.BlockUIHolder;
import com.lowdragmc.lowdraglib2.gui.sync.rpc.RPCEventBuilder;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import net.minecraft.core.Direction;

final class ExtractorConfigWindow {
    private static final Direction[] SIDES = Direction.values();
    private static final int MASTER = 64;
    private final UI contents = ExtractorUI.layout("primitive_extractor_config");
    private final SideConfigDialog window = new SideConfigDialog(contents, "extractor", PrimitiveExtractor.ITEM.toStack());

    ExtractorConfigWindow(UI main, BlockUIHolder holder, PrimitiveExtractorEntity machine) {
        // Register the RPC once per menu; opening/closing a client dialog never reorders server widgets.
        var command = main.rootElement.addRPCEvent(RPCEventBuilder.simple(Integer.class, (Integer index) -> {
            if (!ExtractorUI.valid(holder, machine)) return;
            if (index == MASTER) machine.toggleEject();
            else if (index >= 0 && index < SIDES.length) machine.toggleSide(SIDES[index]);
        }));
        var master = ExtractorUI.part(contents, "master", Button.class);
        master.setOnClick(e -> command.send(MASTER));
        for (Direction side : SIDES) {
            var b = ExtractorUI.part(contents, side.getName(), Button.class);
            b.setOnClick(e -> command.send(side.ordinal()));
        }
        MachineUiSync.bind(main, "extractor_faces", Integer.class, 63, holder.player.level().isClientSide,
                () -> machine.sideMask | (machine.autoEject ? MASTER : 0), this::refresh);
        ExtractorUI.part(main, "tab", Button.class).noText()
                .setOnClick(e -> window.show(main)).style(s -> s.tooltips(ExtractorUI.tr("configure")));
    }

    private void refresh(int flags) {
        boolean enabled = (flags & MASTER) != 0;
        window.master(enabled);
        for (var side : SIDES) {
            boolean on = (flags & (1 << side.ordinal())) != 0;
            window.face(side, on ? "face_on" : "face_off", ExtractorUI.tr(on ? "on" : "off"), !on);
        }
    }
}
