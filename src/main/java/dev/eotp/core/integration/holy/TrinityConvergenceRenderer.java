package dev.eotp.core.integration.holy;

import com.mojang.blaze3d.vertex.PoseStack;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.behemoth.HymnBehemoth;

import dev.eotp.core.integration.voidschool.FuriosoContent;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class TrinityConvergenceRenderer extends EntityRenderer<TrinityConvergenceEntity> {
    public TrinityConvergenceRenderer(EntityRendererProvider.Context context){super(context);}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(FuriosoContent.CONVERGENCE.get(),TrinityConvergenceRenderer::new);
    }
    @SubscribeEvent public static void attach(net.neoforged.neoforge.client.event.EntityRenderersEvent.AddLayers event) {
        for(var skin:event.getSkins()) {
            net.minecraft.client.renderer.entity.player.PlayerRenderer player=event.getSkin(skin);
            if(player!=null) player.addLayer(new Palms(player));
        }
    }

    // Read the pose after PlayerAnimator and the vanilla player model have positioned both arms.
    private static final class Palms extends net.minecraft.client.renderer.entity.layers.RenderLayer<
            net.minecraft.client.player.AbstractClientPlayer,net.minecraft.client.model.PlayerModel<net.minecraft.client.player.AbstractClientPlayer>> {
        Palms(net.minecraft.client.renderer.entity.player.PlayerRenderer renderer){super(renderer);}
        @Override public void render(PoseStack pose,MultiBufferSource buffers,int light,net.minecraft.client.player.AbstractClientPlayer player,
                  float swing,float amount,float partial,float age,float yaw,float pitch) {
            var entry=Frame.bases.get(player.getId());
            if(entry==null)return;
            var midpoint=new org.joml.Vector3f();
            for(var arm:net.minecraft.world.entity.HumanoidArm.values()) {
                pose.pushPose();
                getParentModel().translateToHand(arm,pose);
                var hand=pose.last().pose().transformPosition(new org.joml.Vector3f(0,.625f,0));
                midpoint.add(entry.transformPosition(hand));pose.popPose();
            }
            Frame.hands.put(player.getId(),player.getPosition(partial).add(new net.minecraft.world.phys.Vec3(midpoint.mul(.5f))));
        }
    }

    @Override public ResourceLocation getTextureLocation(TrinityConvergenceEntity e){return InventoryMenu.BLOCK_ATLAS;}
    @Override public void render(TrinityConvergenceEntity e,float yaw,float partial,PoseStack p,MultiBufferSource buffers,int light){
        Frame.visible.add(e);
    }

    @EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
    public static final class Frame {
        private static final java.util.Set<TrinityConvergenceEntity> visible=new java.util.LinkedHashSet<>();
        // The optical field extends well beyond the projectile origin's section.
        // Vanilla/modded entity occlusion is appropriate for the caster, but not for this field.
        private static final java.util.Set<TrinityConvergenceEntity> fields=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
        private static final java.util.Set<HymnBehemoth> bearers=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());
        @SubscribeEvent public static void tremor(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles event) {
            if(fields.isEmpty() && bearers.isEmpty())return;
            var mc=net.minecraft.client.Minecraft.getInstance();
            if(mc.level==null || mc.isPaused())return;
            double scale=mc.options.screenEffectScale().get();
            if(scale<=0.)return;
            var eye=event.getCamera().getPosition();
            float partial=(float)event.getPartialTick();
            double gain=0.,clock=0.;
            for(var f:fields) {
                if(f.isRemoved()||f.level()!=mc.level||!f.released())continue;
                double tick=f.age(partial)/20.-4.88;
                if(tick<0)continue;
                double amp=ConvergenceWave.shake(tick,eye.distanceTo(f.getPosition(partial).add(f.impactOffset())),false);
                if(amp>gain){gain=amp;clock=tick;}
            }
            for(var boss:bearers){
                if(!boss.isAlive()||boss.level()!=mc.level||boss.move()!=HymnBehemoth.Move.FUSION)continue;
                double tick=boss.moveTime(partial)/20.;
                for(int i=0;i<3;i++){
                    double age=tick-ConvergenceWave.landing(i);
                    if(age<0.||age>1.69)continue;
                    var local=new net.minecraft.world.phys.Vec3(ConvergenceWave.landingX(i),1./16.,ConvergenceWave.landingZ(i));
                    var center=boss.getPosition(partial).add(local.yRot((float)Math.toRadians(180-boss.facing())));
                    double amp=ConvergenceWave.shake(age*3.,eye.distanceTo(center),true);
                    if(amp>gain){gain=amp;clock=age;}
                }
            }
            if(gain<=0.)return;
            // Clamp combined overlapping casts to the strongest one.
            gain*=scale;
            event.setPitch(event.getPitch()+(float)(gain*ConvergenceWave.pitch(clock)));
            event.setYaw(event.getYaw()+(float)(gain*ConvergenceWave.yaw(clock)));
            event.setRoll(event.getRoll()+(float)(gain*ConvergenceWave.roll(clock)));
        }
        @SubscribeEvent public static void joined(net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) {
            if(event.getLevel().isClientSide() && event.getEntity() instanceof TrinityConvergenceEntity field)fields.add(field);
            if(event.getLevel().isClientSide() && event.getEntity() instanceof HymnBehemoth b)bearers.add(b);
        }
        @SubscribeEvent public static void left(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent event) {
            if(event.getLevel().isClientSide() && event.getEntity() instanceof TrinityConvergenceEntity field)fields.remove(field);
            if(event.getLevel().isClientSide() && event.getEntity() instanceof HymnBehemoth b)bearers.remove(b);
        }
        private static final java.util.Set<TrinityConvergenceEntity> heard=java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

        private static final java.util.Map<Integer,org.joml.Matrix4f> bases=new java.util.HashMap<>();
        private static final java.util.Map<Integer,net.minecraft.world.phys.Vec3> hands=new java.util.HashMap<>();
        private static final java.util.Map<TrinityConvergenceEntity,net.minecraft.world.phys.Vec3> corrections=new java.util.WeakHashMap<>();
        @SubscribeEvent public static void poseBase(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre event) {
            var player=event.getEntity();
            var magic=io.redspace.ironsspellbooks.api.magic.MagicData.getPlayerMagicData(player);
            if(magic.isCasting() && TrinityConvergenceSpell.ID.toString().equals(magic.getCastingSpellId()))
                bases.put(player.getId(),new org.joml.Matrix4f(event.getPoseStack().last().pose()).invertAffine());
        }
        @SubscribeEvent public static void draw(net.neoforged.neoforge.client.event.RenderLevelStageEvent event){
            var stage=event.getStage();
            if(stage==net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY){visible.clear();bases.clear();hands.clear();return;}
            boolean drawWorld=stage==net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
            if(!drawWorld)return;
            visible.addAll(fields);
            if(visible.isEmpty())return;
            var mc=net.minecraft.client.Minecraft.getInstance();
            var buffers=mc.renderBuffers().bufferSource();var p=event.getPoseStack();
            var camera=event.getCamera().getPosition();
            float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
            for(var e:visible){
                if(e.isRemoved() || e.level()!=mc.level || e.position().distanceToSqr(camera)>160*160)continue;
                if(heard.add(e) && e.age(0)<6)
                    mc.getSoundManager().play(new net.minecraft.client.resources.sounds.EntityBoundSoundInstance(
                        FuriosoContent.CONVERGENCE_AUDIO.get(),net.minecraft.sounds.SoundSource.PLAYERS,1,1,e,e.getId()));
                var pos=e.getPosition(partial).subtract(camera);
                p.pushPose();p.translate(pos.x,pos.y,pos.z);drawRig(e,partial,p,buffers);p.popPose();
            }
            buffers.endBatch();
            visible.clear();
        }
    }
    private static void drawRig(TrinityConvergenceEntity e,float partial,PoseStack p,MultiBufferSource buffers) {
        double time=e.age(partial)/20.;
        var aim=e.aim();
        float heading=(float)Math.atan2(-aim.z,aim.x);
        if(time<4.96){
            var offset=Frame.corrections.getOrDefault(e,net.minecraft.world.phys.Vec3.ZERO);
            var hand=Frame.hands.get(e.casterId());
            if(!e.released() && hand!=null) {
                double tick=time*20;
                var up=new net.minecraft.world.phys.Vec3(-aim.x*aim.y,1-aim.y*aim.y,-aim.z*aim.y).normalize();
                offset=hand.subtract(e.getPosition(partial)).subtract(aim.scale(TrinityConvergenceEntity.fusedX(tick)/16))
                        .subtract(up.scale((TrinityConvergenceEntity.fusedY(tick)-21)/16));
                Frame.corrections.put(e,offset);
            }
            if(e.released())offset=offset.scale(Math.clamp((4.88-time)/1.48,0,1));
            p.pushPose();p.translate(offset.x,offset.y,offset.z);
            ConvergenceAppearance.launch(p,buffers,time,heading,(float)Math.asin(Math.clamp(aim.y,-1,1)),e.getPosition(partial).add(offset));
            p.popPose();
        }
        ConvergenceAppearance.infall(e,p,buffers,time);
        if(time>=4.88){
            var offset=e.impactOffset();
            p.pushPose();p.translate(offset.x,offset.y,offset.z); 
            ConvergenceAppearance.horizon(p,buffers,time-4.88);
            p.popPose();
        }
    }
}
