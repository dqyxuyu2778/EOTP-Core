package dev.eotp.moreplanets;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid="moreplanets", value=Dist.CLIENT)
public final class PlanetArrowRenderer<T extends AbstractArrow> extends EntityRenderer<T> {
    public enum Style {
        INFECTED("infected_arrow"), PURLONITE("infected_purlonite_arrow"), GRAVITY("anti_gravity_arrow");
        final ModelLayerLocation layer;
        final String key;
        final ResourceLocation[] skins;
        Style(String key) {
            this.key = key;
            layer = new ModelLayerLocation(id(key), "flight");
            skins = new ResourceLocation[key.equals("anti_gravity_arrow") ? 3 : 1];
            for (int i=0; i<skins.length; i++) {
                skins[i] = id("textures/entity/"+key+(skins.length==1 ? "" : "_"+i)+".png");
            }
        }
    }
    private final Style style;
    private final ModelPart model;

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("moreplanets", path); }
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (Style style : Style.values()) event.registerLayerDefinition(style.layer, () -> {
            var mesh = new MeshDefinition();
            PlanetEquipmentGeometry.attach(mesh.getRoot(), "arrow/"+style.key);
            return LayerDefinition.create(mesh,32,32);
        });
    }
    public PlanetArrowRenderer(EntityRendererProvider.Context context, Style style) {
        super(context);
        this.style = style;
        model = context.bakeLayer(style.layer);
    }
    @Override public ResourceLocation getTextureLocation(T arrow) {
        return style.skins[(arrow.tickCount / 8) % style.skins.length];
    }
    @Override public void render(T arrow, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial,arrow.yRotO,arrow.getYRot())-90));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial,arrow.xRotO,arrow.getXRot())));
        float shake = arrow.shakeTime-partial;
        if (shake>0) pose.mulPose(Axis.ZP.rotationDegrees(-Mth.sin(shake*3)*shake));
        pose.mulPose(Axis.XP.rotationDegrees(45));
        model.render(pose,buffers.getBuffer(RenderType.entityCutout(getTextureLocation(arrow))),light,OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(arrow,yaw,partial,pose,buffers,light);
    }
}
