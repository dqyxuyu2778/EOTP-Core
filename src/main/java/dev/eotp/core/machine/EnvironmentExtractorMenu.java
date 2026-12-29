package dev.eotp.core.machine;
import appeng.menu.AEBaseMenu;
import appeng.menu.guisync.GuiSync;
import appeng.integration.modules.igtooltip.GridNodeState;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
public final class EnvironmentExtractorMenu extends AEBaseMenu {
    public final EnvironmentExtractorEntity host;
    @GuiSync(0) public int progress;
    @GuiSync(1) public int interval=100;
    @GuiSync(2) public int state;
    @GuiSync(3) public String biome="minecraft:plains";
    public EnvironmentExtractorMenu(MenuType<?> type,int id,Inventory inventory,EnvironmentExtractorEntity host){
        super(type,id,inventory,host);this.host=host;setupUpgrades(host.getUpgrades());createPlayerInventorySlots(inventory);
    }
    @Override public void broadcastChanges(){
        if(isServerSide()){
            progress=host.progress();interval=host.interval();state=GridNodeState.fromNode(host.getActionableNode()).ordinal();
            if(host.getLevel()!=null)biome=host.getLevel().getBiome(host.getBlockPos()).unwrapKey().orElseThrow().location().toString();
        }
        super.broadcastChanges();
    }
}
