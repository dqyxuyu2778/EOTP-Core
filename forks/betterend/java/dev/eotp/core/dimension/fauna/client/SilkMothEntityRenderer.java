package dev.eotp.core.dimension.fauna.client;
import dev.eotp.core.dimension.fauna.*;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SilkMothEntityRenderer extends MobRenderer<SilkMothEntity, SilkMothEntityModel> {
    private static final ResourceLocation TEXTURE = net.minecraft.resources.ResourceLocation.parse("betterend:textures/entity/betterend/silk_moth.png");

    public SilkMothEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SilkMothEntityModel(ctx.bakeLayer(FaunaClient.SILK_MOTH_MODEL)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(SilkMothEntity entity) {
        return TEXTURE;
    }
}