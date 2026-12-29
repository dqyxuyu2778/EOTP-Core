package dev.eotp.core.compat.emberae;
import appeng.api.client.*;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import java.util.List;
@EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class EmberClient {
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){
        if(ModList.get().isLoaded("embers"))event.enqueueWork(()->AEKeyRendering.register(EmberKeyType.INSTANCE,EmberKey.class,new Renderer()));
    }
    @SubscribeEvent public static void colors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event){
        if(ModList.get().isLoaded("embers")&&ModList.get().isLoaded("neoecoae"))EOTPCore.CELLS.forEach((id,item)->{
            if(id.startsWith("eco_ember_"))event.register((stack,tint)->cn.dancingsnow.neoecoae.client.NEItemColors.getCellColor(stack,tint==1?2:-1),item.get());
        });
    }
    public static ItemStack icon(){return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("embers","ember_crystal")).getDefaultInstance();}
    public static final class Renderer implements AEKeyRenderHandler<EmberKey> {
        @Override public void drawInGui(Minecraft mc,GuiGraphics g,int x,int y,EmberKey key){g.renderItem(icon(),x,y);}
        @Override public void drawOnBlockFace(PoseStack pose,MultiBufferSource buffers,EmberKey key,float scale,int light,Level level){pose.pushPose();pose.translate(0,0,.01);pose.scale(scale,scale,.001F);Minecraft.getInstance().getItemRenderer().renderStatic(icon(),ItemDisplayContext.GUI,light,OverlayTexture.NO_OVERLAY,pose,buffers,level,0);pose.popPose();}
        @Override public Component getDisplayName(EmberKey key){return key.getDisplayName();}
    }
}
