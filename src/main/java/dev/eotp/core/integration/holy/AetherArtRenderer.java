package dev.eotp.core.integration.holy;

import com.mojang.blaze3d.vertex.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.revelation.AltarRig;
import dev.eotp.core.integration.voidschool.FuriosoContent;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import dev.eotp.core.client.fx.*;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class AetherArtRenderer extends EntityRenderer<AetherArtEntity> {
    public AetherArtRenderer(EntityRendererProvider.Context context){super(context);}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(FuriosoContent.AETHER_ART.get(),AetherArtRenderer::new);
    }
    @Override public ResourceLocation getTextureLocation(AetherArtEntity e){return net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS;}
    @Override public void render(AetherArtEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource out,int light){
        Frame.visible.add(e);
    }

    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent e) {
        e.registerReloadListener((ResourceManagerReloadListener) manager -> {
            try(var density=manager.open(EOTPCore.id("shaders/aether_volume.fsh"));
                var vertex=manager.open(EOTPCore.id("shaders/aether_weave.vsh"));
                var strands=manager.open(EOTPCore.id("shaders/aether_weave.fsh"))) {
                var next = new AetherVolume(new String(density.readAllBytes(), StandardCharsets.UTF_8),
                        new String(vertex.readAllBytes(), StandardCharsets.UTF_8),
                        new String(strands.readAllBytes(), StandardCharsets.UTF_8));
                if(RenderSystem.isOnRenderThread()) Frame.replace(next);
                else RenderSystem.recordRenderCall(()->Frame.replace(next));
            } catch(IOException cause) { throw new UncheckedIOException("Aether beam shader",cause); }
        });
    }

    public static final class Frame {
        private static AetherVolume volume = new AetherVolume("","","");
        private static void replace(AetherVolume next) {
            volume.close();
            volume=next;
        }
        private static final Set<AetherArtEntity> visible = new LinkedHashSet<>();

        public static void draw(RenderLevelStageEvent event) {
            var stage = event.getStage();
            if (stage == RenderLevelStageEvent.Stage.AFTER_SKY) { visible.clear(); volume.beginFrame(); return; }
            boolean cover = stage == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
            if ((!cover && stage != RenderLevelStageEvent.Stage.AFTER_LEVEL) || visible.isEmpty()) return;
            if(cover) volume.reset();
            var mc = Minecraft.getInstance();
            var buffers = mc.renderBuffers().bufferSource();
            var camera = event.getCamera();
            var eye = camera.getPosition();
            var pose = event.getPoseStack();
            float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
            for (var e : visible) {
                if (e.isRemoved() || e.level() != mc.level) continue;
                var pos = e.getPosition(partial);
                pose.pushPose();
                pose.translate(pos.x-eye.x, pos.y-eye.y, pos.z-eye.z);
                drawArt(e, partial, pose, buffers, camera.getYRot(), cover);
                pose.popPose();
            }
            buffers.endBatch();
            if(cover) volume.prepare(event.getModelViewMatrix(),event.getProjectionMatrix());
            else {
                volume.finish();
                visible.clear();
            }
        }
    }

    private static void drawArt(AetherArtEntity e, float partial, PoseStack pose, MultiBufferSource out,
                                float cameraYaw, boolean cover) {
        double ticks=e.age(partial);
        if(ticks<0)return;
        if(cover) Frame.volume.origin(pose.last().pose());
        pose.pushPose();
        // Keep the solar disc facing the observer and anchor the lance array to the caster.
        float heading=e.art()==AetherArtSpell.Art.PHOENIX?cameraYaw:e.getYRot();
        pose.mulPose(Axis.YP.rotationDegrees(180-heading));
        if(e.art()==AetherArtSpell.Art.PHOENIX){
            double dt=e.released()?ticks-e.release():-1;
            double seconds=dt<0?Math.min(5.59,ticks/20):5.6+dt/20;
            if(dt>=0)pose.scale(1,(float)(AetherArtEntity.sunHeight(e.release())/5.8),1);
            pose.translate(-1.9,0,0);
            AltarRig.drawSpell("aether_art_phoenix",pose,out,seconds,cover,Frame.volume);
            if(dt>=0 && !cover)ArtFlash.draw(new InkPass(pose,out,LiveInk.Family.HEAVEN,false),dt);
        }else{
            pose.translate(-2,0,0);
            String prefix=e.art().path()+"_lv";
            if(e.rank()<=5)AltarRig.drawSpell(prefix+e.rank(),pose,out,ticks/20,cover,Frame.volume);
            else for(int i=Math.max(0,(int)((ticks-e.firstHit()-20)/e.spacing()));i<e.rank();i++){
                double local=ticks-i*e.spacing();
                if(local<0)break;
                if(local<=e.firstHit()+18)AltarRig.drawSpell(prefix+"1",pose,out,local/20,cover,Frame.volume);
            }
        }
        pose.popPose();
        InkPass glow=null; Sight basis=null;
        if(cover){
            if(e.art()==AetherArtSpell.Art.PHOENIX) {
                if(e.released()) AetherImpact.gammaContact(Frame.volume,pose.last().pose(),(ticks-e.release())/20.-.18);
            }else AetherImpact.contact(Frame.volume,pose.last().pose(),e.art()==AetherArtSpell.Art.NEPTUNE?0:1,ticks,e.rank(),e.firstHit(),e.spacing());
        }
        if(!cover){
            glow=new InkPass(pose,out,LiveInk.Family.HEAVEN,false);
            basis=new Sight(pose.last().pose().getUnnormalizedRotation(new org.joml.Quaternionf()).conjugate());
            if(e.art()==AetherArtSpell.Art.PHOENIX){
                if(e.released())AetherImpact.gamma(glow,basis,(ticks-e.release())/20.-.18,false);
            }else AetherImpact.pulses(glow,basis,e.art()==AetherArtSpell.Art.NEPTUNE?0:1,ticks,e.rank(),e.firstHit(),e.spacing());
        }
        if(e.art()==AetherArtSpell.Art.PHOENIX&&!e.released()){
            var sun=new Vec3(0,AetherArtEntity.sunHeight(ticks),0);
            for(int slot=0;slot<3;slot++){
                var target=e.locked(slot);
                if(target==null)continue;
                var end=target.getPosition(partial).add(0,target.getBbHeight()*.5,0).subtract(e.position());
                var direction=end.subtract(sun).normalize();
                Vec3 start=sun.add(direction.scale(Math.min(1.83,end.distanceTo(sun)*.6)));
                double length=end.distanceTo(start);
                if(length<1e-4)continue;
                pose.pushPose();
                pose.translate(start.x,start.y,start.z);
                pose.mulPose(new org.joml.Quaternionf().rotationTo(0,1,0,(float)direction.x,(float)direction.y,(float)direction.z));
                pose.scale(1,(float)length,1);
                if(cover) AetherBeamMesh.TRACKING.enqueue(Frame.volume,pose.last().pose(),36,ticks/20.,slot);
                pose.popPose();
                if(cover) AetherImpact.focusContact(Frame.volume,pose.last().pose(),slot,ticks/20.,end.x,end.y,end.z);
                else AetherImpact.focus(glow,basis,slot,ticks/20.,end.x,end.y,end.z);
            }
        }
    }
}
