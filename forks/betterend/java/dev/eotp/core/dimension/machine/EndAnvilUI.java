package dev.eotp.core.dimension.machine;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.sync.rpc.RPCEventBuilder;
import com.lowdragmc.lowdraglib2.gui.ui.*;
import com.lowdragmc.lowdraglib2.gui.ui.elements.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

final class EndAnvilUI {
    private static final Map<AbstractContainerMenu,ForgeMenu> OPEN=new WeakHashMap<>();
    static void register(){NeoForge.EVENT_BUS.addListener((PlayerContainerEvent.Close e)->{
        if(e.getEntity() instanceof ServerPlayer player){
            ForgeMenu menu=OPEN.remove(e.getContainer());
            if(menu!=null)menu.returnInputs(player);
        }
    });}
    static ModularUI open(BlockUIMenuType.BlockUIHolder h,EndAnvils.Anvil anvil){
        UI ui;
        try(var file=EndAnvilUI.class.getResourceAsStream("/assets/betterend/ui/end_anvil.xml")){
            ui=UI.of(javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file));
        }catch(Exception e){throw new IllegalStateException("Cannot load forging menu",e);}
        ForgeMenu menu=new ForgeMenu(h.player,h.pos,anvil);
        ui.selectId("title",Label.class).findFirst().orElseThrow().setValue(anvil.getName());
        for(int i=0;i<3;i++)ui.selectId("slot"+i,ItemSlot.class).findFirst().orElseThrow().bind(menu.getSlot(i));
        var cycle=ui.rootElement.addRPCEvent(RPCEventBuilder.simple(Integer.class,(Integer direction)->{
            if(menu.valid()&&(direction==1||direction==-1))menu.cycle(direction);
        }));
        var rename=ui.rootElement.addRPCEvent(RPCEventBuilder.simple(String.class,(String name)->{
            if(menu.valid()&&name!=null&&name.length()<=50)menu.setItemName(name);
        }));
        ui.selectId("name",TextField.class).findFirst().orElseThrow().setTextResponder(rename::send);
        ui.selectId("previous",Button.class).findFirst().orElseThrow().setText(Component.literal("<")).setOnClick(e->cycle.send(-1));
        ui.selectId("next",Button.class).findFirst().orElseThrow().setText(Component.literal(">")).setOnClick(e->cycle.send(1));
        return new ModularUI(ui,h.player){
            @Override public void setMenu(AbstractContainerMenu owner){
                super.setMenu(owner);
                if(owner!=null&&h.player instanceof ServerPlayer)OPEN.put(owner,menu);
            }
        };
    }
    static final class ForgeMenu extends AnvilMenu{
        private final BlockPos pos;
        private final EndAnvils.Anvil anvil;
        private RecipeHolder<HammerRecipe> current;
        private List<RecipeHolder<HammerRecipe>> choices=List.of();
        ForgeMenu(Player p,BlockPos pos,EndAnvils.Anvil anvil){
            super(0,p.getInventory(),ContainerLevelAccess.NULL);
            this.pos=pos;this.anvil=anvil;
        }
        boolean valid(){return anvil!=null&&player.level().getBlockState(pos).is(anvil)&&player.canInteractWithBlock(pos,4);}
        private HammerRecipe.Input input(){return new HammerRecipe.Input(inputSlots.getItem(0),inputSlots.getItem(1));}
        @Override public void createResult(){
            if(anvil==null||player.level().isClientSide){super.createResult();return;}
            choices=player.level().getRecipeManager().getRecipesFor(EndAnvils.TYPE.get(),input(),player.level()).stream()
                    .filter(r->r.value().requiredLevel()<=anvil.level).sorted(Comparator.comparing(r->r.id().toString())).toList();
            if(choices.isEmpty()){current=null;super.createResult();return;}
            if(current==null||!choices.contains(current))current=choices.getFirst();
            resultSlots.setItem(0,current.value().assemble(input(),player.registryAccess()));
        }
        void cycle(int delta){
            if(choices.size()<2)return;
            current=choices.get(Math.floorMod(choices.indexOf(current)+delta,choices.size()));
            createResult();
        }
        @Override protected boolean mayPickup(Player p,boolean present){
            if(p.level().isClientSide)return present;
            if(!valid())return false;
            if(current==null)return super.mayPickup(p,present);
            int slot=current.value().hammerSlot(input());
            if(slot<0)return false;
            var tool=inputSlots.getItem(slot);
            return p.getAbilities().instabuild||!tool.isDamageableItem()||tool.getMaxDamage()-tool.getDamageValue()>=current.value().wear();
        }
        @Override protected void onTake(Player p,ItemStack stack){
            if(p.level().isClientSide)return;
            if(current==null){super.onTake(p,stack);anvil.used(p.level(),pos,p);return;}
            HammerRecipe recipe=current.value();int slot=recipe.hammerSlot(input());
            if(slot<0)return;
            var tool=inputSlots.getItem(slot);
            inputSlots.getItem(1-slot).shrink(recipe.count());
            if(!p.getAbilities().instabuild)tool.hurtAndBreak(recipe.wear(),p,EquipmentSlot.OFFHAND);
            inputSlots.setChanged();
            anvil.used(p.level(),pos,p);
            createResult();
        }
        void returnInputs(Player player){clearContainer(player,inputSlots);}
    }
}
