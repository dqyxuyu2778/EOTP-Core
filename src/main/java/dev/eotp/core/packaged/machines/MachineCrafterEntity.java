package dev.eotp.core.packaged.machines;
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

/** Native PackagedAuto energy and AE lifecycle, isolated to the seven new stations. */
public final class MachineCrafterEntity extends BaseBlockEntity implements IPackageCraftingMachine,
        IInWorldGridNodeHost,IGridNodeListener<MachineCrafterEntity>,IActionHost {
    public final MachineKind kind;
    private final List<ItemStack> pending = new ArrayList<>();
    public boolean working;
    public int remainingProgress;
    private MachinePackageInfo currentRecipe;
    private IManagedGridNode node;
    private boolean firstTick=true;
    private final IActionSource source=IActionSource.ofMachine(this);
    public MachineCrafterEntity(BlockPos pos,BlockState state){
        super(PackagedMachinesContent.ENTITY.get(),pos,state);
        kind=((MachineCrafterBlock)state.getBlock()).kind;
        setItemHandler(new MachineInventory(this));
        setEnergyStorage(new EnergyStorage(this,CrafterBlockEntity.energyCapacity));
    }
    protected Component getDefaultName(){return Component.translatable("block.eotp_core."+kind.blockId());}
    public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){sync(false);return new MachineCrafterMenu(id,inventory,this);}
    public boolean isBusy(){return working||!pending.isEmpty()||!itemHandler.getStacks().subList(0,16).stream().allMatch(ItemStack::isEmpty);}
    public boolean acceptPackage(IPackageRecipeInfo info,List<ItemStack> stacks,Direction side){
        if(isBusy()||!(info instanceof MachinePackageInfo original)||!original.isValid()||level==null)return false;
        // Resolve against the current recipe manager so a data reload cannot execute a stale recipe.
        if(original.kind()!=kind)return false;
        var recipe=new MachinePackageInfo(kind,original.id(),original.matrixItems(),original.choice());
        if(!recipe.isValid())return false;
        var actual=MiscHelper.INSTANCE.condenseStacks(kind==MachineKind.SHAKER?stacks.stream().map(NativeMachineRecipes::withoutQuality).toList():stacks);
        var expected=recipe.getInputs();
        if(actual.size()!=expected.size()||expected.stream().anyMatch(e->actual.stream().noneMatch(a->ItemStack.matches(a,e))))return false;
        currentRecipe=recipe;working=true;remainingProgress=CrafterBlockEntity.energyReq;
        var matrix=recipe.matrixItems();for(int i=0;i<16;i++)itemHandler.setStackInSlot(i,i<matrix.size()?matrix.get(i):ItemStack.EMPTY);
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
        var battery=itemHandler.getStackInSlot(25).getCapability(Capabilities.EnergyStorage.ITEM);
        if(battery!=null){int request=Math.min(energyStorage.getMaxReceive(),energyStorage.getMaxEnergyStored()-energyStorage.getEnergyStored());energyStorage.receiveEnergy(battery.extractEnergy(request,false),false);}
        if(level.getGameTime()%Math.max(1,CrafterBlockEntity.refreshInterval)==0){ejectItems();if(CrafterBlockEntity.drawMEEnergy)chargeMEEnergy();}
        energyStorage.updateIfChanged();
    }
    private void finishProcess(){
        var resolved=currentRecipe==null?null:currentRecipe.resolveFresh();
        if(resolved==null){endProcess();return;}
        // Roll once, persist the queue, and only then clear the consumed input buffer.
        pending.addAll(NativeMachineRecipes.finish(resolved,(ServerLevel)level));
        for(int i=0;i<16;i++)itemHandler.setStackInSlot(i,ItemStack.EMPTY);
        endProcess();
    }
    private void flushPending(){
        var iterator=pending.iterator();
        while(iterator.hasNext()){
            var stack=iterator.next();
            for(int i=16;i<25&&!stack.isEmpty();i++){
                var slot=itemHandler.getStackInSlot(i);
                if(!slot.isEmpty()&&!ItemStack.isSameItemSameComponents(slot,stack))continue;
                int n=Math.min(stack.getCount(),stack.getMaxStackSize()-slot.getCount());
                if(n<=0)continue;
                itemHandler.setStackInSlot(i,stack.copyWithCount(slot.getCount()+n));stack.shrink(n);setChanged();
            }
            if(stack.isEmpty())iterator.remove();
        }
    }
    public void dropPending(){
        if(level!=null&&!level.isClientSide){for(var stack:pending)net.minecraft.world.Containers.dropItemStack(level,worldPosition.getX(),worldPosition.getY(),worldPosition.getZ(),stack);pending.clear();}
    }
    public void endProcess(){working=false;remainingProgress=0;currentRecipe=null;setChanged();}
    private void ejectItems(){
        flushPending();
        int first=working?16:0;
        if(getMainNode().isActive()){
            var grid=getMainNode().getGrid();
            for(int i=24;i>=first;i--){var stack=itemHandler.getStackInSlot(i);if(stack.isEmpty())continue;
                var key=AEItemKey.of(stack);long n=StorageHelper.poweredInsert(grid.getEnergyService(),grid.getStorageService().getInventory(),key,stack.getCount(),source,Actionable.MODULATE);
                itemHandler.setStackInSlot(i,key.toStack(stack.getCount()-(int)n));
            }
        }else{
            for(var side:Direction.values()){
                var pos=worldPosition.relative(side);if(level.getBlockState(pos).is(PackagedAutoBlocks.UNPACKAGER.get()))continue;
                var target=level.getCapability(Capabilities.ItemHandler.BLOCK,pos,side.getOpposite());if(target==null)continue;
                for(int i=24;i>=first;i--){var stack=itemHandler.getStackInSlot(i);if(!stack.isEmpty())itemHandler.setStackInSlot(i,ItemHandlerHelper.insertItem(target,stack,false));}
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
        if(node==null){node=GridHelper.createManagedNode(this,this).setTagName("node").setVisualRepresentation(PackagedMachinesContent.entries.get(kind).item()).setGridColor(AEColor.TRANSPARENT).setIdlePowerUsage(1).setInWorldNode(true);
            if(ownerUUID!=null&&level instanceof ServerLevel)node.setOwningPlayerId(IPlayerRegistry.getMapping(level).getPlayerId(ownerUUID));}
        return node;
    }
    public IGridNode getActionableNode(){return getMainNode().getNode();}
    public IGridNode getGridNode(Direction side){return getActionableNode();}
    public AECableType getCableConnectionType(Direction side){return AECableType.SMART;}
    public void onSaveChanges(MachineCrafterEntity owner,IGridNode changed){setChanged();}
    public void setRemoved(){super.setRemoved();if(node!=null)node.destroy();}
    public void onChunkUnloaded(){super.onChunkUnloaded();if(node!=null)node.destroy();}
    public void loadAdditional(CompoundTag nbt,HolderLookup.Provider registries){
        super.loadAdditional(nbt,registries);working=nbt.getBoolean("working");remainingProgress=Math.max(0,nbt.getInt("progress"));currentRecipe=null;
        if(nbt.contains("recipe")&&MiscHelper.INSTANCE.loadRecipe(nbt.getCompound("recipe"),registries) instanceof MachinePackageInfo info)currentRecipe=info;
        pending.clear();var saved=nbt.getList("pending",10);for(int i=0;i<saved.size();i++){var stack=ItemStack.parseOptional(registries,saved.getCompound(i));if(!stack.isEmpty())pending.add(stack);}
        if(nbt.contains("node"))getMainNode().loadFromNBT(nbt);
    }
    public void saveAdditional(CompoundTag nbt,HolderLookup.Provider registries){
        super.saveAdditional(nbt,registries);nbt.putBoolean("working",working);nbt.putInt("progress",remainingProgress);
        if(currentRecipe!=null)nbt.put("recipe",MiscHelper.INSTANCE.saveRecipe(new CompoundTag(),currentRecipe,registries));
        var saved=new net.minecraft.nbt.ListTag();for(var stack:pending)if(!stack.isEmpty())saved.add(stack.save(registries));nbt.put("pending",saved);
        if(node!=null)node.saveToNBT(nbt);
    }
    public int getComparatorSignal(){return working?1:itemHandler.getStacks().subList(0,25).stream().allMatch(ItemStack::isEmpty)?0:15;}
    public int scaledProgress(int scale){return remainingProgress<=0||CrafterBlockEntity.energyReq<=0?0:scale*(CrafterBlockEntity.energyReq-remainingProgress)/CrafterBlockEntity.energyReq;}
}
