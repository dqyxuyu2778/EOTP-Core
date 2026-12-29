package dev.eotp.core.machine.laser;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.BlockUIHolder;
import dev.eotp.core.machine.MachineUiSync;
import com.lowdragmc.lowdraglib2.gui.texture.ColorRectTexture;
import com.lowdragmc.lowdraglib2.gui.ui.*;
import com.lowdragmc.lowdraglib2.gui.ui.elements.TextElement;
import net.minecraft.network.chat.Component;

final class DrillUI {
    static ModularUI open(BlockUIHolder holder) {
        var root=new UIElement();
        root.layout(style->style.width(164).height(113).paddingAll(9))
            .style(style->style.background(new ColorRectTexture(0xff404652)));
        var ui=UI.of(root);
        line(root).setText(FluidLaserDrill.title());
        var state=line(root); var progress=line(root); var tank=line(root); var lens=line(root); var power=line(root);
        var level = holder.player.level();
        boolean client = level.isClientSide;
        var drill = level.getBlockEntity(holder.pos) instanceof DrillEntity be ? be : null;
        MachineUiSync.bind(ui, "status", Integer.class, 0, client,
                () -> drill == null || drill.isRemoved() ? 0 : drill.status,
                value -> state.setText(Component.translatable("gui.eotp_core.drill.status." + value)));
        MachineUiSync.workTime(ui, client, () -> drill == null ? 0 : drill.cycle.ticks(),
                () -> drill == null ? 0 : drill.duration,
                (ticks, total) -> progress.setText(Component.translatable("gui.eotp_core.drill.progress", ticks, total)));
        MachineUiSync.bind(ui, "energy", Integer.class, 0, client,
                () -> drill == null ? 0 : drill.battery.getEnergyStored(),
                value -> power.setText(Component.literal(value + " / " + DrillEntity.MAX_ENERGY + " FE")));
        MachineUiSync.bind(ui, "fluid", Integer.class, 0, client,
                () -> drill == null || drill.isRemoved() ? 0 : drill.fluidAmount(),
                value -> tank.setText(Component.translatable("gui.eotp_core.drill.output", value, DrillEntity.CAPACITY)));
        MachineUiSync.bind(ui, "lens", String.class, "minecraft:air", client, () -> {
            var installed = LaserDrillStructure.lensState(level, holder.pos);
            return installed.is(LaserDrillStructure.GLASS)
                    ? net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(installed.getBlock()).toString() : "minecraft:air";
        }, id -> {
            var label=switch(id){
                case "minecraft:glass" -> Component.translatable("gui.eotp_core.drill.clear_lens");
                case "minecraft:air" -> Component.translatable("gui.eotp_core.drill.no_lens");
                default -> net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse(id)).getName();
            };
            lens.setText(Component.translatable("gui.eotp_core.drill.installed_lens",label));
        });
        return ModularUI.of(ui,holder.player);
    }
    private static TextElement line(UIElement root){
        var line=new TextElement();line.layout(s->s.height(15));
        line.textStyle(s->s.fontSize(9).textColor(0xffffffff));root.addChild(line);return line;
    }
}
