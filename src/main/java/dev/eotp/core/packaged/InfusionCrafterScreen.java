package dev.eotp.core.packaged;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import thelm.packagedauto.client.screen.BaseScreen;
import thelm.packagedauto.client.screen.CrafterScreen;
public final class InfusionCrafterScreen extends BaseScreen<InfusionCrafterMenu> {
    public InfusionCrafterScreen(InfusionCrafterMenu menu,Inventory inventory,Component title){super(menu,inventory,title);}
    protected ResourceLocation getBackgroundTexture(){return CrafterScreen.BACKGROUND;}
    protected void renderBgAdditional(GuiGraphics g,float partial,int mx,int my){
        var texture=getBackgroundTexture();
        g.fill(leftPos+27,topPos+16,leftPos+170,topPos+71,0xffc6c6c6);
        g.blit(texture,leftPos+34,topPos+34,43,16,18,18);
        g.blit(texture,leftPos+61,topPos+16,43,16,54,54);
        g.blit(texture,leftPos+151,topPos+34,43,16,18,18);
        g.blit(texture,leftPos+120,topPos+34,101,34,24,18);
        g.blit(texture,leftPos+121,topPos+35,176,0,menu.blockEntity.scaledProgress(22),16);
        var energy=menu.blockEntity.getEnergyStorage();int h=energy.getMaxEnergyStored()>0?40*energy.getEnergyStored()/energy.getMaxEnergyStored():0;
        g.blit(texture,leftPos+10,topPos+50-h,176,56-h,12,h);
    }
    protected void renderLabels(GuiGraphics g,int mx,int my){
        var name=menu.blockEntity.getDisplayName();g.drawString(font,name,(imageWidth-font.width(name))/2,6,0x404040,false);
        g.drawString(font,menu.inventory.getDisplayName(),menu.getPlayerInvX(),menu.getPlayerInvY()-11,0x404040,false);
        if(mx-leftPos>=10&&mx-leftPos<22&&my-topPos>=10&&my-topPos<50){var e=menu.blockEntity.getEnergyStorage();g.renderTooltip(font,Component.literal(e.getEnergyStored()+" / "+e.getMaxEnergyStored()+" FE"),mx-leftPos,my-topPos);}
        super.renderLabels(g,mx,my);
    }
}
