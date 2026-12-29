package dev.eotp.core.client;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.fluid.CoreFluids;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import java.util.*;
/** Samples the actual baked source-item textures, including native item tints and resource packs. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class NativeFluidColors {
    private static boolean pending=true;
    @SubscribeEvent public static void baked(ModelEvent.BakingCompleted event){pending=true;}
    @EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
    public static final class Runtime {
        @SubscribeEvent public static void tick(ClientTickEvent.Post event){
            var mc=Minecraft.getInstance();if(!pending||mc.getOverlay()!=null||(!(mc.screen instanceof TitleScreen)&&mc.level==null))return;
            pending=false;var report=new LinkedHashMap<String,Object>();
            for(var f:CoreFluids.ENTRIES){
                var stack=new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(f.sourceItem)));
                f.color=sample(stack,f.color);report.put(f.id,Map.of("item",f.sourceItem,"color",String.format("#%06X",f.color&0xffffff)));
            }
            if(Boolean.getBoolean("eotp.verify2"))try{var path=java.nio.file.Path.of("../EOTP_core/verification/mission2-fluid-colors.json");java.nio.file.Files.writeString(path,new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(report));}catch(Exception e){throw new RuntimeException(e);}
        }
    }
    public static int sample(ItemStack stack,int fallback){
        var mc=Minecraft.getInstance();var model=mc.getItemRenderer().getModel(stack,null,null,0);
        var quads=new ArrayList<BakedQuad>(model.getQuads(null,null,RandomSource.create(42)));
        for(var face:Direction.values())quads.addAll(model.getQuads(null,face,RandomSource.create(42)));
        var hist=new long[4096][5];var seen=new HashSet<String>();
        for(var quad:quads){var sprite=quad.getSprite();int tint=quad.isTinted()?mc.getItemColors().getColor(stack,quad.getTintIndex()):0xffffffff;
            if(!seen.add(sprite.contents().name()+":"+tint))continue;
            var image=sprite.contents().getOriginalImage();if(image==null)continue;
            for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){
                int pixel=image.getPixelRGBA(x,y),alpha=pixel>>>24;if(alpha<128)continue;
                int r=(pixel&255)*((tint>>>16)&255)/255,g=((pixel>>>8)&255)*((tint>>>8)&255)/255,b=((pixel>>>16)&255)*(tint&255)/255;
                int max=Math.max(r,Math.max(g,b)),min=Math.min(r,Math.min(g,b));if(max<35||min>240)continue;
                int index=(r>>4)<<8|(g>>4)<<4|(b>>4);long weight=alpha*(64L+max-min);
                hist[index][0]+=weight;hist[index][1]+=r*weight;hist[index][2]+=g*weight;hist[index][3]+=b*weight;hist[index][4]++;
            }
        }
        long[] best=null;for(var bin:hist)if(bin[0]>0&&(best==null||bin[0]>best[0]))best=bin;
        return best==null?fallback:0xff000000|((int)(best[1]/best[0])<<16)|((int)(best[2]/best[0])<<8)|(int)(best[3]/best[0]);
    }
}
