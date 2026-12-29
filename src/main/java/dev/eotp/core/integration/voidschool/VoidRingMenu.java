package dev.eotp.core.integration.voidschool;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** Real scroll slots; held ring cannot move while its container is open. */
public final class VoidRingMenu extends AbstractContainerMenu {
    public static final int SIZE=9;
    private final InteractionHand hand;
    private final ItemStack ring;
    private final int lockedSlot;
    private final SimpleContainer contents;
    public VoidRingMenu(int id,Inventory inventory,InteractionHand hand){
        super(VoidContent.MENU.get(),id);this.hand=hand;ring=inventory.player.getItemInHand(hand);lockedSlot=hand==InteractionHand.MAIN_HAND?inventory.selected:40;
        contents=new SimpleContainer(SIZE);
        var saved=ring.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY);
        for(int i=0;i<Math.min(SIZE,saved.getSlots());i++)contents.setItem(i,saved.getStackInSlot(i).copy());
        contents.addListener(c->{if(!inventory.player.level().isClientSide()&&inventory.player.getItemInHand(hand)==ring){var items=NonNullList.withSize(SIZE,ItemStack.EMPTY);for(int i=0;i<SIZE;i++)items.set(i,contents.getItem(i).copy());ring.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(items));inventory.setChanged();}});
        for(int i=0;i<SIZE;i++)addSlot(new Slot(contents,i,8+i*18,18){@Override public boolean mayPlace(ItemStack s){return VoidRingCasting.allowed(s);}@Override public int getMaxStackSize(){return 1;}});
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(inventory,col+row*9+9,8+col*18,49+row*18));
        for(int col=0;col<9;col++){int idx=col;addSlot(new Slot(inventory,col,8+col*18,107){@Override public boolean mayPickup(Player p){return idx!=lockedSlot;}@Override public boolean mayPlace(ItemStack s){return idx!=lockedSlot;}});}
    }
    @Override public boolean stillValid(Player player){return player.isAlive()&&player.getItemInHand(hand)==ring&&ring.is(VoidContent.RING.get());}
    @Override public void clicked(int slot,int button,ClickType type,Player player){if(type==ClickType.SWAP&&(button==lockedSlot||button==40))return;if(slot>=SIZE&&slot<slots.size()&&slots.get(slot).getContainerSlot()==lockedSlot)return;super.clicked(slot,button,type,player);}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0||index>=slots.size())return ItemStack.EMPTY;var slot=slots.get(index);if(!slot.hasItem()||!slot.mayPickup(player))return ItemStack.EMPTY;var stack=slot.getItem();var copy=stack.copy();
        if(index<SIZE){if(!moveItemStackTo(stack,SIZE,slots.size(),true))return ItemStack.EMPTY;}
        else if(!VoidRingCasting.allowed(stack)||!moveItemStackTo(stack,0,SIZE,false))return ItemStack.EMPTY;
        if(stack.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();return copy;
    }
}

