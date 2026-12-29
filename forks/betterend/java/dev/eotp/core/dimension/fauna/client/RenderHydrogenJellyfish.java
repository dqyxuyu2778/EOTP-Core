package dev.eotp.core.dimension.fauna.client;
import dev.eotp.core.dimension.fauna.*;
import dev.eotp.core.dimension.eden.MHelper;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

public class RenderHydrogenJellyfish extends MobRenderer<EntityHydrogenJellyfish, AgeableListModel<EntityHydrogenJellyfish>> {
    private static final ResourceLocation TEXTURE =
            net.minecraft.resources.ResourceLocation.parse("betternether:textures/entity/betternether/jellyfish.png");

    public RenderHydrogenJellyfish(EntityRendererProvider.Context ctx) {
        super(ctx, new ModelEntityHydrogenJellyfish(ctx.bakeLayer(FaunaClient.HYDROGEN_JELLYFISH_MODEL)), 1);
    }

    @Override
    public ResourceLocation getTextureLocation(EntityHydrogenJellyfish entity) {
        return TEXTURE;
    }

    @Override
    protected int getBlockLightLevel(EntityHydrogenJellyfish entity, BlockPos pos) {
        return 15;
    }

    @Override
    protected void scale(EntityHydrogenJellyfish entity, PoseStack matrixStack, float f) {
        float scale = entity.getScale();
        matrixStack.scale(scale, scale, scale);
    }
}
