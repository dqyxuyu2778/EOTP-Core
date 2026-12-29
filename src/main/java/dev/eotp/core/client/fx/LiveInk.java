package dev.eotp.core.client.fx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.eotp.core.EOTPCore;
import java.io.IOException;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.lwjgl.opengl.GL11;

/** The two spare signed shorts contain material, variant and time, per vertex.
 * No texture binding or global time uniform. Shots of different ages can share one draw.
 * The fragment program outputs premultiplied pigment plus radiance. Only a caller making
 * a separate depth pass should request cover, with exactly the same pose and time. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID, value=Dist.CLIENT, bus=EventBusSubscriber.Bus.MOD)
public final class LiveInk extends RenderType {
    private LiveInk(String name, VertexFormat format, VertexFormat.Mode mode, int size,
                    boolean crumbling, boolean sort, Runnable start, Runnable end) {
        super(name, format, mode, size, crumbling, sort, start, end);
    }

    private static final VertexFormat FORMAT = DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP;
    private static final TransparencyStateShard INK = new TransparencyStateShard("ink_premultiplied", () -> {
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }, () -> {
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    });

    public enum Family {
        SEAL, FIREARM, BLADE, SOUL, GATE, ORBIT, HEAVEN, STORM, HYMN, PASSAGE, GRAVITY, RITE, ALTAR;
        final String path = "rt_" + name().toLowerCase(java.util.Locale.ROOT);
        private ShaderInstance shader;
        private final RenderType surface = build(0), mask = build(1), solid = build(2);

        private RenderType build(int pass) {
            boolean cover = pass==1;
            return create("eotp_" + path + (pass==2 ? "_solid" : cover ? "_mask" : ""), FORMAT,
                    VertexFormat.Mode.QUADS, 8192, false, false,
                    CompositeState.builder().setShaderState(new ShaderStateShard(() -> shader))
                        .setTransparencyState(pass==0 ? INK : NO_TRANSPARENCY)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(pass==2 ? COLOR_DEPTH_WRITE : cover ? DEPTH_WRITE : COLOR_WRITE)
                        .setCullState(NO_CULL).createCompositeState(false));
        }

        public RenderType solidType() { return solid; }
        public RenderType type(boolean cover) { return cover ? mask : surface; }
        public VertexConsumer draw(MultiBufferSource source,int kind,int variant,double seconds) {
            return draw(source,kind,variant,seconds,false);
        }
        public VertexConsumer draw(MultiBufferSource source,int kind,int variant,double seconds,boolean cover) {
            return brush(source.getBuffer(type(cover)),kind,variant,seconds,cover);
        }
        public void end(MultiBufferSource source, boolean cover) {
            if (source instanceof MultiBufferSource.BufferSource direct) direct.endBatch(type(cover));
        }
    }

    @SubscribeEvent public static void registerShader(RegisterShadersEvent event) throws IOException {
        for (var f : Family.values())
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                    EOTPCore.id(f.path), FORMAT), next -> f.shader=next);
    }

    public static VertexConsumer brush(VertexConsumer out,int kind,int variant,double seconds,boolean cover) {
        return new Brush(out, (kind & 255) | ((variant & 63) << 8) | (cover ? 16384 : 0),
                (int)Math.round(seconds * 256.0) & 32767);
    }
    private record Brush(VertexConsumer out, int material, int time) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x,float y,float z) {
            out.addVertex(x,y,z).setUv2(material,time);
            return this;
        }
        @Override public VertexConsumer setUv(float u,float v) { out.setUv(u,v); return this; }
        @Override public VertexConsumer setColor(int r,int g,int b,int a) { out.setColor(r,g,b,a); return this; }
        @Override public VertexConsumer setUv1(int u,int v) { return this; }
        @Override public VertexConsumer setUv2(int u,int v) { return this; }
        @Override public VertexConsumer setNormal(float x,float y,float z) { return this; }
    }
}
