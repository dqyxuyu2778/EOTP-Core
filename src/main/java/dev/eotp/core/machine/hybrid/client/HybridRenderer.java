package dev.eotp.core.machine.hybrid.client;

import com.leclowndu93150.thaumaturge.client.render.blockentity.PedestalRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.machine.hybrid.*;
import net.createmod.catnip.render.FluidRenderHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.fluids.FluidStack;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class HybridRenderer implements BlockEntityRenderer<HybridPedestal> {
    private final PedestalRenderer<HybridPedestal> items;
    private final FluidRenderHelper<FluidStack> liquids = new FluidRenderHelper<>();

    public HybridRenderer(BlockEntityRendererProvider.Context context) {
        items = new PedestalRenderer<>(context);
    }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(HybridInfusion.PEDESTAL_ENTITY.get(),HybridRenderer::new);
    }

    @Override public void render(HybridPedestal stand,float tick,PoseStack pose,MultiBufferSource buffers,int light,int overlay) {
        items.render(stand,tick,pose,buffers,light,overlay);
        FluidStack fluid = stand.liquid();
        if (!fluid.isEmpty()) {
            float height = 1.009f + .03125f*fluid.getAmount()/HybridRecipe.CAPACITY;
            liquids.renderFluidBox(fluid,.19f,1.001f,.19f,.81f,height,.81f,buffers,pose,light,true,false);
        }
    }
}
