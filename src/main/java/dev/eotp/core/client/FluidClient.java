package dev.eotp.core.client;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.fluid.CoreFluids;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.*;
@EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class FluidClient {
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void bucketColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
        for (var f : CoreFluids.ENTRIES) {
            if (f.bucket != null) event.register((stack, tint) -> tint == 1 ? f.color : -1, f.bucket.get());
        }
    }
    @SubscribeEvent public static void setup(net.neoforged.fml.event.lifecycle.FMLClientSetupEvent event){event.enqueueWork(()->{for(var f:CoreFluids.ENTRIES)if(!f.metal){net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(f.source.get(),net.minecraft.client.renderer.RenderType.translucent());net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(f.flowing.get(),net.minecraft.client.renderer.RenderType.translucent());}});}
    @SubscribeEvent public static void sources(net.neoforged.neoforge.client.event.RegisterSpriteSourceTypesEvent event){event.register(EOTPCore.id("grayscale"),GrayscaleSpriteSource.TYPE);}
    @SubscribeEvent public static void extensions(RegisterClientExtensionsEvent event){
        for(var fluid:CoreFluids.ENTRIES)event.registerFluidType(new IClientFluidTypeExtensions(){
            @Override public ResourceLocation getStillTexture(){return fluid.metal?EOTPCore.id("block/lava_still"):ResourceLocation.withDefaultNamespace("block/water_still");}
            @Override public ResourceLocation getFlowingTexture(){return fluid.metal?EOTPCore.id("block/lava_flow"):ResourceLocation.withDefaultNamespace("block/water_flow");}
            @Override public int getTintColor(){return fluid.color;}
        },fluid.type.get());
    }
}
