package dev.eotp.core.packaged;
import appeng.api.config.*;
import appeng.api.features.IPlayerRegistry;
import appeng.api.networking.*;
import appeng.api.networking.security.*;
import appeng.api.stacks.AEItemKey;
import appeng.api.storage.StorageHelper;
import appeng.api.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import thelm.packagedauto.api.*;
import thelm.packagedauto.block.PackagedAutoBlocks;
import thelm.packagedauto.block.entity.*;
import thelm.packagedauto.energy.EnergyStorage;
import thelm.packagedauto.util.MiscHelper;
import java.util.*;

/** PackagedAuto's machine/energy/network conventions adapted only for AoA's ten inputs. */
public final class InfusionCrafterEntity extends BaseBlockEntity implements IPackageCraftingMachine,
        IInWorldGridNodeHost,IGridNodeListener<InfusionCrafterEntity>,IActionHost {
    public boolean working;
    public int remainingProgress;
    private InfusionPackageInfo currentRecipe;
    private IManagedGridNode node;
    private boolean firstTick=true;
    private final IActionSource source=IActionSource.ofMachine(this);
    public InfusionCrafterEntity(BlockPos pos,BlockState state){
        super(PackagedInfusionContent.ENTITY.get(),pos,state);
        setItemHandler(new InfusionInventory(this));
        setEnergyStorage(new EnergyStorage(this,CrafterBlockEntity.energyCapacity));
    }
    protected Component getDefaultName(){return Component.translatable("block.eotp_core.packaged_infusion_crafter");}
    public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sync(false);return new InfusionCrafterMenu(id,inventory,this);}
    public boolean isBusy(){return working||!itemHandler.getStacks().subList(0,10).stream().allMatch(ItemStack::isEmpty);}
    public boolean acceptPackage(IPackageRecipeInfo info,List<ItemStack> stacks,Direction side){
        if(isBusy()||!(info instanceof InfusionPackageInfo original)||!original.isValid()||level==null)return false;
        // Resolve against the current recipe manager so a data reload cannot execute a stale recipe.
        var recipe=new InfusionPackageInfo(original.id(),original.matrixItems());
        if(!recipe.isValid()||!recipe.recipe().matches(recipe.matrix(),level))return false;
        var actual=MiscHelper.INSTANCE.condenseStacks(stacks);
        var expected=recipe.getInputs();
        if(actual.size()!=expected.size()||expected.stream().anyMatch(e->actual.stream().noneMatch(a->ItemStack.matches(a,e))))return false;
        var output=recipe.output();var existing=itemHandler.getStackInSlot(10);
        if(!existing.isEmpty()&&(!ItemStack.isSameItemSameComponents(existing,output)||existing.getCount()+output.getCount()>output.getMaxStackSize()))return false;
        currentRecipe=recipe;working=true;remainingProgress=CrafterBlockEntity.energyReq;
        var matrix=recipe.matrixItems();for(int i=0;i<10;i++)itemHandler.setStackInSlot(i,matrix.get(i));
        setChanged();return true;
    }
    public void tick(){
        if(level==null||level.isClientSide)return;
        if(firstTick){firstTick=false;getMainNode().create(level,worldPosition);}
        if(working){
            int used=energyStorage.extractEnergy(Math.min(CrafterBlockEntity.energyUsage,remainingProgress),false);
            remainingProgress-=used;if(used>0)setChanged();
            if(remainingProgress<=0){finishProcess();ejectItems();}
        }
        var battery=itemHandler.getStackInSlot(11).getCapability(Capabilities.EnergyStorage.ITEM);
        if(battery!=null){int request=Math.min(energyStorage.getMaxReceive(),energyStorage.getMaxEnergyStored()-energyStorage.getEnergyStored());energyStorage.receiveEnergy(battery.extractEnergy(request,false),false);}
        if(level.getGameTime()%Math.max(1,CrafterBlockEntity.refreshInterval)==0){ejectItems();if(CrafterBlockEntity.drawMEEnergy)chargeMEEnergy();}
        energyStorage.updateIfChanged();
    }
    private void finishProcess(){
        // If a recipe vanished after loading, return the buffered inputs instead of producing stale output.
        if(currentRecipe==null||!currentRecipe.isValid()){endProcess();return;}
        var out=currentRecipe.output();var slot=itemHandler.getStackInSlot(10);
        if(!slot.isEmpty()&&(!ItemStack.isSameItemSameComponents(slot,out)||slot.getCount()+out.getCount()>out.getMaxStackSize()))return;
        if(slot.isEmpty())itemHandler.setStackInSlot(10,out);else{slot.grow(out.getCount());itemHandler.setStackInSlot(10,slot);}
        var remaining=currentRecipe.remainingItems();for(int i=0;i<10;i++)itemHandler.setStackInSlot(i,remaining.get(i));
        endProcess();
    }
    public void endProcess(){working=false;remainingProgress=0;currentRecipe=null;setChanged();}
    private void ejectItems(){
        int first=working?10:0;
        if(getMainNode().isActive()){
            var grid=getMainNode().getGrid();
            for(int i=10;i>=first;i--){var stack=itemHandler.getStackInSlot(i);if(stack.isEmpty())continue;
                var key=AEItemKey.of(stack);long n=StorageHelper.poweredInsert(grid.getEnergyService(),grid.getStorageService().getInventory(),key,stack.getCount(),source,Actionable.MODULATE);
                itemHandler.setStackInSlot(i,key.toStack(stack.getCount()-(int)n));
            }
        }else{
            for(var side:Direction.values()){
                var pos=worldPosition.relative(side);if(level.getBlockState(pos).is(PackagedAutoBlocks.UNPACKAGER.get()))continue;
                var target=level.getCapability(Capabilities.ItemHandler.BLOCK,pos,side.getOpposite());if(target==null)continue;
                for(int i=10;i>=first;i--){var stack=itemHandler.getStackInSlot(i);if(!stack.isEmpty())itemHandler.setStackInSlot(i,ItemHandlerHelper.insertItem(target,stack,false));}
            }
        }
    }
    private void chargeMEEnergy(){
        if(!getMainNode().isActive())return;
        var energy=getMainNode().getGrid().getEnergyService();double ratio=PowerUnit.FE.convertTo(PowerUnit.AE,1);
        int request=Math.min(energyStorage.getMaxReceive(),energyStorage.getMaxEnergyStored()-energyStorage.getEnergyStored());
        int extract=(int)(energy.extractAEPower((request+0.5)*ratio,Actionable.SIMULATE,PowerMultiplier.CONFIG)/ratio);
        energy.extractAEPower(extract*ratio,Actionable.MODULATE,PowerMultiplier.CONFIG);energyStorage.receiveEnergy(extract,false);
    }
    public IManagedGridNode getMainNode(){
        if(node==null){node=GridHelper.createManagedNode(this,this).setTagName("node").setVisualRepresentation(PackagedInfusionContent.ITEM).setGridColor(AEColor.TRANSPARENT).setIdlePowerUsage(1).setInWorldNode(true);
            if(ownerUUID!=null&&level instanceof ServerLevel)node.setOwningPlayerId(IPlayerRegistry.getMapping(level).getPlayerId(ownerUUID));}
        return node;
    }
    public IGridNode getActionableNode(){return getMainNode().getNode();}
    public IGridNode getGridNode(Direction side){return getActionableNode();}
    public AECableType getCableConnectionType(Direction side){return AECableType.SMART;}
    public void onSaveChanges(InfusionCrafterEntity owner,IGridNode changed){setChanged();}
    public void setRemoved(){super.setRemoved();if(node!=null)node.destroy();}
    public void onChunkUnloaded(){super.onChunkUnloaded();if(node!=null)node.destroy();}
    public void loadAdditional(CompoundTag nbt,HolderLookup.Provider registries){
        super.loadAdditional(nbt,registries);working=nbt.getBoolean("working");remainingProgress=Math.max(0,nbt.getInt("progress"));currentRecipe=null;
        if(nbt.contains("recipe")&&MiscHelper.INSTANCE.loadRecipe(nbt.getCompound("recipe"),registries) instanceof InfusionPackageInfo info)currentRecipe=info;
        if(nbt.contains("node"))getMainNode().loadFromNBT(nbt);
    }
    public void saveAdditional(CompoundTag nbt,HolderLookup.Provider registries){
        super.saveAdditional(nbt,registries);nbt.putBoolean("working",working);nbt.putInt("progress",remainingProgress);
        if(currentRecipe!=null)nbt.put("recipe",MiscHelper.INSTANCE.saveRecipe(new CompoundTag(),currentRecipe,registries));
        if(node!=null)node.saveToNBT(nbt);
    }
    public int getComparatorSignal(){return working?1:itemHandler.getStacks().subList(0,11).stream().allMatch(ItemStack::isEmpty)?0:15;}
    public int scaledProgress(int scale){return remainingProgress<=0||CrafterBlockEntity.energyReq<=0?0:scale*(CrafterBlockEntity.energyReq-remainingProgress)/CrafterBlockEntity.energyReq;}
}
