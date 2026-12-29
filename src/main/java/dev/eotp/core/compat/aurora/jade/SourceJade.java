package dev.eotp.core.compat.aurora.jade;

import java.util.function.Predicate;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.EOTPCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.fml.ModList;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/** One Jade registration for every Ars source capability, including sided and proxied stores. */
@WailaPlugin
public final class SourceJade implements IWailaPlugin {
    static final String KEY = "eotp_source_storage";
    static final ResourceLocation UID = EOTPCore.id("source_storage");

    @Override public void register(IWailaCommonRegistration registry) {
        if (ModList.get().isLoaded("ars_nouveau")) registry.registerBlockDataProvider(Data.INSTANCE, Block.class);
    }

    @Override public void registerClient(IWailaClientRegistration registry) {
        if (ModList.get().isLoaded("ars_nouveau")) registry.registerBlockComponent(Display.INSTANCE, Block.class);
    }

    // Port-specific providers own their data and visibility settings.
    private static volatile Predicate<BlockEntity> dedicated = ignored -> false;

    public static void dedicatedProviders(Predicate<BlockEntity> handles) {
        dedicated = java.util.Objects.requireNonNull(handles);
    }

    enum Data implements IServerDataProvider<BlockAccessor> {
        INSTANCE;
        @Override public ResourceLocation getUid() { return UID; }

        @Override public boolean shouldRequestData(BlockAccessor a) {
            var be = a.getBlockEntity();
            return !dedicated.test(be) && SourceTargets.matches(a.getBlock(), be);
        }

        @Override public void appendServerData(CompoundTag out, BlockAccessor a) {
            var level = a.getLevel();
            var pos = a.getPosition();
            if (!level.isLoaded(pos)) return;
            var be = a.getBlockEntity();
            if (dedicated.test(be)) return;
            var state = a.getBlockState();
            var rows = SourceProbe.read(be, side ->
                    level.getCapability(CapabilityRegistry.SOURCE_CAPABILITY, pos, state, be, side));
            if (rows.isEmpty()) return;
            var list = new ListTag();
            for (var row : rows) list.add(row.save());
            out.put(KEY, list);
        }
    }

    private enum Display implements IBlockComponentProvider {
        INSTANCE;
        @Override public ResourceLocation getUid() { return UID; }

        @Override public void appendTooltip(ITooltip tip, BlockAccessor a, IPluginConfig config) {
            var data = a.getServerData();
            if (!data.contains(KEY, Tag.TAG_LIST)) return;
            var rows = data.getList(KEY, Tag.TAG_COMPOUND);
            for (int i = 0; i < rows.size(); ++i) {
                var row = SourceReading.load(rows.getCompound(i));
                if (row != null) SourceBars.add(tip, row, i);
            }
        }
    }
}
