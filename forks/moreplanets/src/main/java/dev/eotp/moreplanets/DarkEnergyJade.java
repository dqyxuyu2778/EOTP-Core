package dev.eotp.moreplanets;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

/** Port of the More Planets Waila ProduceTime readout. Only requested for a targeted core. */
@WailaPlugin
public final class DarkEnergyJade implements IWailaPlugin {
    @Override public void register(IWailaCommonRegistration common) {
        common.registerBlockDataProvider(Timer.INSTANCE, IndependentContent.Core.class);
    }
    @Override public void registerClient(IWailaClientRegistration client) {
        client.registerBlockComponent(Timer.INSTANCE, IndependentContent.CoreBlock.class);
    }

    private enum Timer implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;
        @Override public ResourceLocation getUid() { return IndependentContent.id("dark_energy_timer"); }
        @Override public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof IndependentContent.Core core && core.remainingTicks() > 0) {
                tag.putInt("moreplanets:produce_time",core.remainingTicks());
            }
        }
        @Override public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            int ticks = accessor.getServerData().getInt("moreplanets:produce_time");
            if (ticks <= 0) return;
            int seconds = (ticks+19)/20;
            tooltip.add(Component.translatable("gui.moreplanets.transform_remaining",
                    String.format(java.util.Locale.ROOT,"%d:%02d",seconds/60,seconds%60)));
        }
    }
}
