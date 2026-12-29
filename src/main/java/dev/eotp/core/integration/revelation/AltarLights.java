package dev.eotp.core.integration.revelation;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.eotp.core.CoreClientConfig;
import dev.eotp.core.EOTPCore;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

@EventBusSubscriber(modid = EOTPCore.MOD_ID, value = Dist.CLIENT)
public final class AltarLights {
    private static volatile java.util.Set<BlockPos> hiddenCaps=java.util.Set.of();
    static boolean hidden(BlockPos pos){return hiddenCaps.contains(pos);}
    private static void updateCaps(Minecraft mc,java.util.Set<BlockPos> next){
        var previous=hiddenCaps;
        if(previous.equals(next))return;
        hiddenCaps=java.util.Set.copyOf(next);
        for(var pos:previous)if(!next.contains(pos))mc.levelRenderer.setBlocksDirty(pos.getX()-1,pos.getY()-1,pos.getZ()-1,pos.getX()+1,pos.getY()+1,pos.getZ()+1);
        for(var pos:next)if(!previous.contains(pos))mc.levelRenderer.setBlocksDirty(pos.getX()-1,pos.getY()-1,pos.getZ()-1,pos.getX()+1,pos.getY()+1,pos.getZ()+1);
    }
    private static final Map<BlockPos,RevelationStructure.Form> formed = new HashMap<>();
    // Only keep the altar centres. Pedestals and tier parts may be in other chunks.
    private static final Map<Long, Set<BlockPos>> candidates = new HashMap<>();
    private static WeakReference<ClientLevel> world = new WeakReference<>(null);
    private static long nextScan;
    private static final int RADIUS = 4, WIDTH = 2 * RADIUS + 1;
    // The old search radius was measured at the north pedestal, three blocks north of the centre.
    private static final int SWEEP = WIDTH * (WIDTH + 1);
    private static int cursor;
    private static boolean warming;
    private static final ResourceLocation ALTAR = ResourceLocation.parse("kubejs:holystone_ritual_altar");
    private static final ResourceLocation PEDESTAL = ResourceLocation.parse("kubejs:holystone_ritual_pedestal");

    private static void clear() {
        world.clear();
        candidates.clear();
        formed.clear();
        hiddenCaps = Set.of();
        nextScan = Long.MIN_VALUE;
        cursor = 0;
        warming = true;
    }

    private static boolean active(ClientLevel level) {
        if (level != Minecraft.getInstance().level || !CoreClientConfig.ALTAR_FORMATION_EFFECTS.get()) return false;
        if (!world.refersTo(level)) {
            clear();
            world = new WeakReference<>(level);
        }
        return true;
    }

    private static void remember(BlockPos pos) {
        candidates.computeIfAbsent(ChunkPos.asLong(pos), key -> new HashSet<>()).add(pos.immutable());
    }

    static void placed(LevelReader level, BlockPos pos) {
        if (level instanceof ClientLevel client && active(client)) remember(pos);
    }

    private static void index(LevelChunk chunk) {
        var entities = chunk.getBlockEntities();
        if (entities.isEmpty()) return;
        var altar = BuiltInRegistries.BLOCK.get(ALTAR);
        var pedestal = BuiltInRegistries.BLOCK.get(PEDESTAL);
        for (var pos : entities.keySet()) {
            var state = chunk.getBlockState(pos);
            if (state.is(altar)) {
                remember(pos);
            } else if (state.is(pedestal)) {
                // Preserve discovery via the north pedestal if the central BE has not arrived yet.
                var origin = pos.south(3);
                var level = chunk.getLevel();
                if (level.isLoaded(origin) && level.getBlockState(origin).is(altar)) remember(origin);
            }
        }
    }

    @SubscribeEvent public static void load(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ClientLevel level && event.getChunk() instanceof LevelChunk chunk && active(level)) {
            candidates.remove(chunk.getPos().toLong());
            index(chunk);
        }
    }

    @SubscribeEvent public static void unload(ChunkEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel level && world.refersTo(level)) {
            var chunk = event.getChunk().getPos();
            candidates.remove(chunk.toLong());
            // Unload fires before the chunk is dropped. Only nearby formations need an early recheck.
            for (var origin : formed.keySet()) {
                if (chunk.getChessboardDistance(origin.getX() >> 4, origin.getZ() >> 4) <= 1) {
                    nextScan = Long.MIN_VALUE;
                    break;
                }
            }
        }
    }

    @SubscribeEvent public static void leave(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel level && world.refersTo(level)) clear();
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { clear(); }

    static void tick(Minecraft mc) {
        var level = mc.level;
        if (level == null || !active(level)) {
            if (level != null && world.refersTo(level)) updateCaps(mc, Set.of());
            if (!world.refersTo(null) || !candidates.isEmpty() || !formed.isEmpty()) clear();
            return;
        }
        if (mc.player == null) return;
        long now = level.getGameTime();
        if (!warming && now < nextScan) return;
        var center = mc.player.chunkPosition();
        // Recover preloaded chunks over eight ticks on enable. Then repair missed updates two chunks at a time.
        int batch = warming ? Math.ceilDiv(SWEEP, 8) : 2;
        for (int i = 0; i < batch; i++) {
            int x = center.x - RADIUS + cursor % WIDTH;
            int z = center.z - RADIUS + cursor / WIDTH;
            var chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
            if (chunk != null) index(chunk);
            if (++cursor == SWEEP) {
                cursor = 0;
                warming = false;
                break;
            }
        }
        if (now < nextScan) return;
        nextScan = now + 8;
        if (candidates.isEmpty() && formed.isEmpty()) return;
        var next = new HashSet<BlockPos>();
        formed.clear();
        var altar = BuiltInRegistries.BLOCK.get(ALTAR);
        for (var it = candidates.values().iterator(); it.hasNext();) {
            var positions = it.next();
            positions.removeIf(pos -> !level.isLoaded(pos) || !level.getBlockState(pos).is(altar));
            if (positions.isEmpty()) it.remove();
            for (var origin : positions) {
                var north = origin.north(3);
                int x = north.getX() >> 4, z = north.getZ() >> 4;
                if (center.getChessboardDistance(x, z) > RADIUS) continue;
                var chunk = level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false);
                if (chunk == null || !chunk.getBlockEntities().containsKey(north)) continue;
                var form=RevelationStructure.match(mc.level,origin);
                if(form.tier()>0) {
                    formed.put(origin,form);
                    for(var part:RevelationStructure.parts(form.rotation()))
                        if(part.cap() && part.tier()<=form.tier())next.add(origin.offset(part.offset()));
                }
            }
        }
        updateCaps(mc,next);
    }

    // Both the cinematic and the block-entity renderer supply a pose centered on the altar.
    static void drawRays(com.mojang.blaze3d.vertex.PoseStack pose, net.minecraft.client.renderer.MultiBufferSource.BufferSource buffers,
            net.minecraft.client.Camera camera, BlockPos origin, net.minecraft.world.level.block.Rotation rotation,
            int formedTier, double seconds, float age) {
        if (age < 0 || age >= RevelationStructure.RAY_TICKS) return;
        Vec3 cameraLocal = camera.getPosition().subtract(Vec3.atCenterOf(origin));
        var level = Minecraft.getInstance().level;
        if (level == null) return;
        // Check the same orientation that the server admitted, including the bases and shafts.
        // A missing lower tier also removes every higher tier from this opening.
        int actualTier = RevelationStructure.formedTier(level, origin, rotation);
        for (var part : RevelationStructure.parts(rotation)) {
            if (!part.cap() || part.tier() > Math.min(formedTier, actualTier)) continue;
            var start = dev.eotp.core.CoreClientConfig.ALTAR_FORMATION_EFFECTS.get()
                ? PillarLightRenderer.center(part, seconds) : Vec3.atLowerCornerOf(part.offset());
            PillarLightRenderer.ray(pose, buffers, camera, start, new Vec3(0, .47, 0),
                cameraLocal, part.tier(), age, 1);
        }
    }

    static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
            draw(event,false);
            return;
        }
        if (formed.isEmpty()) return;
        // This chunk pass runs before LevelRenderer installs the entity model-view.
        // Use exactly the chunk's view for opaque cores and the restored pillar tops.
        var view = RenderSystem.getModelViewStack();
        view.pushMatrix();
        try {
            view.set(event.getModelViewMatrix());
            RenderSystem.applyModelViewMatrix();
            draw(event,false);
        } finally {
            view.popMatrix();
            RenderSystem.applyModelViewMatrix();
        }
    }
    static void draw(net.neoforged.neoforge.client.event.RenderLevelStageEvent event,boolean haloCapture) {
        boolean corePass=event.getStage()==RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS;
        if(!haloCapture && !corePass && event.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        var mc=Minecraft.getInstance();
        if(mc.level==null)return;
        var buffers=mc.renderBuffers().bufferSource();
        var camera=event.getCamera().getPosition();
        var pose=event.getPoseStack();
        float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double seconds=(mc.level.getGameTime()%864000L+partial)/20.0;
        var shot=LiveRitual.sample(partial);
        if(!haloCapture&&!corePass&&shot!=null&&shot.frame()<0){
            var tag=mc.player.getPersistentData().getCompound(RitualStart.KEY);
            var origin=BlockPos.of(tag.getLong("position"));
            var delta=Vec3.atCenterOf(origin).subtract(camera);
            pose.pushPose();pose.translate(delta.x,delta.y,delta.z);
            var rotation=net.minecraft.world.level.block.Rotation.values()[tag.getInt("turn")];
            float age=RevelationStructure.RAY_TICKS+shot.frame()/1.5f;
            drawRays(pose,buffers,event.getCamera(),origin,rotation,tag.getInt("formed"),seconds,age);
            pose.popPose();
        }
        if(!corePass && !haloCapture && RevelationClient.compositingHalos())return;
        for(var entry:formed.entrySet()) {
            var origin=entry.getKey(); var form=entry.getValue();
            var relative=Vec3.atCenterOf(origin).subtract(camera);
            
            pose.pushPose();pose.translate(relative.x,relative.y,relative.z);
            for(var part:RevelationStructure.parts(form.rotation())) {
                if(!part.cap() || part.tier()>form.tier())continue;
                if(mc.level.getBlockState(origin.offset(part.offset()))!=part.state())continue;
                PillarLightRenderer.orb(pose,buffers,event.getCamera(),PillarLightRenderer.center(part,seconds),part.tier(),seconds,corePass);
                if(!corePass)continue;
                var cap=origin.offset(part.offset());
                // Vanilla culls the top of an opaque column against its physical cap.
                var under=cap.below();
                var state=mc.level.getBlockState(under);
                var model=mc.getBlockRenderer().getBlockModel(state);
                var random=net.minecraft.util.RandomSource.create(state.getSeed(under));
                var top=model.getQuads(state,net.minecraft.core.Direction.UP,random);
                var sheet=net.minecraft.client.renderer.Sheets.cutoutBlockSheet();
                pose.pushPose();
                pose.translate(part.offset().getX()-.5,part.offset().getY()-1.5,part.offset().getZ()-.5);
                for(var q:top)buffers.getBuffer(sheet).putBulkData(pose.last(),q,1f,1f,1f,1f,
                        net.minecraft.client.renderer.LevelRenderer.getLightColor(mc.level,cap),net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                buffers.endBatch(sheet);pose.popPose();
            }
            pose.popPose();
        }
    }
}
