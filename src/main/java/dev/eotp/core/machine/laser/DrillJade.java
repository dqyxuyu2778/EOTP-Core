package dev.eotp.core.machine.laser;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.jade.WorkBar;
import dev.eotp.core.compat.jade.WorkReading;
import dev.eotp.core.compat.jade.WorkTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.fluid.JadeFluidObject;
import snownee.jade.api.ui.IElementHelper;

/** The anchor and each formed part point at the same work cycle. No second universal bar. */
@WailaPlugin
public final class DrillJade implements IWailaPlugin {
    private static final String KEY = "eotp_core:fluid_laser_drill_progress";
    private static final ResourceLocation UID = EOTPCore.id("fluid_laser_drill_progress");

    @Override public void register(IWailaCommonRegistration reg) {
        reg.registerBlockDataProvider(Data.INSTANCE, DrillEntity.class);
        reg.registerBlockDataProvider(Data.INSTANCE, DrillPart.Member.class);
    }
    @Override public void registerClient(IWailaClientRegistration reg) {
        reg.registerBlockComponent(Display.INSTANCE, FluidLaserDrill.class);
        reg.registerBlockComponent(Display.INSTANCE, DrillPart.class);
    }

    static WorkReading sample(int status, int ticks, int total, boolean loaded) {
        if (total < 1 || ticks < 0 || ticks > total) return null;
        var state = switch (status) {
            case 3, 4 -> WorkReading.State.RUNNING;
            case 5 -> WorkReading.State.BLOCKED;
            case 8 -> WorkReading.State.POWER;
            default -> null;
        };
        return state == null ? null : new WorkReading(ticks,total,loaded ? state : WorkReading.State.PAUSED);
    }

    private enum Data implements IServerDataProvider<BlockAccessor> {
        INSTANCE;
        @Override public ResourceLocation getUid() { return UID; }
        @Override public void appendServerData(CompoundTag data, BlockAccessor a) {
            var part = a.getBlockEntity();
            var drill = part instanceof DrillPart.Member member ? member.owner()
                    : part instanceof DrillEntity anchor ? anchor : null;
            if (drill == null || drill.isRemoved() || !drill.isBound() || drill.duration <= 0) return;
            var pos = drill.getBlockPos();
            var row = sample(drill.status,drill.cycle.ticks(),drill.duration,
                    a.getLevel().hasChunksAt(pos,pos.offset(4,0,4)));
            if (row == null) return;
            var value = row.save();
            var fluid = drill.selectedFluid();
            if (fluid != null) value.putString("fluid",fluid.toString());
            data.put(KEY,value);
        }
    }

    private enum Display implements IBlockComponentProvider {
        INSTANCE;
        @Override public ResourceLocation getUid() { return UID; }
        @Override public void appendTooltip(ITooltip tip, BlockAccessor a, IPluginConfig config) {
            var tag = a.getServerData().getCompound(KEY);
            var row = WorkReading.read(tag);
            if (row == null) return;
            var id = ResourceLocation.tryParse(tag.getString("fluid"));
            var fluid = id == null ? Fluids.EMPTY : BuiltInRegistries.FLUID.getOptional(id).orElse(Fluids.EMPTY);
            // Only display the existing roll. Never roll or simulate another output from Jade.
            var fill = fluid == Fluids.EMPTY ? WorkTexture.tinted(0x83ccb6)
                    : IElementHelper.get().fluid(JadeFluidObject.of(fluid));
            WorkBar.add(tip,UID,row,fill);
        }
    }
}
