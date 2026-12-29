package dev.eotp.core.integration.revelation;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.client.fx.InkPass;
import dev.eotp.core.client.fx.LiveInk;
import net.minecraft.client.renderer.MultiBufferSource;

/** Stage placement and camera shake remain with the altar. No GL resources to allocate on first use. */
final class AltarWindRenderer {
    private AltarWindRenderer(){}
    static void draw(PoseStack poses,MultiBufferSource buffers,double seconds,boolean cover){
        if(seconds<.015 || seconds>=9.88)return;
        var wind=LiveInk.Family.STORM;
        WindColumn.draw(new InkPass(poses,buffers,wind,cover),seconds,cover);
        wind.end(buffers,cover);
    }
    static void roar(PoseStack poses,MultiBufferSource buffers,double seconds){
        if(seconds<10.08||seconds>14.75)return;
        var wind=LiveInk.Family.STORM;
        WindColumn.roar(new InkPass(poses,buffers,wind,false),seconds);
        wind.end(buffers,false);
    }
}
