package dev.eotp.core.engraving;

import appeng.api.config.InscriberInputCapacity;
import appeng.api.config.Settings;
import appeng.api.config.YesNo;
import appeng.api.util.IConfigManager;
import appeng.core.localization.Side;
import appeng.core.localization.Tooltips;
import appeng.menu.SlotSemantic;
import appeng.menu.SlotSemantics;
import appeng.menu.guisync.GuiSync;
import appeng.menu.implementations.MenuTypeBuilder;
import appeng.menu.implementations.UpgradeableMenu;
import appeng.menu.interfaces.IProgressProvider;
import appeng.menu.slot.AppEngSlot;
import appeng.menu.slot.OutputSlot;
import dev.eotp.core.EOTPCore;
import it.unimi.dsi.fastutil.shorts.ShortSet;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;

/** AE owns the real slots, shift-click, settings packets and toolbox. LDLib still owns display detail and paid work. */
public final class LaserUI extends UpgradeableMenu<LaserEngraverEntity> implements IProgressProvider {
    private static final SlotSemantic[][] POSITIONS=new SlotSemantic[4][4];
    static {
        POSITIONS[0]=new SlotSemantic[]{SlotSemantics.INSCRIBER_PLATE_TOP,SlotSemantics.INSCRIBER_PLATE_BOTTOM,
                SlotSemantics.MACHINE_INPUT,SlotSemantics.MACHINE_OUTPUT};
        for(int lane=1;lane<4;lane++)for(int kind=0;kind<4;kind++)
            POSITIONS[lane][kind]=SlotSemantics.register("EOTP_LASER_"+lane+"_"+kind,false);
    }
    static MenuType<LaserUI> buildType(){
        return MenuTypeBuilder.<LaserUI,LaserEngraverEntity>create(LaserUI::new,LaserEngraverEntity.class)
                .buildUnregistered(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID,"laser_engraver"));
    }
    @GuiSync(21) public YesNo separated=YesNo.NO;
    @GuiSync(22) public YesNo exporting=YesNo.YES;
    @GuiSync(23) public InscriberInputCapacity capacity=InscriberInputCapacity.SIXTY_FOUR;
    @GuiSync(24) public int lane;
    @GuiSync(25) public int steps;
    private final AppEngSlot[][] heads;
    public LaserUI(int id, Inventory player, LaserEngraverEntity be){
        super(Circuits.LASER_MENU.get(),id,player,be);
        heads=new AppEngSlot[be.lanes][4];
        for(int i=0;i<be.lanes;i++){
            for(int k=0;k<4;k++){
                int index=i*4+k;
                var inv=be.getInternalInventory();
                AppEngSlot slot=k==3?new OutputSlot(inv,index,null):new AppEngSlot(inv,index);
                final int kind=k;
                slot.setEmptyTooltip(()->{
                    boolean split=separated==YesNo.YES;
                    if(kind==3)return split?Tooltips.outputSlot(Side.LEFT,Side.RIGHT,Side.FRONT,Side.BACK):Tooltips.outputSlot(Side.ANY);
                    if(kind==2)return java.util.List.of(Circuits.BLANK.get().getDescription());
                    return Tooltips.inputSlot(!split?Side.ANY:kind==0?Side.TOP:Side.BOTTOM);
                });
                heads[i][k]=slot;
                addSlot(slot,POSITIONS[i][k]);
            }
        }
        showLane();
        registerClientAction("laser_lane",Integer.class,this::select);
    }
    public boolean extended(){return heads.length==4;}
    boolean empty(int kind){return !heads[lane][kind].hasItem();}
    private void showLane(){
        for(int i=0;i<heads.length;i++)for(var slot:heads[i]){
            slot.setSlotEnabled(i==lane);
            slot.setActive(i==lane);
        }
    }
    public void select(int next){
        if(next<0||next>=heads.length||next==lane)return;
        if(isClientSide())sendClientAction("laser_lane",next);
        else if(stillValid(getPlayer())){
            lane=next;
            showLane();
            broadcastChanges();
        }
    }
    @Override public void onServerDataSync(ShortSet changed){
        super.onServerDataSync(changed);
        if(heads!=null)showLane();
    }
    @Override protected void loadSettingsFromHost(IConfigManager c){
        separated=c.getSetting(Settings.INSCRIBER_SEPARATE_SIDES);
        exporting=c.getSetting(Settings.AUTO_EXPORT);
        capacity=c.getSetting(Settings.INSCRIBER_INPUT_CAPACITY);
    }
    @Override protected void standardDetectAndSendChanges(){
        if(isServerSide())steps=getHost().status(lane);
        super.standardDetectAndSendChanges();
    }
    @Override public int getCurrentProgress(){return Math.max(0,steps);}
    @Override public int getMaxProgress(){return LaserCycle.STEPS;}
}
