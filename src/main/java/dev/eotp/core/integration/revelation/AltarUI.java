package dev.eotp.core.integration.revelation;

import dev.eotp.core.machine.MachineInventory;
import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType.BlockUIHolder;
import com.lowdragmc.lowdraglib2.gui.sync.rpc.RPCEventBuilder;
import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.elements.Button;
import com.lowdragmc.lowdraglib2.gui.ui.elements.ItemSlot;
import dev.eotp.core.machine.MachineItemHints;
import dev.eotp.core.machine.MachineUiSync;
import dev.latvian.mods.kubejs.block.entity.KubeBlockEntity;
import javax.xml.parsers.DocumentBuilderFactory;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

final class AltarUI {
    private final BlockUIHolder holder;
    private final KubeBlockEntity altar;
    private final UI ui;
    private final RitualSlot[] slots=new RitualSlot[9];
    boolean filled(int i){return slots[i]!=null && slots[i].hasItem();}
    private SlotItemHandler resultSlot;
    boolean hasResult() { return resultSlot!=null && resultSlot.hasItem(); }
    private String id="";
    private long nextScan;
    private String cached="";
    AltarRecipe recipe;
    String status="center";
    int tier,mask=1;
    long start;

    static Component tr(String key,Object... args) { return Component.translatable("gui.eotp_core.altar."+key,args); }
    private static UI layout(){
        try(var in=AltarUI.class.getResourceAsStream("/assets/eotp_core/ui/ritual_altar.xml")){
            return UI.of(DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(in));
        }catch(Exception ex){throw new IllegalStateException("Cannot load altar UI",ex);}
    }
    private AltarUI(BlockUIHolder holder,KubeBlockEntity be){
        this.holder=holder;altar=be;ui=layout();
    }
    static ModularUI open(BlockUIHolder holder){
        var tile=holder.player.level().getBlockEntity(holder.pos);
        // Slot contents come from the server even if the client is still receiving its chunk.
        return new AltarUI(holder,tile instanceof KubeBlockEntity altar?altar:null).create();
    }
    private Button button(String id){
        var b=ui.selectId("ritual_"+id,Button.class).findFirst().orElseThrow();
        b.noText().buttonStyle(s->s.baseTexture(IGuiTexture.EMPTY).hoverTexture(IGuiTexture.EMPTY).pressedTexture(IGuiTexture.EMPTY));
        b.style(s->s.background(IGuiTexture.EMPTY));
        return b;
    }
    private boolean valid(){
        return altar!=null && !altar.isRemoved() && holder.isStillValid(holder.player)
                && holder.player.level().getBlockEntity(holder.pos)==altar;
    }
    private String snapshot(){
        long now=holder.player.level().getGameTime();
        if(now>=nextScan){
            nextScan=now+4;
            cached=valid()?RevelationAltar.view((ServerPlayer)holder.player,altar):"";
        }
        return cached;
    }
    private void accept(String packet){
        if(packet.isEmpty()||!holder.player.level().isClientSide())return;
        var line=packet.split("\\|",-1);
        if(line.length!=5)return;
        id=line[0];status=line[1];
        var h=RevelationAltar.find(holder.player.level(),id);
        recipe=h==null?null:h.value();
        tier=Integer.parseInt(line[2]);mask=Integer.parseInt(line[3]);
        start=Long.parseLong(line[4]);
        button("level").style(s->s.tooltips(tr("tier",tier)));
        // A recipe preview is just a JEI link. The actual output has its own menu slot.
        var preview=button("result");
        boolean show=recipe!=null && !("done".equals(status) && "item".equals(recipe.action()));
        preview.setDisplay(show);
        if(show) preview.style(s->s.tooltips(tr("result_"+recipe.action())));
        button("start").style(s->s.tooltips(tr(status.equals("ready")&&recipe!=null?
               (recipe.page()==RitualLogic.Page.REVEAL?"manual_hint":"power_hint"):"status_"+status)));
    }
    private ModularUI create(){
        boolean client=holder.player.level().isClientSide();
        for(int i=0;i<9;i++){
            var elem=ui.selectId("ritual_"+i,ItemSlot.class).findFirst().orElseThrow();
            slots[i]=new RitualSlot(i);
            elem.bind(slots[i]).style(s->s.background(IGuiTexture.EMPTY));
        }
        var output=ui.selectId("ritual_output",ItemSlot.class).findFirst().orElseThrow();
        IItemHandler inv=client || altar==null ? new ItemStackHandler(1) :
                RevelationAltar.output(altar,(ServerLevel)holder.player.level());
        resultSlot=new SlotItemHandler(inv,0,0,0) {
            @Override public boolean mayPlace(ItemStack stack){return false;}
            @Override public boolean mayPickup(Player player){
                return (client || valid() && !player.isSpectator()) && super.mayPickup(player);
            }
            @Override public int getMaxStackSize(){return 1;}
            @Override public int getMaxStackSize(ItemStack stack){return 1;}
            @Override public void setChanged(){super.setChanged();nextScan=0;}
        };
        output.bind(resultSlot).style(s->s.background(IGuiTexture.EMPTY));
        output.slotStyle(s->s.acceptQuickMove(false));
        MachineInventory.align(ui, "ritual_inventory");
        var startButton=button("start");
        var command=ui.rootElement.addRPCEvent(RPCEventBuilder.simple(String.class,(String requested)->{
            if(holder.player instanceof ServerPlayer player && valid() && requested!=null && requested.length()<=512){
                RevelationAltar.button(player,altar,requested);
                nextScan=0;
            }
        }));
        startButton.setOnClick(e->{if(client&&status.equals("ready")&&recipe!=null)command.send(id);});
        button("level");
        var preview=button("result");
        preview.setDisplay(false);
        MachineUiSync.bind(ui,"ritual_view",String.class,"",client,this::snapshot,this::accept);
        if(client){
            ui.rootElement.style(s->s.background(new AltarPanel(this,holder.player)));
            MachineItemHints.preview(preview,()->recipe==null?ItemStack.EMPTY:AltarPanel.product(recipe));
            if(net.neoforged.fml.ModList.get().isLoaded("jei"))
                preview.setOnClick(e->{if(recipe!=null)RevelationJei.show(recipe.page().ordinal());});
        }
        return ModularUI.of(ui,holder.player);
    }

    /** The client has only a menu mirror. Each server access resolves the actual BE at its current position. */
    private final class RitualSlot extends SlotItemHandler {
        private final int member;
        private final boolean client=holder.player.level().isClientSide();
        RitualSlot(int index){super(new ItemStackHandler(1),0,0,0);this.member=index;}
        private IItemHandler live(){
            if(client)return super.getItemHandler();
            var world=holder.player.level();
            var p=RevelationAltar.member(holder.pos,member);
            if(!valid()||!world.isLoaded(p))return null;
            if(member!=0 && !world.getBlockState(p).is(BuiltInRegistries.BLOCK.get(RevelationAltar.PEDESTAL)))return null;
            var inv=RevelationAltar.slot(world,p);
            // Route the centre to exactly one server-side menu slot, never two copies.
            if(member==0 && RitualOutput.inCenter(RevelationAltar.completed(altar),inv))return null;
            return inv instanceof IItemHandlerModifiable && inv.getSlots()==1?inv:null;
        }
        private boolean unlocked(){
            if(client)return (mask&(1<<member))!=0&&!status.equals("rays")&&!status.equals("active");
            return live()!=null && !RevelationAltar.busy(altar) && (member==0 ||
                !RevelationAltar.occupiedByAltar((ServerLevel)holder.player.level(),RevelationAltar.member(holder.pos,member)));
        }
        @Override public IItemHandler getItemHandler(){
            var inv=live();
            return inv==null?super.getItemHandler():inv;
        }
        @Override public boolean mayPlace(ItemStack stack){
            var inv=live();
            return inv!=null && unlocked() && inv.isItemValid(0,stack) && super.mayPlace(stack);
        }
        @Override public boolean mayPickup(Player player){return unlocked()&&super.mayPickup(player);}
        @Override public int getMaxStackSize(){return Math.max(1,getItem().getCount());}
        @Override public int getMaxStackSize(ItemStack stack){return getMaxStackSize();}
        @Override public void setChanged(){super.setChanged();nextScan=0;}
    }
}
