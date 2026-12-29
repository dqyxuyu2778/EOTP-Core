package dev.eotp.core.compat;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.machine.*;
import appeng.api.integrations.igtooltip.*;
import appeng.integration.modules.igtooltip.blocks.GridNodeStateDataProvider;
/** One native AE state provider per block family, with distinct registration identities. */
public final class ExtractorTooltipProvider implements TooltipProvider {
 @Override public void registerCommon(CommonRegistration r){
  r.addBlockEntityData(EOTPCore.id("grid_node"),EnvironmentExtractorEntity.class,new GridNodeStateDataProvider());
  r.addBlockEntityData(EOTPCore.id("reformer_grid_node"),EnvironmentReformerEntity.class,new GridNodeStateDataProvider());
 }
 @Override public void registerClient(ClientRegistration r){
  r.addBlockEntityBody(EnvironmentExtractorEntity.class,EnvironmentExtractorBlock.class,EOTPCore.id("grid_node"),new GridNodeStateDataProvider());
  r.addBlockEntityBody(EnvironmentReformerEntity.class,EnvironmentReformerBlock.class,EOTPCore.id("reformer_grid_node"),new GridNodeStateDataProvider());
 }
}
