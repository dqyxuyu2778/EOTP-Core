// SPDX-License-Identifier: GPL-3.0-only
package dev.eotp.core.dimension.end.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.dimension.end.EndArmor;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** Renders the wing attachment of EndArmor chest pieces registered by WingClient. */
public final class ArmoredElytraLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    // The wing mesh starts at local Z=0. Position its hinges at the back of a four-pixel torso.
    private static final float BACK_PLANE = 2.0F / 16.0F;
    private static final ResourceLocation FALLBACK = ResourceLocation.withDefaultNamespace("textures/entity/elytra.png");

    private final ArmoredElytraModel<T> attachment;
    // A new renderer receives a new model set and material cache on client resource reload.
    private final Map<EndArmor.Wings, RenderType> materials = new IdentityHashMap<>();

    public ArmoredElytraLayer(RenderLayerParent<T, M> wearer, EntityModelSet layers) {
        super(wearer);
        attachment = new ArmoredElytraModel<>(layers.bakeLayer(WingClient.LAYER));
    }

    private static RenderType material(EndArmor.Wings item) {
        ResourceLocation texture = WingClient.LAYER.getModel().withPath(item.texture);
        if (Minecraft.getInstance().getResourceManager().getResource(texture).isEmpty()) {
            texture = FALLBACK;
        }
        return RenderType.armorCutoutNoCull(texture);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T wearer,
                       float stride, float strength, float partialTick, float age, float yaw, float pitch) {
        var chest = wearer.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof EndArmor.Wings wings)) return;

        getParentModel().copyPropertiesTo(attachment);
        attachment.prepareMobModel(wearer, stride, strength, partialTick);
        attachment.setupAnim(wearer, stride, strength, age, yaw, pitch);

        var type = materials.computeIfAbsent(wings, ArmoredElytraLayer::material);
        var vertices = ItemRenderer.getArmorFoilBuffer(buffers, type, chest.hasFoil());
        pose.pushPose();
        try {
            pose.translate(0.0F, 0.0F, BACK_PLANE);
            attachment.renderToBuffer(pose, vertices, light, OverlayTexture.NO_OVERLAY);
        } finally {
            pose.popPose();
        }
    }
}
