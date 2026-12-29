package dev.eotp.core.integration.revelation;

import dev.eotp.core.client.fx.LiveInk;
import net.minecraft.client.gui.GuiGraphics;
import java.util.List;

/** The world and JEI preview use exactly the same seal geometry. */
final class OpeningSigil {
    private static final List<String> KEYS = List.of("neptune","valkyrie","phoenix","crafting","festive",
            "stormflash","slider","sun_spirit","valkyrie_queen","eots");

    static int index(String name) { return KEYS.indexOf(name); }

    static void preview(GuiGraphics g,String key,double seconds,float gain) {
        int kind=index(key);
        if(kind<0) {
            g.blit(AltarRig.sigil(key),-63,-63,126,126,0f,0f,512,512,512,512);
            return;
        }
        g.flush();
        var buf=g.bufferSource();
        var v=LiveInk.Family.SEAL.draw(buf,kind,0,seconds%128);
        var pose=g.pose().last();
        for(int i=0;i<4;i++){
            int x=i==1||i==2?1:0,y=i>=2?1:0;
            v.addVertex(pose,x*126-63,y*126-63,0).setUv(x,y).setColor(gain,gain,gain,1f);
        }
        LiveInk.Family.SEAL.end(buf,false);
    }
}
