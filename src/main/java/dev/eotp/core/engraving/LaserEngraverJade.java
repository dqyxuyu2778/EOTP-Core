package dev.eotp.core.engraving;

import appeng.api.integrations.igtooltip.TooltipBuilder;
import appeng.api.integrations.igtooltip.TooltipContext;
import appeng.integration.modules.igtooltip.TooltipIds;
import appeng.integration.modules.igtooltip.blocks.GridNodeStateDataProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Both engravers use AEBasePoweredBlockEntity's native grid data. Keep Jade's FE bar as well:
 *  AE2's default Jade body adapter removes it on machines that only use AE. */
@WailaPlugin
public final class LaserEngraverJade implements IWailaPlugin {
    @Override public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(new Status(), LaserEngraver.class);
    }

    private static final class Status implements IBlockComponentProvider {
        private static final GridNodeStateDataProvider STATE = new GridNodeStateDataProvider();
        @Override public ResourceLocation getUid() { return TooltipIds.GRID_NODE_STATE; }

        @Override public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (!(accessor.getBlockEntity() instanceof LaserEngraverEntity machine)) return;
            var ctx = new TooltipContext(accessor.getServerData(), accessor.getHitResult().getLocation(), accessor.getPlayer());
            STATE.buildTooltip(machine, ctx, new TooltipBuilder() {
                @Override public void addLine(Component line) { tooltip.add(line); }
                @Override public void addLine(Component line, ResourceLocation id) { tooltip.add(line, id); }
            });
        }
    }
}
