package dev.eotp.core.compat.sourcerouter;

import dev.eotp.core.compat.aurora.*;
import com.hollingsworth.arsnouveau.api.source.ISourceCap;
import com.hollingsworth.arsnouveau.common.items.data.BlockFillContents;
import com.hollingsworth.arsnouveau.setup.registry.DataComponentRegistry;
import me.desht.modularrouters.block.tile.ModularRouterBlockEntity;
import net.minecraft.world.item.ItemStack;

/** A live view, including for callers retaining an old NeoForge capability handle. */
final class JarBuffer implements ISourceCap, SpecialSourcePort {
    static final int CAPACITY=10_000;
    private final ModularRouterBlockEntity router;
    JarBuffer(ModularRouterBlockEntity router) { this.router=router; }

    static boolean available(ModularRouterBlockEntity router) {
        if(router.isRemoved() || router.getBufferCapability(SourceModules.SINGLE_JAR)==null || router.getBufferItemStack().getCount()!=1) return false;
        var modules=router.getModules();
        for(int i=0;i<modules.getSlots();i++) {
            if(modules.getStackInSlot(i).getItem() instanceof SourceModule) return true;
        }
        return false;
    }
    private ItemStack jar() { return available(router) ? router.getBufferItemStack() : ItemStack.EMPTY; }
    private void write(ItemStack jar,int amount) {
        if(router.getLevel()==null || router.getLevel().isClientSide) return;
        var updated=jar.copy();
        if(amount==0) updated.remove(DataComponentRegistry.BLOCK_FILL_CONTENTS.get());
        else updated.set(DataComponentRegistry.BLOCK_FILL_CONTENTS.get(),new BlockFillContents(amount));
        router.setBufferItemStack(updated);
        router.setChanged();
    }
    @Override public int getSource() { return BlockFillContents.get(jar()); }
    @Override public int physicalCapacity() { return available(router) ? CAPACITY : 0; }
    @Override public int getSourceCapacity() { return available(router) && kind()==null ? CAPACITY : 0; }
    @Override public int getMaxExtract() { return getSourceCapacity(); }
    @Override public int getMaxReceive() { return getSourceCapacity(); }
    @Override public boolean canAcceptSource(int amount) { return receiveSource(amount,true)>0; }
    @Override public boolean canProvideSource(int amount) { return extractSource(amount,true)>0; }
    @Override public void setSource(int amount) {
        var jar=jar();
        if(!jar.isEmpty() && kind()==null) write(jar,Math.clamp(amount,0,CAPACITY));
    }
    @Override public void setMaxSource(int amount) { /* The capacity belongs to the physical jar. */ }
    @Override public int receiveSource(int requested,boolean simulate) { return move(requested,simulate,true); }
    @Override public int extractSource(int requested,boolean simulate) { return move(requested,simulate,false); }
    public SpecialSource kind() {
        var stack=jar();
        for(var type:SpecialSource.all()) if(stack.getOrDefault(type.amountComponent(),0L)>0) return type;
        return null;
    }
    public int specialAmount() {
        var type=kind();
        return type==null ? 0 : (int)Math.clamp(jar().getOrDefault(type.amountComponent(),0L),0,CAPACITY);
    }
    public boolean acceptsExternalSpecial() { return available(router); }
    public int receive(SpecialSource type,long n,boolean simulate) { return special(type,n,true,simulate); }
    public int extract(SpecialSource type,long n,boolean simulate) { return special(type,n,false,simulate); }
    private int special(SpecialSource type,long requested,boolean insert,boolean simulate) {
        var stack=jar();
        if(type==null || stack.isEmpty() || getSource()>0 || router.getLevel()==null || router.getLevel().isClientSide) return 0;
        var current=kind();
        if(current!=type && (!insert || current!=null)) return 0;
        int old=specialAmount();
        int moved=(int)Math.clamp(requested,0,insert ? CAPACITY-old : old);
        if(!simulate && moved>0) {
            var next=stack.copy();
            int value=insert ? old+moved : old-moved;
            if(value==0) next.remove(type.amountComponent());
            else next.set(type.amountComponent(),(long)value);
            router.setBufferItemStack(next);
            router.setChanged();
        }
        return moved;
    }
    private int move(int requested,boolean simulate,boolean receive) {
        var jar=jar();
        if(jar.isEmpty() || kind()!=null || requested<=0 || (!simulate && (router.getLevel()==null || router.getLevel().isClientSide))) return 0;
        int old=BlockFillContents.get(jar);
        int accepted=Math.min(requested,Math.max(0,receive ? CAPACITY-old : old));
        if(!simulate && accepted>0) write(jar,receive ? old+accepted : old-accepted);
        return accepted;
    }
}
