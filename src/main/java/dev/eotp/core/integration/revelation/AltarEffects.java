package dev.eotp.core.integration.revelation;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.client.fx.InkPass;
import dev.eotp.core.client.fx.LiveInk;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import dev.latvian.mods.kubejs.block.entity.KubeBlockEntity;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import static java.lang.Math.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,bus=EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class AltarEffects implements BlockEntityRenderer<KubeBlockEntity> {
    @EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
    public static final class RoarCamera {
        private static final Map<KubeBlockEntity,Long> nearby=new WeakHashMap<>();
        private static final double[] curve={0.008, 0.057, 0.084, 0.167, 0.205, 0.286, 0.383, 0.92, 0.994, 1.0, 0.8, 0.936, 0.689, 0.859, 0.809, 0.874, 0.724, 0.668, 0.639, 0.618, 0.641, 0.701, 0.655, 0.637, 0.782, 0.785, 0.905, 0.935, 0.895, 0.892, 0.796, 1.0, 1.0, 0.937, 0.83, 0.718, 0.879, 0.917, 0.747, 0.785, 1.0, 0.826, 0.818, 1.0, 0.853, 0.874, 1.0, 1.0, 0.854, 0.918, 0.904, 0.879, 1.0, 0.836, 0.706, 0.762, 0.829, 0.84, 0.758, 0.706, 0.751, 0.821, 1.0, 0.934, 0.927, 0.837, 0.898, 0.832, 0.877, 0.809, 0.871, 0.91, 0.788, 0.869, 0.746, 0.864, 0.79, 0.782, 0.751, 0.823, 0.772, 0.77, 0.725, 0.678, 0.671, 0.64, 0.622, 0.579, 0.575, 0.587, 0.562, 0.565, 0.531, 0.463, 0.442, 0.446, 0.442, 0.436, 0.456, 0.474, 0.464, 0.474, 0.417, 0.377, 0.316, 0.286, 0.246, 0.218, 0.176, 0.118, 0.074, 0.071, 0.056, 0.059, 0.049, 0.042, 0.046, 0.04, 0.042, 0.033, 0.034, 0.037, 0.031, 0.027, 0.026, 0.025, 0.02, 0.018, 0.016, 0.015, 0.012, 0.01, 0.008, 0.005, 0.003, 0.001, 0.0};
        @SubscribeEvent public static void shake(net.neoforged.neoforge.client.event.ViewportEvent.ComputeCameraAngles e){
            var mc=Minecraft.getInstance();
            if(mc.level==null||nearby.isEmpty())return;
            double strongest=0,phase=0;
            var it=nearby.entrySet().iterator();
            while(it.hasNext()){
                var entry=it.next();var be=entry.getKey();
                if(be==null||be.isRemoved()||be.getLevel()!=mc.level||!be.data.contains(RevelationAltar.ACTIVE)){it.remove();continue;}
                double age=(mc.level.getGameTime()-entry.getValue()+e.getPartialTick())/20.-10.27;
                if(age<0)continue;
                int frame=(int)(age*30);
                if(frame>=curve.length-1){it.remove();continue;}
                double voice=net.minecraft.util.Mth.lerp(age*30-frame,curve[frame],curve[frame+1]);
                double distance=e.getCamera().getPosition().distanceTo(Vec3.atCenterOf(be.getBlockPos()));
                double amp=smooth(age/.24)*(1-smooth((age-4.02)/.54))*(.22+.78*voice)*(1-smooth((distance-12)/36));
                if(amp>strongest){strongest=amp;phase=age;}
            }
            e.setYaw(e.getYaw()+(float)(strongest*(.53*sin(32*phase)+.19*sin(54*phase+.2))));
            e.setPitch(e.getPitch()+(float)(strongest*(1.02*sin(36*phase+.7)+.32*sin(65*phase))));
            e.setRoll(e.getRoll()+(float)(strongest*.43*sin(27*phase)));
        }
    }
    private final OfferingVfx forging = new OfferingVfx();
    private final Map<KubeBlockEntity,Long> played=new WeakHashMap<>();
    private final Map<KubeBlockEntity,Display> items=new WeakHashMap<>();
    private record Display(net.minecraft.nbt.Tag tag,ItemStack stack){}
    @SubscribeEvent @SuppressWarnings("unchecked")
    public static void register(EntityRenderersEvent.RegisterRenderers event){
        for(var id:List.of(RevelationAltar.ALTAR,RevelationAltar.PEDESTAL)){
            var block=BuiltInRegistries.BLOCK.get(id);
            if(block instanceof EntityBlock eb && eb.newBlockEntity(BlockPos.ZERO,block.defaultBlockState()) instanceof KubeBlockEntity be)
                event.registerBlockEntityRenderer((BlockEntityType<KubeBlockEntity>)be.getType(),ctx->new AltarEffects());
        }
    }
    @Override public AABB getRenderBoundingBox(KubeBlockEntity be){
        return be.data.contains(RevelationAltar.ACTIVE)?new AABB(be.getBlockPos()).inflate(24,41,24):new AABB(be.getBlockPos()).expandTowards(0,1,0);
    }
    @Override public int getViewDistance(){return 96;}
    private static ResourceLocation art(String name){return EOTPCore.id("textures/ritual/altar/"+name+".png");}
    private static double smooth(double x){x=clamp(x,0,1);return x*x*(3-2*x);}
    @Override public void render(KubeBlockEntity be,float partial,PoseStack ps,MultiBufferSource buf,int light,int overlay){
        var level=be.getLevel();if(level==null)return;
        var mc=Minecraft.getInstance();var pos=be.getBlockPos();
        var tag=be.data.get(RevelationAltar.DISPLAY);
        if(tag!=null){
            var cached=items.get(be);
            if(cached==null||!tag.equals(cached.tag)){cached=new Display(tag.copy(),ItemStack.parseOptional(level.registryAccess(),(CompoundTag)tag));items.put(be,cached);}
            double tick=(level.getGameTime()%7200)+partial;
            ps.pushPose();ps.translate(.5,1.18+.055*sin(tick*.07+pos.getX()),.5);ps.mulPose(Axis.YP.rotationDegrees((float)tick*2));
            ps.scale(.48f,.48f,.48f);mc.getItemRenderer().renderStatic(cached.stack,ItemDisplayContext.FIXED,light,overlay,ps,buf,level,0);ps.popPose();
        }
        if(be.data.contains(RevelationAltar.ACTIVE))visible.put(be,this);
    }
    private void drawJob(KubeBlockEntity be,float partial,PoseStack ps,MultiBufferSource buf,boolean cover){
        var level=be.getLevel();var pos=be.getBlockPos();var mc=Minecraft.getInstance();
        var job=be.data.getCompound(RevelationAltar.ACTIVE);String sigil=job.getString("sigil");
        long start=job.getLong("start");double t=(level.getGameTime()-start+partial)/20.0,duration=job.getInt("duration")/20.0;
        boolean holiday=sigil.equals("festive");
        boolean crafting=holiday||sigil.equals("stormflash");
        if(cover){
            if(t<0||t>=duration)return;
            ps.pushPose();ps.translate(.5,0,.5);
            if(crafting)craft(ps,buf,job,pos,holiday,t,true);
            if(sigil.equals("eots"))AltarWindRenderer.draw(ps,buf,t,true);
            ps.popPose();return;
        }
        if(t<0){
            int formedTier=job.getInt("formed");
            if(formedTier>0){
                var rotation=net.minecraft.world.level.block.Rotation.values()[job.getInt("turn")];
                var camera=mc.gameRenderer.getMainCamera();
                float age=(float)(RevelationStructure.RAY_TICKS+t*20);
                ps.pushPose();
                ps.translate(.5,.5,.5);
                AltarLights.drawRays(ps,mc.renderBuffers().bufferSource(),camera,pos,rotation,formedTier,
                    (level.getGameTime()%864000L+partial)/20.0,age);
                ps.popPose();
            }
            return;
        }
        if(t>=duration)return;
        if(!Objects.equals(played.put(be,start),start)&&t<.55&&(sigil.equals("stormflash")||sigil.equals("eots")))
            level.playLocalSound(pos.getX()+.5,pos.getY()+1,pos.getZ()+.5,SoundEvent.createVariableRangeEvent(EOTPCore.id("altar."+sigil)),SoundSource.BLOCKS,1,1,false);
        ps.pushPose();ps.translate(.5,.038,.5);ps.mulPose(Axis.YP.rotationDegrees((float)(-t*2.4)));
        double opacity=crafting?OfferingVfx.opacity(holiday,t):smooth(t/.35)*(.5+.5*smooth((duration-t)/.75));
        seal(ps,buf,sigil,4.42f,(float)opacity,t);
        ps.popPose();ps.pushPose();ps.translate(.5,0,.5);
        if(crafting)craft(ps,buf,job,pos,holiday,t,false);
        if(sigil.equals("eots")){
            RoarCamera.nearby.put(be,start);
            ps.pushPose();ps.mulPose(Axis.YP.rotation(job.getFloat("bearing")-.268f));
            AltarRig.draw("eye_of_the_storm",ps,buf,t);
            AltarWindRenderer.roar(ps,buf,t);
            ps.popPose();if(buf instanceof MultiBufferSource.BufferSource batches)batches.endBatch();
            AltarWindRenderer.draw(ps,buf,t,false);
        }
        ps.popPose();
    }
    private static final Map<KubeBlockEntity,AltarEffects> visible=new LinkedHashMap<>();

    static void drawStage(net.neoforged.neoforge.client.event.RenderLevelStageEvent event){
        var stage=event.getStage();
        if(stage==net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_SKY){visible.clear();return;}
        boolean cover=stage==net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES;
        if(!cover && stage!=net.neoforged.neoforge.client.event.RenderLevelStageEvent.Stage.AFTER_LEVEL)return;
        var mc=Minecraft.getInstance();var camera=event.getCamera().getPosition();var pose=event.getPoseStack();
        var buffers=mc.renderBuffers().bufferSource();float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for(var entry:visible.entrySet()){
            var be=entry.getKey();if(be.isRemoved()||be.getLevel()!=mc.level||!be.data.contains(RevelationAltar.ACTIVE))continue;
            var origin=be.getBlockPos();pose.pushPose();pose.translate(origin.getX()-camera.x,origin.getY()-camera.y,origin.getZ()-camera.z);
            entry.getValue().drawJob(be,partial,pose,buffers,cover);pose.popPose();
        }
        if(!cover){if(!visible.isEmpty())buffers.endBatch();visible.clear();}
    }
    /** One authored seal per ritual. Rotation and exposure use the server clock, never atlas cells. */
    private static void seal(PoseStack pose,MultiBufferSource buffers,String name,float radius,float opacity,double seconds){
        int kind=OpeningSigil.index(name);
        var seal=dev.eotp.core.client.fx.LiveInk.Family.SEAL;
        var type=kind<0?PillarLightRenderer.altarSurface(AltarRig.sigil(name),false):seal.type(false);
        var out=kind<0?buffers.getBuffer(type):seal.draw(buffers,kind,0,seconds);
        for(int j=0;j<4;j++){
            int x=j==1||j==2?1:0,z=j>=2?1:0;
            out.addVertex(pose.last(),(2*x-1)*radius,0,(2*z-1)*radius).setUv(x,z).setColor(1f,1f,1f,opacity);
        }
        if(buffers instanceof MultiBufferSource.BufferSource direct)direct.endBatch(type);
    }
    private static void resultBlock(PoseStack ps,MultiBufferSource buf,net.minecraft.world.level.block.state.BlockState state,double size){
        ps.pushPose();ps.translate(0,2.5,0);ps.scale((float)size,(float)size,(float)size);ps.translate(-.5,-.5,-.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state,ps,buf,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }
    // Render the real result block only once, alongside world block entities. The early
    // mask covers opaque effects and the late colour pass stays depth-tested against terrain.
    private void craft(PoseStack pose, MultiBufferSource buffers, CompoundTag job, BlockPos pos,
                       boolean holiday, double seconds, boolean cover) {
        var camera=Minecraft.getInstance().gameRenderer.getMainCamera();
        if(cover){
            double size=OfferingVfx.resultSize(holiday,seconds);
            if(size>0){
                var result=BuiltInRegistries.BLOCK.get(ResourceLocation.parse(job.getString("result")));
                resultBlock(pose,buffers,result.defaultBlockState(),size);
            }
        }
        var right=camera.rotation().transformPositiveX(new org.joml.Vector3f());
        var up=camera.rotation().transformPositiveY(new org.joml.Vector3f());
        var family=LiveInk.Family.ALTAR;
        var pass=new InkPass(pose,buffers,family,cover);
        boolean distant=camera.getPosition().distanceToSqr(Vec3.atCenterOf(pos))>32*32;
        forging.frame(pass,holiday,seconds,RevelationAltar.RING,job.getInt("offering_mask"),distant,cover,
                right.x,right.y,right.z,up.x,up.y,up.z);
        family.end(buffers,cover);
    }
}
