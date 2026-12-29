package dev.eotp.core.machine.tank;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import net.createmod.catnip.render.FluidRenderHelper;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.fluids.FluidStack;

@EventBusSubscriber(modid=EOTPCore.MOD_ID, value=Dist.CLIENT, bus=EventBusSubscriber.Bus.MOD)
public final class ZaniteTankRenderer implements BlockEntityRenderer<ZaniteTankEntity> {
    private final FluidRenderHelper<FluidStack> fluids = new FluidRenderHelper<>();
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ZaniteTank.TYPE.get(), context -> new ZaniteTankRenderer());
    }
    @Override public void render(ZaniteTankEntity tank, float tick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        FluidStack fluid = tank.storage.getFluid();
        if (fluid.isEmpty()) return;
        float height = 0.125f + 0.75f * fluid.getAmount() / tank.storage.getCapacity();
        fluids.renderFluidBox(fluid, 0.1f, 0.125f, 0.1f, 0.9f, height, 0.9f, buffers, pose, light, true, false);
    }
}
