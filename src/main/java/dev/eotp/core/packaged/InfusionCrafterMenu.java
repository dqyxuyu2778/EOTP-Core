package dev.eotp.core.packaged;
import net.minecraft.world.entity.player.*;
import net.neoforged.neoforge.items.SlotItemHandler;
import thelm.packagedauto.menu.BaseMenu;
import thelm.packagedauto.slot.RemoveOnlySlot;
public final class InfusionCrafterMenu extends BaseMenu<InfusionCrafterEntity> {
    public InfusionCrafterMenu(int id,Inventory inventory,InfusionCrafterEntity be){
        super(PackagedInfusionContent.MENU.get(),id,inventory,be);
        for(int i=0;i<10;i++){int x=i==0?35:62+(i-1)%3*18;int y=i==0?35:17+(i-1)/3*18;
            addSlot(new RemoveOnlySlot(itemHandler,i,x,y){public boolean mayPickup(Player player){return !blockEntity.working;}});}
        addSlot(new RemoveOnlySlot(itemHandler,10,152,35));
        addSlot(new SlotItemHandler(itemHandler,11,8,53));
        setupPlayerInventory();
    }
}
