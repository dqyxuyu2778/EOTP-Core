package dev.eotp.core.integration.aoaspells;

import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** All projectile meshes are submitted once by ScrollFxClient after opaque world geometry. */
public final class AoAMissileRenderer extends EntityRenderer<AoAScrollMissile> {
    public AoAMissileRenderer(EntityRendererProvider.Context c){super(c);}
    @Override public ResourceLocation getTextureLocation(AoAScrollMissile e){return TextureAtlas.LOCATION_BLOCKS;}
}
