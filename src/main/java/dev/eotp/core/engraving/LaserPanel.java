package dev.eotp.core.engraving;

import appeng.api.config.InscriberInputCapacity;
import appeng.api.config.Settings;
import appeng.api.config.YesNo;
import appeng.client.gui.Icon;
import appeng.client.gui.implementations.UpgradeableScreen;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.IconButton;
import appeng.client.gui.widgets.ProgressBar;
import appeng.client.gui.widgets.ServerSettingToggleButton;
import dev.eotp.core.client.AeMachineDisplay;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Native AE2 player inventory, toolbar, upgrades and gauge. The LDLib elements describe empty-slot artwork. */
public final class LaserPanel extends UpgradeableScreen<LaserUI> {
    private final ServerSettingToggleButton<YesNo> sides,export;
    private final ServerSettingToggleButton<InscriberInputCapacity> input;
    private final ProgressBar progress;
    private IconButton next, previous;
    private AeMachineDisplay display;

    public LaserPanel(LaserUI menu, Inventory inventory, Component title) {
        super(menu, inventory, title, StyleManager.loadStyleDoc("/screens/eotp_core/"+skin(menu)+".json"));
        progress=new ProgressBar(menu,style.getImage("progressBar"),ProgressBar.Direction.VERTICAL);
        widgets.add("progressBar",progress);
        sides=addToLeftToolbar(new ServerSettingToggleButton<>(Settings.INSCRIBER_SEPARATE_SIDES,menu.separated));
        export=addToLeftToolbar(new ServerSettingToggleButton<>(Settings.AUTO_EXPORT,menu.exporting));
        input=addToLeftToolbar(new ServerSettingToggleButton<>(Settings.INSCRIBER_INPUT_CAPACITY,menu.capacity));
        if(menu.extended()){
            next=turn(1, Icon.ARROW_RIGHT,"next");
            previous=turn(-1, Icon.ARROW_LEFT,"previous");
        }
    }
    private static String skin(LaserUI menu){return menu.extended()?"extended_laser_engraver":"laser_engraver";}
    private IconButton turn(int delta,Icon glyph,String key) {
        var button=new IconButton(b -> menu.select(menu.lane+delta)) {
            @Override protected Icon getIcon(){return glyph;}
        };
        button.setMessage(Component.translatable("gui.eotp_core.laser."+key));
        return addToLeftToolbar(button);
    }
    @Override protected void updateBeforeRender() {
        super.updateBeforeRender();
        sides.set(menu.separated);export.set(menu.exporting);input.set(menu.capacity);
        progress.setFullMsg(menu.steps<0 ? Circuits.tr("machine_warning") :
                Component.literal(menu.getCurrentProgress()*100/menu.getMaxProgress()+"%"));
        if(next!=null) {next.active=menu.lane<3;previous.active=menu.lane>0;}
    }
    private AeMachineDisplay createDisplay() {
        var d=new AeMachineDisplay(skin(menu),this);
        for(int i=0;i<3;i++){
            int part=i;
            d.node(new String[]{"board","silicon","mask"}[i],(g,x,y,w,h)->{
                if(menu.empty(part))outline(g,x,y,part);
            });
        }
        if(menu.extended())d.node("lane",(g,x,y,w,h)->g.drawString(font,
                Component.translatable("gui.eotp_core.laser.station",menu.lane+1,4),x,y,0xff404054,false));
        d.init(imageWidth,imageHeight);
        return d;
    }
    @Override public void drawBG(GuiGraphics g,int x,int y,int mx,int my,float partial) {
        super.drawBG(g,x,y,mx,my,partial);
        if(display==null) display=createDisplay();
        display.render(g,x,y,mx,my,partial);
    }
    @Override public void removed(){
        if(display!=null){display.close();display=null;}
        super.removed();
    }
    // One logical pixel per cell. The asymmetric lower contacts belong to the printed board.
    private static final String[][] LINES={
        {".........##.....",".......##..#....",".....##..#..#...","...##..##.#..#..",
         "..#..##....###..","..#.#...###..#..","..##..##...##...","...###...##..#..",
         "....#..##..#....",".....##..#......"},
        {".........##.....",".......##..#....",".....##.....#...","...##........#..",
         "..#...........#.","..#.........###.","..#.......##..#.","...#....##...##.",
         "....#.##...##...",".....##..##.....","......###.......",".......#........"},
        {"..############..",".#............#.","#..##########..#","#.#..........#.#",
         "#.#..........#.#","#.#..#####...#.#","#.#..#...#...#.#","#.#..#.###...#.#",
         "#.#....#.....#.#","#.#..#####...#.#","#.#..........#.#","#.#..........#.#",
         "#..##########..#","#..............#",".#............#.","..############.."}
    };
    private static void outline(GuiGraphics g,int x,int y,int part) {
        String[] rows=LINES[part];
        y+=(16-rows.length)/2;
        for(String line:rows) {
            for(int start=0;start<line.length();) {
                start=line.indexOf('#',start);
                if(start<0)break;
                int end=line.indexOf('.',start);
                if(end<0)end=line.length();
                g.fill(x+start,y,x+end,y+1,0xff9197ad);
                start=end;
            }
            y++;
        }
    }
}
