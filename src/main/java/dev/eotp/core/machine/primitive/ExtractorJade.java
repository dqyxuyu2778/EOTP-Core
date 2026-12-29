package dev.eotp.core.machine.primitive;

import dev.eotp.core.EOTPCore;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.ui.BoxStyle;
import snownee.jade.api.ui.IElementHelper;

@WailaPlugin
public final class ExtractorJade implements IWailaPlugin {
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Progress.INSTANCE, PrimitiveExtractorEntity.class);
    }
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Progress.INSTANCE, PrimitiveExtractor.class);
    }
    private enum Progress implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;
        public ResourceLocation getUid() { return EOTPCore.id("primitive_extractor_progress"); }
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            if (accessor.getBlockEntity() instanceof PrimitiveExtractorEntity machine && machine.current != null) {
                tag.putInt("extractorTicks", machine.cycle.ticks());
                tag.putInt("extractorDuration", machine.current.duration());
                tag.putString("extractorStatus", machine.statusKey());
            }
        }
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            var tag = accessor.getServerData();
            int duration = tag.getInt("extractorDuration");
            if (duration < 1) return;
            float progress = Math.clamp((float) tag.getInt("extractorTicks") / duration, 0f, 1f);
            var state = Component.translatable("gui.eotp_core.extractor." + tag.getString("extractorStatus"));
            var caption = state.append(" " + (int) (100 * progress) + "%");
            var elements = IElementHelper.get();
            tooltip.add(elements.progress(progress, caption, elements.progressStyle().color(0xff638eaa),
                    BoxStyle.getNestedBox(), false));
        }
    }
}
