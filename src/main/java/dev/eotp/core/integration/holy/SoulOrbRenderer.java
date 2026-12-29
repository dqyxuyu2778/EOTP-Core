package dev.eotp.core.integration.holy;

import com.mojang.blaze3d.vertex.*;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.behemoth.Canticle;
import dev.eotp.core.client.fx.*;
import dev.eotp.core.integration.voidschool.FuriosoContent;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import java.io.*;
import java.util.zip.GZIPInputStream;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class SoulOrbRenderer extends EntityRenderer<SoulOrb> {
    private static final ResourceLocation ATLAS = EOTPCore.id("textures/entity/trinity_soul.png");
    private record Face(int material, int[] vertices) {}
    private record Mesh(int kind, float[][] vertices, Face[] faces) {}
    private record Clip(Mesh[] meshes, float[][][][] tracks) {}
    private static Clip clip;

    public SoulOrbRenderer(EntityRendererProvider.Context ctx) { super(ctx); }
    @Override public ResourceLocation getTextureLocation(SoulOrb orb) { return ATLAS; }

    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FuriosoContent.SOUL_ORB.get(), SoulOrbRenderer::new);
    }

    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SimplePreparableReloadListener<Clip>() {
            @Override protected Clip prepare(ResourceManager resources, ProfilerFiller profiler) {
                try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(
                        resources.open(EOTPCore.id("trinity_soul/model.bin.gz")))))) {
                    if (in.readInt() != 0x534f4c31) throw new IOException("Invalid soul orb model");
                    Mesh[] meshes = new Mesh[in.readUnsignedByte()];
                    for (int i=0; i<meshes.length; i++) {
                        int kind = in.readUnsignedByte();
                        float[][] vertices = new float[in.readUnsignedByte()][3];
                        for (var point : vertices) for (int axis=0; axis<3; axis++) point[axis] = in.readFloat();
                        Face[] faces = new Face[in.readUnsignedByte()];
                        for (int j=0; j<faces.length; j++) {
                            int material = in.readUnsignedByte();
                            int[] indices = new int[4];
                            for (int k=0;k<4;k++) indices[k] = in.readUnsignedByte();
                            faces[j] = new Face(material, indices);
                        }
                        meshes[i] = new Mesh(kind, vertices, faces);
                    }
                    float[][][][] tracks = new float[2][][][];
                    for (int i=0; i<2; i++) {
                        tracks[i] = new float[in.readUnsignedByte()][meshes.length][8];
                        for (var frame : tracks[i]) for (var m : frame) for (int k=0;k<8;k++) m[k] = in.readFloat();
                    }
                    return new Clip(meshes, tracks);
                } catch (IOException ex) { throw new UncheckedIOException(ex); }
            }
            @Override protected void apply(Clip result, ResourceManager resources, ProfilerFiller profiler) { clip = result; }
        });
    }

    @Override public void render(SoulOrb orb, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        if (orb.fromBehemoth()) {
            float f=orb.frame(partial);
            if (f<0)return;
            var pos=orb.displayOffset(f);
            var d=orb.displayOffset(f+1).subtract(orb.displayOffset(f-1)).normalize();
            Canticle.pellet(new InkPass(stack,buffers,LiveInk.Family.HYMN,false),
                    new Sight(entityRenderDispatcher.cameraOrientation()),f/60.,
                    new Canticle.P(pos.x,pos.y,pos.z),new Canticle.P(d.x,d.y,d.z));
            return;
        }
        if (clip == null) return;
        var frames = clip.tracks[orb.hook() ? 1 : 0];
        float time = orb.frame(partial);
        if (time < 0 || time >= frames.length) return;
        int frame = (int)time;
        var from = frames[frame];
        var to = frames[Math.min(frame+1,frames.length-1)];
        var out = buffers.getBuffer(RenderType.entityTranslucentEmissive(ATLAS));
        Vec3 xAxis = orb.offset(1,0,0), yAxis = orb.offset(0,1,0), zAxis = orb.offset(0,0,1);
        var camera = entityRenderDispatcher.camera;
        Vec3 right = new Vec3(camera.getLeftVector()).scale(-SoulOrb.SCALE);
        Vec3 up = new Vec3(camera.getUpVector()).scale(SoulOrb.SCALE);
        float[] m = new float[8];
        for (int i=0; i<from.length; i++) {
            Mesh mesh = clip.meshes[i];
            for (int j=0; j<8; j++) m[j] = Mth.lerp(time-frame,from[i][j],to[i][j]);
            if (Math.abs(m[4]) < .004) continue;
            Vec3 center = xAxis.scale(m[5]).add(yAxis.scale(m[6])).add(zAxis.scale(m[7]));
            Vec3 axisX, axisY, axisZ;
            if (mesh.kind != 0) {
                // Head halo, birth shell and release star always face the observer.
                axisX = right.scale(m[0]).add(up.scale(m[1]));
                axisY = right.scale(m[2]).add(up.scale(m[3]));
                axisZ = Vec3.ZERO;
            } else {
                axisX = xAxis.scale(m[0]).add(yAxis.scale(m[1]));
                axisY = xAxis.scale(m[2]).add(yAxis.scale(m[3]));
                axisZ = zAxis.scale(m[4]);
                if (i != 0) {
                    // A ribbon follows its sampled endpoints but presents its narrow edge to every camera.
                    Vec3 eye = camera.getPosition().subtract(orb.position().add(center)).normalize();
                    Vec3 side = eye.cross(axisX).normalize();
                    if (side.lengthSqr() > .5) axisY = side.scale(axisY.length());
                    axisZ = eye.scale(axisZ.length());
                }
            }
            var vertices = new Vec3[mesh.vertices.length];
            for (int k=0; k<vertices.length; k++) {
                float[] v = mesh.vertices[k];
                vertices[k] = center.add(axisX.scale(v[0])).add(axisY.scale(v[1])).add(axisZ.scale(v[2]));
            }
            for (Face face : mesh.faces) for (int k=0; k<4; k++) {
                Vec3 p = vertices[face.vertices[k]];
                float u = (face.material + ((k == 1 || k == 2) ? .992f : .008f)) / 7f;
                out.addVertex(stack.last(),(float)p.x,(float)p.y,(float)p.z).setColor(-1)
                        .setUv(u,k<2 ? .992f : .008f).setOverlay(OverlayTexture.NO_OVERLAY)
                        .setLight(LightTexture.FULL_BRIGHT).setNormal(stack.last(),0,1,0);
            }
        }
    }
}
