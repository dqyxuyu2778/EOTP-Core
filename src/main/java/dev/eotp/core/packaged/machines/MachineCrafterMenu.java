package dev.eotp.core.packaged.machines;
import net.minecraft.world.entity.player.*;
import net.neoforged.neoforge.items.SlotItemHandler;
import thelm.packagedauto.menu.BaseMenu;
import thelm.packagedauto.slot.RemoveOnlySlot;
public final class MachineCrafterMenu extends BaseMenu<MachineCrafterEntity> {
    public MachineCrafterMenu(int id,Inventory inventory,MachineCrafterEntity be){
        super(PackagedMachinesContent.MENU.get(),id,inventory,be);
        for(int i=0;i<16;i++)addSlot(new RemoveOnlySlot(itemHandler,i,30+i%4*18,18+i/4*18){public boolean mayPickup(Player player){return !blockEntity.working;}});
        for(int i=0;i<9;i++)addSlot(new RemoveOnlySlot(itemHandler,16+i,116+i%3*18,27+i/3*18));
        addSlot(new SlotItemHandler(itemHandler,25,8,72));
        setupPlayerInventory();
    }
    public int getPlayerInvY(){return 118;}
}
