package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.*;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import java.io.IOException;

/** The same wet-edge, mist and glint materials as the R12 review. No screen-space movie. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID, value=Dist.CLIENT, bus=EventBusSubscriber.Bus.MOD)
public final class FuriosoStrokeLayer extends RenderType {
    private static ShaderInstance program;
    private static final RenderType[] PAINT = {
        brush("pigment", FuriosoVisuals.INK, false),
        brush("brand", ResourceLocation.fromNamespaceAndPath("cataclysm","textures/entity/flame_strike_sigil.png"), false),
        brush("soul_brand", ResourceLocation.fromNamespaceAndPath("cataclysm","textures/entity/soul_flame_strike_sigil.png"), false)
    };
    private static final RenderType SOLID = brush("cutout", FuriosoVisuals.INK, true);
    private final FuriosoInk ink;

    private FuriosoStrokeLayer(FuriosoInk ink) {
        super("furioso_strokes", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                0, false, false, () -> {}, () -> {});
        this.ink = ink;
    }

    private static RenderType brush(String name, ResourceLocation texture, boolean solid) {
        return create("furioso_ink_" + name, DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS,
                131072, false, false, CompositeState.builder()
                        .setShaderState(new ShaderStateShard(() -> program))
                        .setTextureState(new TextureStateShard(texture, false, false))
                        .setTransparencyState(solid ? NO_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                        .setWriteMaskState(solid ? DEPTH_WRITE : COLOR_WRITE)
                        .setDepthTestState(LEQUAL_DEPTH_TEST).setCullState(NO_CULL).createCompositeState(false));
    }

    @SubscribeEvent public static void shaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                EOTPCore.id("furioso_rien"), DefaultVertexFormat.NEW_ENTITY), shader -> program = shader);
    }

    static FuriosoStrokeLayer load(ResourceManager resources) throws IOException {
        try (var in = resources.open(EOTPCore.id("furioso/brush.score.gz"))) {
            return new FuriosoStrokeLayer(new FuriosoInk(in, FuriosoStages.FRAMES));
        }
    }

    void draw(float t, FuriosoSequence sequence, PoseStack pose, MultiBufferSource buffers, boolean front) {
        if (program == null) return;
        var frame = ink.sample(t);
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(sequence.position());
        var local = camera.yRot((90f + sequence.facingYaw()) * Mth.DEG_TO_RAD);
        float edge = (float) Mth.clamp((Math.abs(local.x) / Math.max(0.01, local.horizontalDistance()) - .60) / .40, 0, 1);
        edge *= local.x * local.z < 0 ? 1f : -1f;
        var top = pose.last();
        var sink = new FuriosoInk.Sink() {
            private VertexConsumer out;
            private boolean depth;
            @Override public void material(int material) { out = buffers.getBuffer(depth ? SOLID : PAINT[material]); }
            @Override public void vertex(float x, float y, float z, int color, float u, float v,
                                         int kind, int a, int b, int c) {
                out.addVertex(top,x,y,z).setColor(color).setUv(u,v)
                        .setUv1(kind,a).setUv2(b,c).setNormal(0,1,0);
            }
        };
        frame.draw(sink, front, false, edge);
        if (front) {
            // Only opaque ink writes a depth silhouette. Empty space, dissipating
            // particles and transparent glow must not occlude terrain or clouds.
            sink.depth = true;
            frame.draw(sink, true, true, edge);
        }
    }
}
