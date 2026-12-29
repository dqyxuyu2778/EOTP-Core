package dev.eotp.core.machine;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.AEKey;
import appeng.menu.AEBaseMenu;
import appeng.menu.guisync.GuiSync;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.nbt.TagParser;
public final class CoreMachineMenu extends AEBaseMenu {
    public final BlockEntity block;
    public final ConfigurableMachine host;
    @GuiSync(0) public GenericStack mark;
    @GuiSync(1) public int radius;
    @GuiSync(2) public long amount;
    @GuiSync(3) public String status="";
    @GuiSync(4) public String details="";
    public CoreMachineMenu(MenuType<?> type,int id,Inventory inv,BlockEntity block){
        super(type,id,inv,block);this.block=block;this.host=(ConfigurableMachine)block;createPlayerInventorySlots(inv);
        registerClientAction("mark",String.class,this::setMark);
        registerClientAction("radius",Integer.class,this::setRadius);
    }
    public void setMark(String encoded){
        if(isClientSide()){sendClientAction("mark",encoded);return;}
        if(!host.supportsMark()||encoded.length()>4096)return;
        try{var key=encoded.isEmpty()?null:AEKey.fromTagGeneric(block.getLevel().registryAccess(),TagParser.parseTag(encoded));if(key==null||host.acceptsKey(key))host.mark(key);}catch(Exception ignored){}
    }
    public void setRadius(int value){if(isClientSide()){sendClientAction("radius",value);return;}host.radius(Math.clamp(value,1,16));}
    public AEKey key() { return mark == null ? null : mark.what(); }

    @Override public void broadcastChanges() {
        if (isServerSide()) {
            var key = host.markedKey();
            if (!java.util.Objects.equals(key, key()))
                mark = key == null ? null : new GenericStack(key, 1);
            radius = host.radius();
            amount = host.storedAmount();
            status = host.status();
            details = host.details();
        }
        super.broadcastChanges();
    }
}
