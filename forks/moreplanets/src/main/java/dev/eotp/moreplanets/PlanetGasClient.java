package dev.eotp.moreplanets;
import net.minecraft.resources.ResourceLocation;import net.minecraft.client.renderer.*;import net.neoforged.api.distmarker.Dist;import net.neoforged.bus.api.SubscribeEvent;import net.neoforged.fml.common.EventBusSubscriber;import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;import net.neoforged.neoforge.client.extensions.common.*;
@EventBusSubscriber(modid="moreplanets",value=Dist.CLIENT)
public final class PlanetGasClient {
 @SubscribeEvent public static void fluids(RegisterClientExtensionsEvent e){for(var gas:PlanetGases.ALL)e.registerFluidType(new IClientFluidTypeExtensions(){@Override public ResourceLocation getStillTexture(){return ResourceLocation.fromNamespaceAndPath("moreplanets","blocks/"+gas.name);}@Override public ResourceLocation getFlowingTexture(){return getStillTexture();}@Override public ResourceLocation getOverlayTexture(){return getStillTexture();}},gas.type.get());}
 @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->PlanetGases.ALL.forEach(g->ItemBlockRenderTypes.setRenderLayer(g.fluid.get(),RenderType.translucent())));}
}
