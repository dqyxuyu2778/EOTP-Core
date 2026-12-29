package dev.eotp.core.dimension.fauna.client;
import dev.eotp.core.dimension.fauna.*;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RenderNaga extends MobRenderer<EntityNaga, AgeableListModel<EntityNaga>> {
    private static final ResourceLocation TEXTURE = net.minecraft.resources.ResourceLocation.parse("betternether:textures/entity/betternether/naga.png"
    );

    public RenderNaga(EntityRendererProvider.Context ctx) {
        super(ctx, new ModelNaga(ctx.bakeLayer(FaunaClient.NAGA_MODEL)), 0.7F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityNaga entity) {
        return TEXTURE;
    }
}
