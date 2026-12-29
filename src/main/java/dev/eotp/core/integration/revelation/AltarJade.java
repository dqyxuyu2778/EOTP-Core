package dev.eotp.core.integration.revelation;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.jade.WorkBar;
import dev.eotp.core.compat.jade.WorkReading;
import dev.eotp.core.compat.jade.WorkTexture;
import dev.latvian.mods.kubejs.block.entity.KubeBlockEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/** Reads only the running server job on the central altar. No recipe scan or pedestal lookup. */
@WailaPlugin
public final class AltarJade implements IWailaPlugin {
    static final String KEY = "eotp_core:holystone_ritual_progress";
    private static final ResourceLocation UID = EOTPCore.id("holystone_ritual_progress");
    @Override public void register(IWailaCommonRegistration reg) {
        reg.registerBlockDataProvider(Data.INSTANCE, RitualAltarBlock.class);
    }
    @Override public void registerClient(IWailaClientRegistration reg) {
        reg.registerBlockComponent(Display.INSTANCE, RitualAltarBlock.class);
    }

    static CompoundTag sample(CompoundTag data, long now) {
        var key = data.contains(RevelationAltar.FILM,Tag.TAG_COMPOUND)
                ? RevelationAltar.FILM : RevelationAltar.ACTIVE;
        if (!data.contains(key,Tag.TAG_COMPOUND)) return null;
        var job = data.getCompound(key);
        long start = job.getLong("start");
        int duration = job.getInt("duration");
        if (!job.contains("start",Tag.TAG_LONG) || start < 0 || duration < 1 ||
                duration > Integer.MAX_VALUE - RitualLogic.WINDUP || now < 0) return null;
        int rgb = switch (job.getString("action")) {
            case "reveal" -> 0xcfb0ff;
            case "summon" -> 0xffce8d;
            case "item", "block" -> 0x93dbff;
            default -> 0;
        };
        if (rgb == 0) return null;
        // The stored start is the end of the initial rays. Match the clock used by AltarPanel.
        int total = RitualLogic.WINDUP + duration;
        int done = (int)Math.clamp(now - start, -(long)RitualLogic.WINDUP, (long)duration) + RitualLogic.WINDUP;
        var state = done == total ? WorkReading.State.FINISHING : WorkReading.State.RUNNING;
        var sample = new WorkReading(done,total,state).save();
        sample.putInt("rgb",rgb);
        return sample;
    }

    private enum Data implements IServerDataProvider<BlockAccessor> {
        INSTANCE;
        @Override public ResourceLocation getUid() { return UID; }
        @Override public void appendServerData(CompoundTag data, BlockAccessor a) {
            if (!(a.getBlockEntity() instanceof KubeBlockEntity be) || be.isRemoved()) return;
            var row = sample(be.data,a.getLevel().getGameTime());
            if (row != null) data.put(KEY,row);
        }
    }

    private enum Display implements IBlockComponentProvider {
        INSTANCE;
        @Override public ResourceLocation getUid() { return UID; }
        @Override public void appendTooltip(ITooltip tip, BlockAccessor a, IPluginConfig config) {
            var tag = a.getServerData().getCompound(KEY);
            var row = WorkReading.read(tag);
            if (row != null) WorkBar.add(tip,UID,row,WorkTexture.tinted(tag.getInt("rgb")));
        }
    }
}
