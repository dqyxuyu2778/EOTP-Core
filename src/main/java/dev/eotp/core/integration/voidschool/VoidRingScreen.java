package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class VoidRingScreen extends AbstractContainerScreen<VoidRingMenu> {
    private static final ResourceLocation TEXTURE=ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    public VoidRingScreen(VoidRingMenu menu,Inventory inventory,Component title){super(menu,inventory,title);imageHeight=133;inventoryLabelY=39;}
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){RenderSystem.setShaderColor(1,1,1,1);g.blit(TEXTURE,leftPos,topPos,0,0,imageWidth,35);g.blit(TEXTURE,leftPos,topPos+35,0,126,imageWidth,96);}
    @Override public void render(GuiGraphics g,int x,int y,float partial){super.render(g,x,y,partial);renderTooltip(g,x,y);}
}
