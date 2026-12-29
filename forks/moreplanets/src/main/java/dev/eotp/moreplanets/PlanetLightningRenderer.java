package dev.eotp.moreplanets;
import net.minecraft.client.renderer.entity.*;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LightningBolt;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Matrix4f;

@OnlyIn(Dist.CLIENT)
@net.neoforged.fml.common.EventBusSubscriber(modid="moreplanets",value=Dist.CLIENT)
public class PlanetLightningRenderer extends EntityRenderer<PlanetLightning> {
    @net.neoforged.bus.api.SubscribeEvent public static void register(net.neoforged.neoforge.client.event.EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(PlanetLightningContent.NIBIRU.get(),PlanetLightningRenderer::new);event.registerEntityRenderer(PlanetLightningContent.DARK.get(),PlanetLightningRenderer::new);event.registerEntityRenderer(PlanetLightningContent.BEAM.get(),PlanetLightningRenderer::new);}
    public PlanetLightningRenderer(EntityRendererProvider.Context p_174286_) {
        super(p_174286_);
    }

    public void render(PlanetLightning p_115266_, float p_115267_, float p_115268_, PoseStack p_115269_, MultiBufferSource p_115270_, int p_115271_) {
        if(p_115266_.beam()){net.minecraft.client.renderer.blockentity.BeaconRenderer.renderBeaconBeam(p_115269_,p_115270_,ResourceLocation.withDefaultNamespace("textures/entity/beacon_beam.png"),p_115268_,1,p_115266_.level().getGameTime(),0,256,0xff6699ff,.2F,.3F);return;}
        float[] afloat = new float[8];
        float[] afloat1 = new float[8];
        float f = 0.0F;
        float f1 = 0.0F;
        RandomSource randomsource = RandomSource.create(p_115266_.seed);

        for (int i = 7; i >= 0; i--) {
            afloat[i] = f;
            afloat1[i] = f1;
            f += (float)(randomsource.nextInt(11) - 5);
            f1 += (float)(randomsource.nextInt(11) - 5);
        }

        VertexConsumer vertexconsumer = p_115270_.getBuffer(RenderType.lightning());
        Matrix4f matrix4f = p_115269_.last().pose();

        for (int j = 0; j < 4; j++) {
            RandomSource randomsource1 = RandomSource.create(p_115266_.seed);

            for (int k = 0; k < 3; k++) {
                int l = 7;
                int i1 = 0;
                if (k > 0) {
                    l = 7 - k;
                }

                if (k > 0) {
                    i1 = l - 2;
                }

                float f2 = afloat[l] - f;
                float f3 = afloat1[l] - f1;

                for (int j1 = l; j1 >= i1; j1--) {
                    float f4 = f2;
                    float f5 = f3;
                    if (k == 0) {
                        f2 += (float)(randomsource1.nextInt(11) - 5);
                        f3 += (float)(randomsource1.nextInt(11) - 5);
                    } else {
                        f2 += (float)(randomsource1.nextInt(31) - 15);
                        f3 += (float)(randomsource1.nextInt(31) - 15);
                    }

                    float f6 = 0.5F;
                    float f7 = 0.45F;
                    float f8 = 0.45F;
                    float f9 = 0.5F;
                    float f10 = 0.1F + (float)j * 0.2F;
                    if (k == 0) {
                        f10 *= (float)j1 * 0.1F + 1.0F;
                    }

                    float f11 = 0.1F + (float)j * 0.2F;
                    if (k == 0) {
                        f11 *= ((float)j1 - 1.0F) * 0.1F + 1.0F;
                    }

                    quad(matrix4f, vertexconsumer, f2, f3, j1, f4, f5, p_115266_.dark()?.05F:.25F, p_115266_.dark()?.05F:.25F, p_115266_.dark()?.05F:1F, f10, f11, false, false, true, false);
                    quad(matrix4f, vertexconsumer, f2, f3, j1, f4, f5, p_115266_.dark()?.05F:.25F, p_115266_.dark()?.05F:.25F, p_115266_.dark()?.05F:1F, f10, f11, true, false, true, true);
                    quad(matrix4f, vertexconsumer, f2, f3, j1, f4, f5, p_115266_.dark()?.05F:.25F, p_115266_.dark()?.05F:.25F, p_115266_.dark()?.05F:1F, f10, f11, true, true, false, true);
                    quad(matrix4f, vertexconsumer, f2, f3, j1, f4, f5, p_115266_.dark()?.05F:.25F, p_115266_.dark()?.05F:.25F, p_115266_.dark()?.05F:1F, f10, f11, false, true, false, false);
                }
            }
        }
    }

    private static void quad(
        Matrix4f p_253966_,
        VertexConsumer p_115274_,
        float p_115275_,
        float p_115276_,
        int p_115277_,
        float p_115278_,
        float p_115279_,
        float p_115280_,
        float p_115281_,
        float p_115282_,
        float p_115283_,
        float p_115284_,
        boolean p_115285_,
        boolean p_115286_,
        boolean p_115287_,
        boolean p_115288_
    ) {
        p_115274_.addVertex(
                p_253966_, p_115275_ + (p_115285_ ? p_115284_ : -p_115284_), (float)(p_115277_ * 16), p_115276_ + (p_115286_ ? p_115284_ : -p_115284_)
            )
            .setColor(p_115280_, p_115281_, p_115282_, p_115282_==1?.6F:.4F);
        p_115274_.addVertex(
                p_253966_, p_115278_ + (p_115285_ ? p_115283_ : -p_115283_), (float)((p_115277_ + 1) * 16), p_115279_ + (p_115286_ ? p_115283_ : -p_115283_)
            )
            .setColor(p_115280_, p_115281_, p_115282_, p_115282_==1?.6F:.4F);
        p_115274_.addVertex(
                p_253966_, p_115278_ + (p_115287_ ? p_115283_ : -p_115283_), (float)((p_115277_ + 1) * 16), p_115279_ + (p_115288_ ? p_115283_ : -p_115283_)
            )
            .setColor(p_115280_, p_115281_, p_115282_, p_115282_==1?.6F:.4F);
        p_115274_.addVertex(
                p_253966_, p_115275_ + (p_115287_ ? p_115284_ : -p_115284_), (float)(p_115277_ * 16), p_115276_ + (p_115288_ ? p_115284_ : -p_115284_)
            )
            .setColor(p_115280_, p_115281_, p_115282_, p_115282_==1?.6F:.4F);
    }

    public ResourceLocation getTextureLocation(PlanetLightning p_115264_) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
