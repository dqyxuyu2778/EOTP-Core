package dev.eotp.core.dimension.fauna.client;
import dev.eotp.core.dimension.fauna.*;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public class RenderSkull extends MobRenderer<EntitySkull, AgeableListModel<EntitySkull>> {
    private static final ResourceLocation TEXTURE = net.minecraft.resources.ResourceLocation.parse("betternether:textures/entity/betternether/skull.png"
    );

    public RenderSkull(EntityRendererProvider.Context ctx) {
        super(ctx, new ModelSkull(ctx.bakeLayer(FaunaClient.SKULL_MODEL)), 0.7F);
        this.addLayer(new GlowFeatureRenderer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(EntitySkull entity) {
        return TEXTURE;
    }

    static class GlowFeatureRenderer extends EyesLayer<EntitySkull, AgeableListModel<EntitySkull>> {
        private static final RenderType SKIN = RenderType.entityTranslucent(net.minecraft.resources.ResourceLocation.parse("betternether:textures/entity/betternether/skull_glow.png"
        ));

        public GlowFeatureRenderer(RenderLayerParent<EntitySkull, AgeableListModel<EntitySkull>> featureRendererContext) {
            super(featureRendererContext);
        }

        public RenderType renderType() {
            return SKIN;
        }
    }

    @Override
    protected int getBlockLightLevel(EntitySkull entity, BlockPos pos) {
        return Mth.clamp(super.getBlockLightLevel(entity, pos), 7, 15);
    }
}