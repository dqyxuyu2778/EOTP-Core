package dev.eotp.core.client;
import dev.eotp.core.machine.EnvironmentExtractorMenu;
import dev.eotp.core.storage.BiomeKey;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.StyleManager;
import appeng.client.gui.widgets.*;
import appeng.menu.SlotSemantics;
import appeng.integration.modules.igtooltip.GridNodeState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
public final class EnvironmentExtractorScreen extends AEBaseScreen<EnvironmentExtractorMenu> {
    public EnvironmentExtractorScreen(EnvironmentExtractorMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title,StyleManager.loadStyleDoc("/screens/eotp_core/environment_extractor.json"));
        widgets.add("upgrades",new UpgradesPanel(menu.getSlots(SlotSemantics.UPGRADE),menu.host));
    }
    @Override public void drawBG(GuiGraphics g,int x,int y,int mx,int my,float partial){
        super.drawBG(g,x,y,mx,my,partial);
        // Use AE2's real slot texture for the native player inventory slots.
        for(var semantic:new appeng.menu.SlotSemantic[]{SlotSemantics.PLAYER_INVENTORY,SlotSemantics.PLAYER_HOTBAR})
            for(var slot:menu.getSlots(semantic))g.blit(ResourceLocation.fromNamespaceAndPath("ae2","textures/guis/interface.png"),x+slot.x-1,y+slot.y-1,7,122,19,19,256,256);
        if(display==null) {
            display=new AeMachineDisplay("environment_extractor",this)
                .node("sample",this::biome)
                .node("online",(ctx,a,b,w,h)->{
                    var states=GridNodeState.values();
                    ctx.drawString(font,states[Math.clamp(menu.state,0,states.length-1)].textComponent(),a,b,0xff404040,false);
                }).node("rate",(ctx,a,b,w,h)->ctx.drawString(font,
                        Component.translatable("gui.eotp_core.extractor.rate",menu.interval),a,b,0xff404040,false))
                .node("progress",(ctx,a,b,w,h)->{
                    ctx.fill(a,b,a+w,b+h,0xff373737);
                    ctx.fill(a+1,b+1,a+w-1,b+h-1,0xffa0a0a0);
                    int ticks=Math.max(1,menu.interval);
                    int fill=(w-2)*Math.clamp(menu.progress,0,ticks)/ticks;
                    ctx.fill(a+1,b+1,a+1+fill,b+h-1,0xff72adc7);
                });
            display.init(imageWidth,imageHeight);
        }
        display.render(g,x,y,mx,my,partial);
    }
    private AeMachineDisplay display;
    private void biome(GuiGraphics g,int x,int y,int w,int h){
        var id=ResourceLocation.tryParse(menu.biome);
        if(id==null)return;
        var key=new BiomeKey(id);
        appeng.api.client.AEKeyRendering.drawInGui(minecraft,g,x,y,key);
        g.drawString(font,font.plainSubstrByWidth(key.getDisplayName().getString(),w-24),x+20,y+4,0xff404040,false);
    }
    @Override public void removed(){
        if(display!=null){display.close();display=null;}
        super.removed();
    }
}
