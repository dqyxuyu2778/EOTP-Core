package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Draws either approved BB hand at its grip, with the local blade pointing along +Y. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class TwinRuneBladeRenderer {
    private static final String DIRECTORY = "twin_rune_blades";
    private static final String SUFFIX = ".mesh.gz";
    private static final int STRIDE = 8;
    private static Map<String, Blade> blades = Map.of();

    private record Material(boolean additive, boolean luminous, float fps, float[] frameU, float[] frameV) {}
    private record Surface(Material material, float[] vertices, char[] indices) {}
    private record Blade(ResourceLocation texture, Surface[] main, Surface[] off) {}

    private TwinRuneBladeRenderer() {}

    @SubscribeEvent
    public static void registerReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SimplePreparableReloadListener<Map<String, Blade>>() {
            @Override
            protected Map<String, Blade> prepare(ResourceManager manager, ProfilerFiller profiler) {
                var models = new HashMap<String, Blade>();
                var resources = manager.listResources(DIRECTORY, id ->
                        id.getNamespace().equals(EOTPCore.MOD_ID) && id.getPath().endsWith(SUFFIX));
                for (var entry : resources.entrySet()) {
                    String path = entry.getKey().getPath();
                    String realm = path.substring(DIRECTORY.length() + 1, path.length() - SUFFIX.length());
                    try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(entry.getValue().open())))) {
                        models.put(realm, read(in, EOTPCore.id("textures/entity/" + DIRECTORY + "/" + realm + ".png")));
                    } catch (IOException ex) {
                        throw new UncheckedIOException("Invalid rune blade " + entry.getKey(), ex);
                    }
                }
                return Map.copyOf(models);
            }

            @Override
            protected void apply(Map<String, Blade> result, ResourceManager manager, ProfilerFiller profiler) {
                blades = result;
            }
        });
    }

    private static Blade read(DataInputStream in, ResourceLocation texture) throws IOException {
        if (in.readInt() != 0x54524231) throw new IOException("Unknown rune blade geometry");
        int width = in.readUnsignedShort();
        int height = in.readUnsignedShort();
        int count = in.readUnsignedByte();
        if (width == 0 || height == 0 || count == 0) throw new IOException("Empty rune blade atlas");
        Material[] materials = new Material[count];
        for (int i = 0; i < count; ++i) {
            boolean additive = in.readUnsignedByte() != 0;
            boolean luminous = in.readUnsignedByte() != 0;
            float fps = in.readFloat();
            int frames = in.readUnsignedByte();
            if (frames == 0 || !Float.isFinite(fps) || fps <= 0) throw new IOException("Invalid rune blade frame clock");
            float[] u = new float[frames];
            float[] v = new float[frames];
            for (int j = 0; j < frames; ++j) {
                u[j] = (float) in.readUnsignedShort() / width;
                v[j] = (float) in.readUnsignedShort() / height;
            }
            materials[i] = new Material(additive, luminous, fps, u, v);
        }
        var blade = new Blade(texture, readHand(in, materials), readHand(in, materials));
        if (in.read() != -1) throw new IOException("Trailing rune blade vertices");
        return blade;
    }

    private static Surface[] readHand(DataInputStream in, Material[] materials) throws IOException {
        Surface[] surfaces = new Surface[in.readUnsignedByte()];
        for (int i = 0; i < surfaces.length; ++i) {
            int material = in.readUnsignedByte();
            int vertexCount = in.readUnsignedShort();
            int indices = in.readInt();
            if (material >= materials.length || indices < 4 || indices > 262144 || indices % 4 != 0)
                throw new IOException("Invalid rune blade surface");
            float[] vertices = new float[vertexCount * STRIDE];
            for (int j = 0; j < vertices.length; j += STRIDE) {
                for (int axis = 0; axis < 3; ++axis) vertices[j + axis] = in.readShort() / 16384f;
                vertices[j + 3] = in.readUnsignedShort() / 65535f;
                vertices[j + 4] = in.readUnsignedShort() / 65535f;
                for (int axis = 0; axis < 3; ++axis) vertices[j + 5 + axis] = in.readByte() / 127f;
            }
            char[] corners = new char[indices];
            for (int j = 0; j < indices; ++j) {
                int index = in.readUnsignedShort();
                if (index >= vertexCount) throw new IOException("Rune blade corner outside mesh");
                corners[j] = (char) index;
            }
            surfaces[i] = new Surface(materials[material], vertices, corners);
        }
        return surfaces;
    }

    public static void render(String realm, boolean offHand, float animationTicks, PoseStack pose,
                              MultiBufferSource buffers, int packedLight) {
        Blade blade = blades.get(realm);
        if (blade == null) return;
        Surface[] hand = offHand ? blade.off : blade.main;
        // Keep additive corona geometry after the opaque, depth-writing sword surfaces.
        for (int pass = 0; pass < 2; ++pass) {
            boolean additive = pass == 1;
            VertexConsumer consumer = null;
            for (Surface surface : hand) {
                Material material = surface.material;
                if (material.additive != additive) continue;
                if (consumer == null) consumer = buffers.getBuffer(additive
                        ? RenderType.eyes(blade.texture) : RenderType.entityCutoutNoCull(blade.texture));
                int frame = (int) (Math.max(0, animationTicks) * material.fps / 20) % material.frameU.length;
                emit(surface, consumer, pose.last(), material.frameU[frame], material.frameV[frame],
                        material.luminous ? LightTexture.FULL_BRIGHT : packedLight);
            }
        }
    }

    private static void emit(Surface surface, VertexConsumer out, PoseStack.Pose pose, float u, float v, int light) {
        float[] data = surface.vertices;
        for (char index : surface.indices) {
            int n = index * STRIDE;
            out.addVertex(pose, data[n], data[n + 1], data[n + 2]).setColor(-1)
                    .setUv(data[n + 3] + u, data[n + 4] + v).setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light).setNormal(pose, data[n + 5], data[n + 6], data[n + 7]);
        }
    }
}
