package dev.eotp.core.packaged;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import thelm.packagedauto.inventory.*;
public final class InfusionInventory extends BaseItemHandler<InfusionCrafterEntity> {
    private static final int[] EXPOSED=java.util.stream.IntStream.rangeClosed(0,10).toArray();
    public InfusionInventory(InfusionCrafterEntity be){super(be,12);}
    public boolean isItemValid(int slot,ItemStack stack){return slot==11&&stack.getCapability(Capabilities.EnergyStorage.ITEM)!=null;}
    public IItemHandlerModifiable getWrapperForDirection(Direction side){return wrapperMap.computeIfAbsent(side,s->new SidedItemHandlerWrapper<InfusionInventory>(this,s){
        public int[] getSlotsForDirection(Direction d){return EXPOSED;}
        public boolean canInsertItem(int i,ItemStack stack,Direction d){return false;}
        public boolean canExtractItem(int i,Direction d){return !blockEntity.working||i==10;}
    });}
    public int getCount(){return 3;}
    public int get(int i){return switch(i){case 0->blockEntity.remainingProgress;case 1->blockEntity.working?1:0;case 2->blockEntity.getEnergyStorage().getEnergyStored();default->0;};}
    public void set(int i,int value){switch(i){case 0->blockEntity.remainingProgress=value;case 1->blockEntity.working=value!=0;case 2->blockEntity.getEnergyStorage().setEnergyStored(value);}}
}
