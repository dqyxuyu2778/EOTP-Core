package dev.eotp.core.client;

import com.lowdragmc.lowdraglib2.gui.texture.IGuiTexture;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import java.io.IOException;
import javax.xml.parsers.DocumentBuilderFactory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/** A screen-local LDLib layer. The underlying AE2 screen remains the sole owner of the menu and mouse. */
public final class AeMachineDisplay implements AutoCloseable {
    @FunctionalInterface public interface Paint { void draw(GuiGraphics g,int x,int y,int w,int h); }
    private final UI layout;
    private final ModularUI view;
    public AeMachineDisplay(String file, Screen owner) {
        try (var input=AeMachineDisplay.class.getResourceAsStream("/assets/eotp_core/ui/"+file+".xml")) {
            if(input==null)throw new IOException("Missing "+file);
            layout=UI.of(DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(input));
        }catch(Exception e){throw new IllegalStateException("Invalid AE display "+file,e);}
        view=ModularUI.of(layout);
        view.setScreen(owner);
        view.setDrawTooltips(false);
        view.setDrawDrag(false);
        view.setAllowDebugMode(false);
    }
    public AeMachineDisplay node(String id,Paint draw){
        layout.selectId(id,UIElement.class).findFirst().orElseThrow().style(s->s.background(new IGuiTexture(){
            @Override public void draw(GuiGraphics g,float mx,float my,float x,float y,float w,float h,float pt){
                draw.draw(g,Math.round(x),Math.round(y),Math.round(w),Math.round(h));
            }
        }));
        return this;
    }
    public void init(int width,int height){view.init(width,height);}
    public void render(GuiGraphics g,int x,int y,int mx,int my,float partial){
        g.pose().pushPose();
        try{
            g.pose().translate(x,y,0);
            view.getWidget().render(g,mx-x,my-y,partial);
        }finally{g.pose().popPose();}
    }
    @Override public void close(){view.onRemoved();}
}
