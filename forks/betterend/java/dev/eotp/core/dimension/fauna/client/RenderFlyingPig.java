package dev.eotp.core.dimension.fauna.client;
import dev.eotp.core.dimension.fauna.*;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class RenderFlyingPig extends MobRenderer<EntityFlyingPig, AgeableListModel<EntityFlyingPig>> {
    private static final ResourceLocation TEXTURE = net.minecraft.resources.ResourceLocation.parse("betternether:textures/entity/betternether/flying_pig.png"
    );
    private static final ResourceLocation TEXTURE_WARTED = net.minecraft.resources.ResourceLocation.parse("betternether:textures/entity/betternether/flying_pig_warted.png"
    );

    public RenderFlyingPig(EntityRendererProvider.Context ctx) {
        super(ctx, new ModelEntityFlyingPig(ctx.bakeLayer(FaunaClient.FLYING_PIG_MODEL)), 0.6F);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityFlyingPig entity) {
        return entity.isWarted() ? TEXTURE_WARTED : TEXTURE;
    }
}