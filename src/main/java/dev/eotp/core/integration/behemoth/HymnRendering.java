package dev.eotp.core.integration.behemoth;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import dev.eotp.core.client.fx.*;
import dev.eotp.core.integration.holy.ConvergenceWave;
import net.minecraft.client.Minecraft;
import org.joml.Quaternionf;
import dev.eotp.core.EOTPCore;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.*;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class HymnRendering {
    @SubscribeEvent public static void skinPack(net.neoforged.neoforge.event.AddPackFindersEvent event) {
        HymnSkinPack.add(event);
    }

    private static final int DEATH_RIG=21;
    private static HymnRig[] rigs;
    @SubscribeEvent public static void reload(RegisterClientReloadListenersEvent e){
        e.registerReloadListener(new SimplePreparableReloadListener<HymnRig[]>(){
            protected HymnRig[] prepare(ResourceManager rm,ProfilerFiller p){
                HymnRig[] a=new HymnRig[DEATH_RIG+1];for(int i=0;i<=9;i++)a[i]=HymnRig.load(rm,i);
                a[DEATH_RIG]=HymnRig.load(rm,DEATH_RIG);
                return a;
            }
            protected void apply(HymnRig[] a,ResourceManager rm,ProfilerFiller p){rigs=a;}
        });
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(HymnBehemoth.TYPE.get(),BossView::new);
        e.registerEntityRenderer(HymnBehemoth.FIELD.get(),FieldView::new);
    }
    private static final class BossView extends EntityRenderer<HymnBehemoth>{
        BossView(EntityRendererProvider.Context c){super(c);shadowRadius=1.9f;}
        public ResourceLocation getTextureLocation(HymnBehemoth e){return HymnRig.SKINS[0];}
        @Override public void render(HymnBehemoth e,float yaw,float partial,PoseStack p,MultiBufferSource b,int light){
            if(rigs==null)return;
            var move=e.move();float t=e.moveTime(partial);int index=move.ordinal();
            float ft=move==HymnBehemoth.Move.CHARGE && e.impactTick()>=0?Math.min(40,15.6f+t-e.impactTick()):t;
            p.pushPose();p.mulPose(Axis.YP.rotationDegrees(180-(index==0?yaw:e.facing())));
            if(e.isDeadOrDying()){
                rigs[DEATH_RIG].render(p,b,light,e.tickCount/2,e.deathAge(partial));
                p.popPose();
                super.render(e,yaw,partial,p,b,light);
                return;
            }
            rigs[index].render(p,b,light,e.tickCount/2,ft,move==HymnBehemoth.Move.LASERS?HymnBeams.aimPose(e,t).shoulderTurn():null);
            var s=eye(p);
            switch(move) {
                case SLAM -> Canticle.slam(ink(p,b),s,t);
                case ROTARY -> Canticle.rotary(ink(p,b),s,point(HymnBeams.palm(index,t)),t);
                case SWORD -> Canticle.sword(ink(p,b),s,t);
                case FUSION -> {
                    // Separate passes: do not keep a stale BufferBuilder when switching materials.
                    Canticle.fusion(ink(p,b),s,rigs[index],t,false);
                    var family=LiveInk.Family.GRAVITY;
                    Canticle.fusion(new InkPass(p,b,family,false),s,rigs[index],t,true);
                    for(int i=0;i<3;i++){
                        double age=(t/20.-ConvergenceWave.landing(i))*3.;
                        if(age<0||age>=5.32)continue;
                        p.pushPose();p.translate(ConvergenceWave.landingX(i),1./16.,ConvergenceWave.landingZ(i));
                        p.scale(1/3f,1/3f,1/3f);
                        family.end(b,false);
                        ConvergenceField.horizon(new InkPass(p,b,family,true),s,age,true);
                        family.end(b,true);
                        ConvergenceField.horizon(new InkPass(p,b,family,false),s,age,false);
                        p.popPose();
                    }
                }
                default -> { }
            }
            p.popPose();
            if(move==HymnBehemoth.Move.CHARGE && e.impactTick()>=0 && t-e.impactTick()<15){
                p.pushPose();Vec3 pos=e.impactPoint();p.translate(pos.x,pos.y,pos.z);
                p.mulPose(Axis.YP.rotationDegrees(180-e.facing()));
                Canticle.collision(ink(p,b),eye(p),t-e.impactTick());p.popPose();
            }
            if(move==HymnBehemoth.Move.LASERS&&t>=5&&t<=75.6){
                var out=ink(p,b);
                var camera=eye(p);
                for(int i=0;i<3;i++){
                    var ray=HymnBeams.ray(e,t,i);
                    Canticle.lasers(out,camera,point(ray.start().subtract(e.position())),
                        point(ray.end().subtract(e.position())),i,t,ray.hit(),point(ray.normal()));
                }
            }
            super.render(e,yaw,partial,p,b,light);
        }
    }
    private static final class FieldView extends EntityRenderer<EclipseField>{
        FieldView(EntityRendererProvider.Context c){super(c);}
        @Override public ResourceLocation getTextureLocation(EclipseField e){return HymnRig.SKINS[0];}
        @Override public void render(EclipseField e,float yaw,float partial,PoseStack p,MultiBufferSource b,int light){
            if(rigs==null)return;
            float t=e.age(partial);
            float angle=180-e.getYRot();
            p.pushPose();p.mulPose(Axis.YP.rotationDegrees(angle));
            var s=eye(p);var out=ink(p,b);
            Canticle.eclipse(out,s,rigs[9],t,e.orbitAge(partial));
            for(int k=0;k<9;k++){
                if(t<60+16*k||t>128+16*k)continue;
                // The authoritative origin, track and lock are in world coordinates.
                var start=e.origin(k).subtract(e.position()).yRot((float)-Math.toRadians(angle));
                var end=e.end(k,t).subtract(e.position()).yRot((float)-Math.toRadians(angle));
                Canticle.salvo(out,s,k,EclipseField.ANGLES[k],point(start),point(end),t,e.hasLock(k));
            }
            p.popPose();
        }
    }
    private static Canticle.P point(Vec3 v){return new Canticle.P(v.x,v.y,v.z);}
    private static InkPass ink(PoseStack p,MultiBufferSource b){return new InkPass(p,b,LiveInk.Family.HYMN,false);}
    private static Sight eye(PoseStack p){
        return new Sight(p.last().pose().getUnnormalizedRotation(new Quaternionf()).conjugate()
            .mul(Minecraft.getInstance().gameRenderer.getMainCamera().rotation()));
    }
}
