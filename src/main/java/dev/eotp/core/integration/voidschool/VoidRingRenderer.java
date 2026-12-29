package dev.eotp.core.integration.voidschool;

import dev.eotp.core.client.fx.*;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import io.redspace.ironsspellbooks.render.SpellBookCurioRenderer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Analytic gates and carved lines, in player-model space. No world scan or per-frame texture creation. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID, value=Dist.CLIENT)
public final class VoidRingRenderer implements ICurioRenderer {
    private static final float SCALE = .002926125f;
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CuriosRendererRegistry.register(VoidContent.GREAT_TRINITY.get(), GreatTrinityRenderer::new);
            CuriosRendererRegistry.register(VoidContent.RING.get(), VoidRingRenderer::new);
            CuriosRendererRegistry.register(VoidContent.GRAVITITE_BOOK.get(), SpellBookCurioRenderer::new);
            CuriosRendererRegistry.register(VoidContent.SOLAR_CODEX.get(), SpellBookCurioRenderer::new);
        });
    }
    @SubscribeEvent public static void screens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent e){e.register(VoidContent.MENU.get(),VoidRingScreen::new);}
    @Override public <T extends LivingEntity,M extends EntityModel<T>> void render(ItemStack stack,SlotContext slot,
            PoseStack pose,RenderLayerParent<T,M> parent,MultiBufferSource buffers,int light,
            float limbSwing,float limbSwingAmount,float partialTick,float ageInTicks,float headYaw,float headPitch) {
        if(slot.entity().isInvisible()) return;
        pose.pushPose();
        if(parent.getModel() instanceof HumanoidModel<?> model) model.body.translateAndRotate(pose);
        pose.translate(0,.32,.32);
        pose.scale(SCALE,SCALE,SCALE);
        double seconds=dev.eotp.core.integration.aoaspells.ScrollOrbit.seconds(slot.entity().level().getGameTime(),partialTick);
        renderArray(pose,buffers,seconds);
        dev.eotp.core.integration.aoaspells.ScrollFxClient.capture(slot.entity(),pose.last().pose(),SCALE);
        pose.popPose();
    }
    /** Shared approved geometry. Callers only choose the transform and animation time. */
    public void renderArray(PoseStack pose,MultiBufferSource buffers,double seconds) {
        VoidWheel.ring(new InkPass(pose,buffers,LiveInk.Family.GATE,false),seconds,
                (group,index,t,x,y,z,r,yaw) -> VoidInlays.tile(pose,buffers,group,index,t,x,y,z,r,yaw));
    }
}
