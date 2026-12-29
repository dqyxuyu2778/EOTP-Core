package dev.eotp.core.dimension.fauna.client;
import dev.eotp.core.dimension.fauna.*;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

public class RendererEntityDragonfly extends MobRenderer<DragonflyEntity, DragonflyEntityModel> {
    private static final ResourceLocation TEXTURE = net.minecraft.resources.ResourceLocation.parse("betterend:textures/entity/betterend/dragonfly.png");
    private static final RenderType GLOW = RenderType.eyes(net.minecraft.resources.ResourceLocation.parse("betterend:textures/entity/betterend/dragonfly_glow.png"));

    public RendererEntityDragonfly(EntityRendererProvider.Context ctx) {
        super(ctx, new DragonflyEntityModel(ctx.bakeLayer(FaunaClient.DRAGONFLY_MODEL)), 0.5f);
        this.addLayer(new EyesLayer<DragonflyEntity, DragonflyEntityModel>(this) {
            @Override
            public RenderType renderType() {
                return GLOW;
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(DragonflyEntity entity) {
        return TEXTURE;
    }
}