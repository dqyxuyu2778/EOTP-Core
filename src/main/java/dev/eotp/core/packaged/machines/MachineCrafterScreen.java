package dev.eotp.core.packaged.machines;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import thelm.packagedauto.client.screen.BaseScreen;
import thelm.packagedauto.client.screen.CrafterScreen;
public final class MachineCrafterScreen extends BaseScreen<MachineCrafterMenu> {
    public MachineCrafterScreen(MachineCrafterMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageHeight=200;}
    protected ResourceLocation getBackgroundTexture(){return CrafterScreen.BACKGROUND;}
    protected void renderBg(GuiGraphics g,float partial,int mx,int my){
        var t=getBackgroundTexture();
        g.blit(t,leftPos,topPos,0,0,176,83);
        g.blit(t,leftPos,topPos+83,0,72,176,34);
        g.blit(t,leftPos,topPos+117,0,83,176,83);
        g.fill(leftPos+6,topPos+16,leftPos+170,topPos+104,0xffc6c6c6);
        for(int i=0;i<16;i++)g.blit(t,leftPos+29+i%4*18,topPos+17+i/4*18,43,16,18,18);
        for(int i=0;i<9;i++)g.blit(t,leftPos+115+i%3*18,topPos+26+i/3*18,43,16,18,18);
        g.blit(t,leftPos+7,topPos+71,43,16,18,18);
        g.blit(t,leftPos+105,topPos+87,101,34,24,18);
        g.blit(t,leftPos+106,topPos+88,176,0,menu.blockEntity.scaledProgress(22),16);
        g.fill(leftPos+9,topPos+17,leftPos+23,topPos+59,0xff373737);
        var e=menu.blockEntity.getEnergyStorage();int h=e.getMaxEnergyStored()>0?40*e.getEnergyStored()/e.getMaxEnergyStored():0;
        g.blit(t,leftPos+10,topPos+58-h,176,56-h,12,h);
    }
    protected void renderLabels(GuiGraphics g,int mx,int my){
        var name=menu.blockEntity.getDisplayName();g.drawString(font,name,(imageWidth-font.width(name))/2,6,0x404040,false);
        g.drawString(font,menu.inventory.getDisplayName(),menu.getPlayerInvX(),menu.getPlayerInvY()-11,0x404040,false);
        if(mx-leftPos>=9&&mx-leftPos<23&&my-topPos>=17&&my-topPos<59){var e=menu.blockEntity.getEnergyStorage();g.renderTooltip(font,Component.literal(e.getEnergyStored()+" / "+e.getMaxEnergyStored()+" FE"),mx-leftPos,my-topPos);}
        super.renderLabels(g,mx,my);
    }
}
