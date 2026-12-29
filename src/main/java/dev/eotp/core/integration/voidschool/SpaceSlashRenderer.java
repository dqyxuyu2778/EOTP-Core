package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.holy.SpaceSlashEntity;
import dev.eotp.core.integration.voidschool.SpaceSlashField.P;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.*;
import org.joml.Vector3f;
import org.joml.Vector4f;
import java.io.*;
import java.util.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class SpaceSlashRenderer extends EntityRenderer<SpaceSlashEntity> {
    private static SpaceSlashPlayback playback;
    private static ShaderInstance shader;

    public SpaceSlashRenderer(EntityRendererProvider.Context context) { super(context); }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(FuriosoContent.SPACE_SLASH.get(),SpaceSlashRenderer::new);
    }
    @SubscribeEvent public static void shader(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
                EOTPCore.id("space_slash_field"), DefaultVertexFormat.POSITION_TEX_COLOR), program -> shader = program);
    }
    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new SimplePreparableReloadListener<SpaceSlashPlayback>() {
            @Override protected SpaceSlashPlayback prepare(ResourceManager manager, ProfilerFiller profiler) {
                try (var weapon = manager.open(EOTPCore.id("space_slash/live_rig.slr.gz"));
                     var echo = manager.open(EOTPCore.id("space_slash/frost_echo.slr.gz"))) {
                    return new SpaceSlashPlayback(weapon,echo);
                } catch(IOException ex) { throw new UncheckedIOException("Loading the Space Slash rigs", ex); }
            }
            @Override protected void apply(SpaceSlashPlayback loaded, ResourceManager manager, ProfilerFiller profiler) {
                playback = loaded;
                Scene.releaseLens();
            }
        });
    }

    @Override public ResourceLocation getTextureLocation(SpaceSlashEntity entity) { return FuriosoVisuals.INK; }
    @Override public void render(SpaceSlashEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light) {
        if (playback == null || shader == null) return;
        double raw = entity.animationFrame(partial);
        if (SpaceSlashPlayback.visualTime(raw) < 0) return;
        var camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        float turn = -90 - entity.getYRot();
        // Convert camera-facing elements into the same +X cast space as the blade and impact sockets.
        var facing = new Vector3f(camera.getLookVector()).negate().rotateY((float)Math.toRadians(-turn));
        var eye = new P(facing.x, facing.y, facing.z).unit();
        boolean firstPerson = !camera.isDetached() && entity.caster() == camera.getEntity();
        pose.pushPose();
        try {
            pose.mulPose(Axis.YP.rotationDegrees(turn));
            playback.draw(raw, new Geometry(pose.last(), buffers), eye, !firstPerson);
        } finally {
            pose.popPose();
        }
    }

    // Match the preview's draw order. Only the cutout core writes depth, transparent strokes
    // keep their authored order and respect terrain, entities and previously drawn ice.
    private static final class Layers extends RenderType {
        static final RenderType ICE = layer(true), MIST = layer(false);

        private Layers() {
            super("space_slash", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS,
                    0, false, false, () -> {}, () -> {});
        }
        private static RenderType layer(boolean solid) {
            return create(solid ? "space_slash_ice" : "space_slash_mist", DefaultVertexFormat.POSITION_TEX_COLOR,
                    VertexFormat.Mode.QUADS, 262144, false, false, CompositeState.builder()
                    .setShaderState(new ShaderStateShard(() -> SpaceSlashRenderer.shader))
                    .setTransparencyState(solid ? NO_TRANSPARENCY : TRANSLUCENT_TRANSPARENCY)
                    .setWriteMaskState(solid ? COLOR_DEPTH_WRITE : COLOR_WRITE)
                    .setDepthTestState(LEQUAL_DEPTH_TEST).setCullState(NO_CULL).createCompositeState(false));
        }
    }

    private static final class Geometry implements SpaceSlashRig.Sink {
        private final PoseStack.Pose transform;
        private final MultiBufferSource buffers;
        private VertexConsumer vertices;
        private boolean metal, haze;

        Geometry(PoseStack.Pose transform, MultiBufferSource buffers) {
            this.transform = transform;
            this.buffers = buffers;
        }
        @Override public void beginPass(int material) {
            metal = material == SpaceSlashField.SOLID;
            boolean next = material == SpaceSlashField.HAZE;
            if (vertices == null || haze != next) {
                haze = next;
                vertices = buffers.getBuffer(next ? Layers.MIST : Layers.ICE);
            }
        }
        @Override public void vertex(float x, float y, float z, int argb, float u, float v) {
            // Packed ARGB holds coverage, material and the per-entity clock. A=0 selects opaque metal.
            vertices.addVertex(transform, x, y, z).setUv(u, v).setColor(metal ? argb & 0xffffff : argb);
        }
    }

    @EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
    public static final class Scene {
        private static final Set<SpaceSlashEntity> active=Collections.newSetFromMap(new WeakHashMap<>());
        private static final Set<SpaceSlashEntity> sounded=Collections.newSetFromMap(new WeakHashMap<>());
        private static PostChain lens;
        private static int width,height;
        private static boolean failed;
        static void releaseLens() {
            if (lens!=null) lens.close();
            lens=null;
            failed=false;
        }
        @SubscribeEvent public static void join(EntityJoinLevelEvent e) {
            if (e.getLevel().isClientSide() && e.getEntity() instanceof SpaceSlashEntity s) active.add(s);
        }
        private static final Map<SpaceSlashEntity,Runnable> unbind = new IdentityHashMap<>();
        private static final boolean hasAnimator = net.neoforged.fml.ModList.get().isLoaded("playeranimator");

        // Iron's animation factory is layer 42. Leave every other bone and first-person mode to it.
        private static Runnable bind(SpaceSlashEntity slash, net.minecraft.client.player.AbstractClientPlayer player) {
            var stack = dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess.getPlayerAnimLayer(player);
            var layer = new SpaceSlashArms(t -> slash.isRemoved() || player.isRemoved() ? -1 :
                    slash.animationFrame((float)t), () -> playback);
            stack.addAnimLayer(43, layer);
            return () -> stack.removeLayer(layer);
        }

        private static void clear(SpaceSlashEntity slash) {
            active.remove(slash);
            sounded.remove(slash);
            Runnable cleanup = unbind.remove(slash);
            if (cleanup != null) cleanup.run();
        }
        @SubscribeEvent public static void leave(EntityLeaveLevelEvent e) {
            if (!e.getLevel().isClientSide()) return;
            if (e.getEntity() instanceof SpaceSlashEntity s) clear(s);
        }
        @SubscribeEvent public static void unload(net.neoforged.neoforge.event.level.LevelEvent.Unload e) {
            if (!e.getLevel().isClientSide()) return;
            for (var slash : List.copyOf(active)) if (slash.level() == e.getLevel()) clear(slash);
        }
        @SubscribeEvent public static void playbackTick(ClientTickEvent.Post e) {
            var mc=Minecraft.getInstance();
            if(mc.isPaused()) return;
            for(var s:active) {
                if(s.level()!=mc.level || s.frame(0)<0) continue;
                if (hasAnimator && !unbind.containsKey(s)
                        && s.caster() instanceof net.minecraft.client.player.AbstractClientPlayer player)
                    unbind.put(s, bind(s, player));
                if(sounded.add(s) && s.frame(0)<18) mc.getSoundManager().play(new EntityBoundSoundInstance(
                        FuriosoContent.SPACE_SLASH_AUDIO.get(),SoundSource.PLAYERS,1,1,s,s.getId()));
            }
        }
        private static Vector4f project(RenderLevelStageEvent e,Vec3 point) {
            Vec3 r=point.subtract(e.getCamera().getPosition());
            var v=new Vector4f((float)r.x,(float)r.y,(float)r.z,1);
            v.mul(e.getModelViewMatrix()).mul(e.getProjectionMatrix());
            return v;
        }
        private static Vec3 world(SpaceSlashEntity effect, float partial, P socket) {
            Vec3 offset = new Vec3(socket.x(),socket.y(),socket.z())
                    .yRot((float)Math.toRadians(-90-effect.getYRot()));
            return effect.getPosition(partial).add(offset);
        }

        @SubscribeEvent public static void distort(RenderLevelStageEvent event) {
            if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL || active.isEmpty()
                    || failed || playback==null || shader==null) return;
            var mc=Minecraft.getInstance();
            if(mc.level==null || mc.getCameraEntity()==null) return;
            float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
            Vec3 eye=event.getCamera().getPosition();
            float f=-1;
            SpaceSlashEntity nearest=null;
            double closest=32*32;
            boolean owner=false;
            float x=.5f,y=.5f;
            for(var s:active) {
                if(s.level()!=mc.level || s.isRemoved()) continue;
                float time=SpaceSlashPlayback.visualTime(s.animationFrame(partial));
                if(!SpaceSlashPlayback.hasLens(time)) continue;
                boolean self=s.caster()==mc.getCameraEntity();
                double distance=eye.distanceToSqr(s.along(5.3));
                if(!self && (owner || distance>=closest)) continue;
                // The first flash travels with the thrust. The cut and the final blast share a fixed epicentre.
                Vec3 focus=world(s,partial,time>=190 ? SpaceSlashField.IMPACT : playback.tip(time));
                var center=project(event,focus);
                if(center.w<.01f && !self) continue;
                float cx=center.w>.01f ? .5f+.5f*center.x/center.w : .5f;
                float cy=center.w>.01f ? .5f+.5f*center.y/center.w : .5f;
                if(self) {
                    cx=Math.clamp(cx,.12f,.88f);
                    cy=Math.clamp(cy,.12f,.88f);
                } else {
                    if(cx<-.05f || cx>1.05f || cy<-.05f || cy>1.05f) continue;
                    if(mc.level.clip(new ClipContext(eye,focus,ClipContext.Block.COLLIDER,
                            ClipContext.Fluid.NONE,mc.getCameraEntity())).getType()!=HitResult.Type.MISS) continue;
                }
                f=time;nearest=s;closest=distance;owner=self;x=cx;y=cy;
            }
            if(nearest==null) return;
            var target=mc.getMainRenderTarget();
            try {
                if(lens==null) {
                    lens=new PostChain(mc.getTextureManager(),mc.getResourceManager(),target,EOTPCore.id("shaders/post/space_slash.json"));
                    width=height=0;
                }
                if(width!=target.width || height!=target.height) {
                    width=target.width; height=target.height; lens.resize(width,height);
                }
                float strength=owner ? 1f : Math.min(1f,8f/(float)Math.sqrt(Math.max(1,closest)));
                lens.setUniform("CenterX",x);lens.setUniform("CenterY",y);
                lens.setUniform("Stab",SpaceSlashPlayback.stab(f));
                lens.setUniform("Burst",SpaceSlashPlayback.burst(f));
                var start=project(event,world(nearest,partial,playback.tip(181)));
                var end=project(event,world(nearest,partial,playback.tip(f)));
                lens.setUniform("FromX",start.w>.01f ? .5f+.5f*start.x/start.w : x);
                lens.setUniform("FromY",start.w>.01f ? .5f+.5f*start.y/start.w : y);
                lens.setUniform("ToX",end.w>.01f ? .5f+.5f*end.x/end.w : x);
                lens.setUniform("ToY",end.w>.01f ? .5f+.5f*end.y/end.w : y);
                lens.setUniform("Frame",f);
                lens.setUniform("Strength",strength);
                lens.setUniform("Ice",1f);
                var depth=lens.getTempTarget("saved_depth");
                depth.copyDepthFrom(target);
                try {
                    lens.process(partial);
                } finally {
                    target.copyDepthFrom(depth);
                }
            } catch(IOException | RuntimeException ex) {
                releaseLens(); failed=true;
                com.mojang.logging.LogUtils.getLogger().error("Could not load space slash refraction",ex);
            } finally { target.bindWrite(true); }
        }
    }
}
