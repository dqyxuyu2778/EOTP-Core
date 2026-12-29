package dev.eotp.core.machine;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.storage.BiomeKey;
import appeng.api.config.Actionable;
import appeng.api.networking.*;
import appeng.api.networking.security.IActionSource;
import appeng.api.upgrades.*;
import appeng.api.util.AECableType;
import appeng.core.definitions.AEItems;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class EnvironmentExtractorEntity extends BlockEntity implements appeng.me.helpers.IGridConnectedBlockEntity,IUpgradeableObject {
    private IManagedGridNode node;
    private CompoundTag nodeData=new CompoundTag();
    private boolean destroyed;
    private int progress;
    private final IUpgradeInventory upgrades;
    public EnvironmentExtractorEntity(BlockPos pos,BlockState state){
        super(EOTPCore.EXTRACTOR_ENTITY.get(),pos,state);
        upgrades=UpgradeInventories.forMachine(state.getBlock().asItem(),4,this::setChanged);
        node=createNode();
    }
    private IManagedGridNode createNode(){return GridHelper.createManagedNode(this,(EnvironmentExtractorEntity be,IGridNode n)->be.setChanged()).setInWorldNode(true).setFlags(GridFlags.REQUIRE_CHANNEL).setIdlePowerUsage(2).setVisualRepresentation(getBlockState().getBlock().asItem());}
    public static int intervalForCards(int cards) {
        return switch (Math.clamp(cards, 0, 4)) {
            case 0 -> 100;
            case 1 -> 70;
            case 2 -> 40;
            case 3 -> 20;
            default -> 10;
        };
    }
    public int interval(){return intervalForCards(upgrades.getInstalledUpgrades(AEItems.SPEED_CARD));}
    public int progress(){return progress;}
    public static void tick(Level level,BlockPos pos,BlockState state,EnvironmentExtractorEntity be){
        if(!be.node.isActive()){if(be.progress!=0){be.progress=0;be.setChanged();}return;}
        if(++be.progress<be.interval())return;
        be.progress=0;
        var id=level.getBiome(pos).unwrapKey().orElseThrow().location();
        var grid=be.node.getGrid();
        if(grid!=null)grid.getStorageService().getInventory().insert(new BiomeKey(id),1,Actionable.MODULATE,IActionSource.ofMachine(be));
        be.setChanged();
    }
    public void insertCard(Player player,ItemStack held){
        for(int i=0;i<upgrades.size();i++)if(upgrades.getStackInSlot(i).isEmpty()){
            upgrades.setItemDirect(i,held.copyWithCount(1));if(!player.getAbilities().instabuild)held.shrink(1);progress=0;setChanged();break;
        }
        status(player);
    }
    public void interact(Player player){
        if(player.isShiftKeyDown())for(int i=upgrades.size()-1;i>=0;i--)if(!upgrades.getStackInSlot(i).isEmpty()){
            var stack=upgrades.getStackInSlot(i).copy();upgrades.setItemDirect(i,ItemStack.EMPTY);
            if(!player.addItem(stack))player.drop(stack,false);progress=0;setChanged();break;
        }
        status(player);
    }
    private void status(Player player){player.displayClientMessage(Component.translatable("eotp_core.extractor.status",interval(),upgrades.getInstalledUpgrades(AEItems.SPEED_CARD),node.isActive()?Component.translatable("eotp_core.online"):Component.translatable("eotp_core.offline")),true);}
    @Override public IUpgradeInventory getUpgrades(){return upgrades;}
    @Override public IManagedGridNode getMainNode(){return node;}
    @Override public IGridNode getGridNode(Direction side){return node.getNode();}
    @Override public IGridNode getActionableNode(){return node.getNode();}
    @Override public AECableType getCableConnectionType(Direction side){return AECableType.SMART;}
    @Override public void setOwner(Player player){node.setOwningPlayer(player);}
    @Override public void saveChanges(){setChanged();}
    @Override public void onLoad(){super.onLoad();if(destroyed){node=createNode();node.loadFromNBT(nodeData);destroyed=false;}GridHelper.onFirstTick(this,be->{if(!be.isRemoved()&&!be.node.isReady())be.node.create(be.level,be.worldPosition);});}
    private void destroyNode(){if(!destroyed){node.saveToNBT(nodeData);node.destroy();destroyed=true;}}
    @Override public void setRemoved(){destroyNode();super.setRemoved();}
    @Override public void onChunkUnloaded(){destroyNode();super.onChunkUnloaded();}
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider registries){super.saveAdditional(tag,registries);if(node.isReady())node.saveToNBT(nodeData);if(nodeData.contains("gn"))tag.put("gn",nodeData.getCompound("gn").copy());tag.putInt("Progress",progress);upgrades.writeToNBT(tag,"upgrades",registries);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider registries){super.loadAdditional(tag,registries);nodeData=tag.copy();if(!destroyed)node.loadFromNBT(tag);upgrades.readFromNBT(tag,"upgrades",registries);progress=Math.clamp(tag.getInt("Progress"),0,interval()-1);}
}
