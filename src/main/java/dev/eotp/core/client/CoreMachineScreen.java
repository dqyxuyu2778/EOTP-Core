package dev.eotp.core.client;
import dev.eotp.core.machine.CoreMachineMenu;
import appeng.client.gui.AEBaseScreen;
import appeng.client.gui.style.StyleManager;
import appeng.menu.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
public final class CoreMachineScreen extends AEBaseScreen<CoreMachineMenu> {
 public boolean mePort(){return false;}
 public CoreMachineScreen(CoreMachineMenu menu,Inventory inv,Component title){super(menu,inv,title,StyleManager.loadStyleDoc("/screens/eotp_core/core_machine.json"));}
 @Override protected void init(){super.init();
  if(menu.host.radius()>0||menu.block instanceof dev.eotp.core.machine.EnvironmentReformerEntity){
   addRenderableWidget(Button.builder(Component.literal("−"),b->menu.setRadius(menu.radius-1)).bounds(leftPos+111,topPos+75,20,18).build());
   addRenderableWidget(Button.builder(Component.literal("+"),b->menu.setRadius(menu.radius+1)).bounds(leftPos+139,topPos+75,20,18).build());
  }
  if(menu.host.supportsMark()&&!mePort())addRenderableWidget(Button.builder(Component.literal("×"),b->menu.setMark("")).bounds(leftPos+150,topPos+24,18,18).build());
 }
 @Override public void drawBG(GuiGraphics g,int x,int y,int mx,int my,float partial){
  super.drawBG(g,x,y,mx,my,partial);g.drawString(font,menu.block.getBlockState().getBlock().getName(),x+8,y+6,0x404040,false);var texture=ResourceLocation.fromNamespaceAndPath("ae2","textures/guis/interface.png");
  if(mePort()){if(!menu.host.supportsMark())g.fill(x+7,y+20,x+169,y+70,0xffc6c6c6);return;}
  for(var semantic:new SlotSemantic[]{SlotSemantics.PLAYER_INVENTORY,SlotSemantics.PLAYER_HOTBAR})for(var slot:menu.getSlots(semantic))g.blit(texture,x+slot.x-1,y+slot.y-1,7,122,19,19,256,256);
  if(menu.host.supportsMark()){
   g.blit(texture,x+7,y+24,7,122,19,19,256,256);var key=menu.key();
   if(key!=null){appeng.api.client.AEKeyRendering.drawInGui(minecraft,g,x+8,y+25,key);g.drawString(font,font.plainSubstrByWidth(key.getDisplayName().getString(),119),x+29,y+29,0x404040,false);}
   else g.drawString(font,Component.translatable("gui.eotp_core.drag_mark"),x+29,y+29,0x404040,false);
  }
  var states=menu.status.split("\\|",2);var state=states[0];
  var status=state.startsWith("radiation:")?Component.translatable("gui.eotp_core.radiation",state.substring(10)):Component.translatable("gui.eotp_core."+state);
  g.drawString(font,status,x+8,y+48,0x404040,false);
  g.drawString(font,Component.translatable("gui.eotp_core.buffer",menu.amount),x+8,y+62,0x404040,false);
  if(menu.radius>0)g.drawString(font,Component.translatable("gui.eotp_core.radius",menu.radius),x+8,y+80,0x404040,false);
 }
}
