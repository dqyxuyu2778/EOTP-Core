package dev.eotp.core.compat.jade;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec2;
import org.joml.Matrix4fc;
import snownee.jade.api.ui.Element;
import snownee.jade.api.ui.IDisplayHelper;

/** Tiled block atlas overlay for Jade. Textures are resolved again after a resource reload. */
public class WorkTexture extends Element {
    private final ResourceLocation spriteId, fallback;
    private final int color, fallbackColor;
    public WorkTexture(ResourceLocation spriteId, int color, ResourceLocation fallback, int fallbackColor) {
        this.spriteId=spriteId;
        this.color=color;
        this.fallback=fallback;
        this.fallbackColor=fallbackColor;
    }
    public static WorkTexture tinted(int rgb) {
        var water = ResourceLocation.withDefaultNamespace("block/water_still");
        return new WorkTexture(water, rgb, water, rgb);
    }
    @Override public Vec2 getSize() { return new Vec2(16,16); }

    // GuiGraphics in MC 1.21.1 takes an absolute GUI clip, before window scaling.
    static ScreenRectangle bounds(Matrix4fc pose, int x, int y, int w, int h) {
        float x0 = pose.m30()+x*pose.m00(), x1 = pose.m30()+(x+w)*pose.m00();
        float y0 = pose.m31()+y*pose.m11(), y1 = pose.m31()+(y+h)*pose.m11();
        int left=(int)Math.floor(Math.min(x0,x1)), top=(int)Math.floor(Math.min(y0,y1));
        int right=(int)Math.ceil(Math.max(x0,x1)), bottom=(int)Math.ceil(Math.max(y0,y1));
        return new ScreenRectangle(left,top,right-left,bottom-top);
    }

    @Override public void render(GuiGraphics g, float left, float top, float width, float height) {
        int x=Math.round(left), y=Math.round(top), w=Math.round(width), h=Math.round(height);
        if(w<=0 || h<=0) return;
        var atlas = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS);
        var sprite = atlas.apply(spriteId);
        int tint=color;
        if(sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation())) {
            sprite=atlas.apply(fallback);
            tint=fallbackColor;
        }
        float opacity=IDisplayHelper.get().opacity();
        float red=(tint>>16 & 255)*(.68F/255), green=(tint>>8 & 255)*(.68F/255), blue=(tint & 255)*(.68F/255);
        var rect=bounds(g.pose().last().pose(),x,y,w,h);
        g.enableScissor(rect.left(),rect.top(),rect.right(),rect.bottom());
        try {
            for (int dy=0;dy<h;dy+=16) for (int dx=0;dx<w;dx+=16)
                g.blit(x+dx,y+dy,0,16,16,sprite,red,green,blue,opacity);
        } finally { g.disableScissor(); }
    }
}
