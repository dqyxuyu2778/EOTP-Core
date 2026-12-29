package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.Util;
import java.util.function.Function;

/** Native eyes shader avoids directional entity shading. Alpha blending preserves portal art. */
final class VoidRingRenderTypes extends RenderType {
    private VoidRingRenderTypes(String name, com.mojang.blaze3d.vertex.VertexFormat format,
            VertexFormat.Mode mode,int size,boolean crumbling,boolean sorting,Runnable setup,Runnable clear){
        super(name,format,mode,size,crumbling,sorting,setup,clear);
    }
    private static final Function<ResourceLocation,RenderType> FULLBRIGHT=Util.memoize(texture->create(
            "eotp_void_fullbright",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,1536,false,true,
            CompositeState.builder().setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(texture,false,false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE).createCompositeState(false)));
    // Layer order is authored per contact. Cover is tested against the scene and the actual held mesh.
    private static final Function<ResourceLocation,RenderType> ORDERED=Util.memoize(texture->create(
            "eotp_furioso_accent",DefaultVertexFormat.NEW_ENTITY,VertexFormat.Mode.QUADS,16384,false,false,
            CompositeState.builder().setShaderState(RENDERTYPE_EYES_SHADER)
                    .setTextureState(new TextureStateShard(texture,true,false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setWriteMaskState(COLOR_WRITE).createCompositeState(false)));
    static RenderType ordered(ResourceLocation texture){return ORDERED.apply(texture);}
    static RenderType fullbright(ResourceLocation texture){return FULLBRIGHT.apply(texture);}
}