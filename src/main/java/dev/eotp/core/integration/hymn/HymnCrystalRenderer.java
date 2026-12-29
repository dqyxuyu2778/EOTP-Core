package dev.eotp.core.integration.hymn;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class HymnCrystalRenderer extends ItemEntityRenderer {
    private static final int[] COLORS = {0x73CFFF,0xFF97D0,0x95F6B8};
    private static final RenderType GLOW = RenderType.entityTranslucentEmissive(EOTPCore.id("textures/entity/hymn_orb.png"));
    public HymnCrystalRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(HymnCrystalDrop.TYPE.get(), HymnCrystalRenderer::new);
    }

    @Override public void render(ItemEntity item, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(item,yaw,partial,pose,buffers,light);
        // The vanilla pickup particle renders a plain ItemEntity copy of the original stack.
        if (!(item instanceof HymnCrystalDrop drop)) return;
        float age = drop.elapsed(partial);
        boolean apple = HymnVoidConversion.APPLE.result().equals(
                BuiltInRegistries.ITEM.getKey(item.getItem().getItem()));
        // Only the palette and the item model's pivot differ between conversions.
        int[] colors = apple ? AppleVoidTrail.COLORS : COLORS;
        float fade = Math.min(1, age/7F);
        float center = apple ? AppleVoidTrail.center(item, partial)
                : (float)Math.sin((item.getAge()+partial)/10F+item.bobOffs)*.1F+.225F;
        var vertices = buffers.getBuffer(GLOW);
        for (int i=0;i<colors.length;i++) {
            double head = age*.14 + 2*Math.PI*i/3;
            for (int j=6;j>=0;j--) {
                double angle = head-j*.048;
                double x = .34*Math.cos(angle), z=.34*Math.sin(angle);
                pose.pushPose();
                pose.translate(x, center+.33*x+.18*z, z);
                pose.mulPose(entityRenderDispatcher.cameraOrientation());
                float radius = j==0 ? .108F : .055F*(1-j/8F);
                billboard(pose,vertices,radius,colors[i],Math.round(fade*(j==0?242:100-j*11)));
                if(j==0) billboard(pose,vertices,.034F,0xFFFFFF,Math.round(235*fade));
                pose.popPose();
            }
        }
    }

    private static void billboard(PoseStack pose,VertexConsumer v,float r,int rgb,int alpha) {
        int color = alpha<<24 | rgb;
        vertex(pose,v,-r,-r,0,1,color); vertex(pose,v,r,-r,1,1,color);
        vertex(pose,v,r,r,1,0,color); vertex(pose,v,-r,r,0,0,color);
    }
    private static void vertex(PoseStack pose,VertexConsumer v,float x,float y,float u,float w,int color) {
        v.addVertex(pose.last(),x,y,0).setColor(color).setUv(u,w)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose.last(),0,0,1);
    }
}
