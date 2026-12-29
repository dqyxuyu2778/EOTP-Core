package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.mojang.math.Axis;
import dev.eotp.core.EOTPCore;
import java.io.IOException;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import static dev.eotp.core.integration.voidschool.RuneTwinPerformance.*;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class RuneTwinClient extends EntityRenderer<RuneTwinSequence> {
    private static volatile RuneTwinPerformance motion;
    private final RuneTwinActor actor;
    public RuneTwinClient(EntityRendererProvider.Context ctx){super(ctx);actor=new RuneTwinActor(ctx);}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(FuriosoContent.RUNE_TWIN_SEQUENCE.get(),RuneTwinClient::new);
    }
    @SubscribeEvent public static void shaders(RegisterShadersEvent e)throws IOException{PrismBrush.register(e);}
    @SubscribeEvent public static void resources(RegisterClientReloadListenersEvent e){
        e.registerReloadListener((ResourceManagerReloadListener) manager->{
            try{motion=new RuneTwinPerformance(manager);}
            catch(IOException|RuntimeException ex){motion=null;LogUtils.getLogger().error("Cannot load rune twin choreography",ex);}
        });
    }
    @Override public ResourceLocation getTextureLocation(RuneTwinSequence seq){return InventoryMenu.BLOCK_ATLAS;}
    private static String theme(RuneTwinSequence seq,int strike,boolean left){
        return RuneTwinTimeline.realmName(seq.realm(strike,left));
    }
    @Override public void render(RuneTwinSequence seq,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        var performance=motion;
        if(performance==null||!(seq.caster() instanceof AbstractClientPlayer player))return;
        Frame scene=performance.sample(seq.frame(partial));int n=scene.poseFrame();
        var mc=Minecraft.getInstance();boolean first=mc.getCameraEntity()==player&&!mc.gameRenderer.getMainCamera().isDetached();
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90f-seq.facingYaw()));
        RuneTwinAtmosphere.draw(seq,performance,scene,player,actor,pose,buffers,light);
        actor.draw(player,scene.joints(),partial,pose,buffers,light,first);
        for(int hand=0;hand<2;hand++){
            boolean left=hand==1;
            int strike=RuneTwinTimeline.heldStrike(n,left);
            pose.pushPose();scene.joints()[left?LEFT_SWORD:RIGHT_SWORD].apply(pose);
            // Scale around the authored grip, using the sword-to-actor ratio of the final take.
            pose.scale(.90f,.90f,.90f);
            TwinRuneBladeRenderer.render(theme(seq,strike,RuneTwinTimeline.logicalLeft(strike,left)),left,seq.frame(partial)/3f,pose,buffers,light);
            pose.popPose();
        }
        pose.scale(1/16f,1/16f,1/16f);
        var brush=PrismBrush.start();
        for(Stroke stroke:scene.strokes()){
            int id=seq.realm(stroke.hit(),stroke.left());
            VoidPrismField.twin(id,stroke.exposure(),brush,stroke.xyz(),stroke.normals(),stroke.opacity(),
                    stroke.width(),n,stroke.hit(),stroke.left());
        }
        brush.flush(pose,buffers);
        for(Stroke stroke:scene.strokes()){
            wake(pose,buffers,stroke,VoidPrismField.accent(seq.realm(stroke.hit(),stroke.left())),n);
        }
        for(Contact c:performance.contacts){
            int age=n-c.frame();
            if(age<0||age>16||c.hit()==15)continue;
            boolean left=c.hit()==15||(c.hit()%2==1);
            int id=seq.realm(c.hit(),left);
            int color=VoidPrismField.accent(id);float fade=1-age/17f;
            float[] pos=c.position();
            var contact=PrismBrush.start();
            VoidPrismField.contact(id,c.hit(),pos[0],pos[1],pos[2],age,contact);
            contact.flush(pose,buffers);
            pose.pushPose();float[] hit=c.position();pose.translate(hit[0],hit[1],hit[2]);
            var out=buffers.getBuffer(RenderType.lightning());
            for(int i=0;i<10;i++){
                double a=i*2.399963+c.hit()*.71;
                Vec3 direction=new Vec3(Math.cos(a),Math.sin(a),.21*Math.sin(2*a));
                Vec3 normal=new Vec3(-Math.sin(a),Math.cos(a),0);
                double reach=(1+age*.69)*(1.1+i%4);
                VoidArsenalLight.ribbon(out,pose,direction.scale(reach),direction.scale(reach+2.4*fade),normal,
                    .36*fade,0,VoidArsenalLight.tint(color,fade),VoidArsenalLight.tint(0xfff7df,fade));
            }
            pose.popPose();
        }
        if(n>=442)finish(seq,scene,n,pose,buffers);
        pose.popPose();
    }

    private static Vec3 point(float[] xyz,int index){
        int i=index*3;return new Vec3(xyz[i],xyz[i+1],xyz[i+2]);
    }
    /** Separate strands stay on their own hand's exposure curve and use that hand's selected color. */
    private static void wake(PoseStack pose,MultiBufferSource source,Stroke s,int color,int frame){
        var out=source.getBuffer(RenderType.lightning());
        // The baked half-width includes the shot calibration. Apply that same scale to the air strands.
        boolean leading=RuneTwinTimeline.drawIndex(s.hit(),s.left()) < 16;
        double wakeScale=s.width()/(11.5*(leading ? 1.10 : .87));
        for(int strand=0;strand<5;strand++){
            int from=2+strand*5,to=62+strand*2;
            for(int i=from;i<to;i+=3){
                int j=Math.min(i+3,to);float a=Math.min(s.opacity()[i],s.opacity()[j]);
                if(a<.07f)continue;
                double u=(i-from)/(double)(to-from),v=(j-from)/(double)(to-from);
                double wz=Math.sin(Math.PI*u),ez=Math.sin(Math.PI*v);
                double k=(strand%2==0?1:-1)*(1.2+strand*.91+2*s.exposure());
                Vec3 side=point(s.normals(),i).scale(wakeScale), next=point(s.normals(),j).scale(wakeScale);
                Vec3 start=point(s.xyz(),i).add(side.scale(k*wz+1.1*Math.sin(u*4+frame*.08)));
                Vec3 end=point(s.xyz(),j).add(next.scale(k*ez+1.1*Math.sin(v*4+frame*.08)));
                VoidArsenalLight.ribbon(out,pose,start,end,side,.24*wz,.24*ez,
                        VoidArsenalLight.tint(color,a*wz*.31),VoidArsenalLight.tint(color,a*ez*.31));
            }
        }
    }
    private static void finish(RuneTwinSequence seq,Frame scene,int frame,PoseStack pose,MultiBufferSource buffers){
        int id=seq.realm(15,true);int color=VoidPrismField.accent(id);
        var out=buffers.getBuffer(RenderType.lightning());Flash flash=scene.flash();
        if(flash!=null){
            Vec3 apex=point(flash.apex(),0);
            for(float[] shape:flash.contours()){
                for(int l=0;l<2;l++){
                    double k=l==0?1.02:.89;
                    int ink=VoidArsenalLight.tint(l==0?color:0xfff7eb,l==0?.51:.79);
                    for(int j=0;j<shape.length/3-1;j++){
                        Vec3 a=apex.lerp(point(shape,j),k),b=apex.lerp(point(shape,j+1),k);
                        float z=(float)apex.z;
                        VoidArsenalLight.vertex(out,pose,(float)apex.x,(float)apex.y,z,ink);
                        VoidArsenalLight.vertex(out,pose,(float)a.x,(float)a.y,(float)a.z,ink);
                        VoidArsenalLight.vertex(out,pose,(float)b.x,(float)b.y,(float)b.z,ink);
                        VoidArsenalLight.vertex(out,pose,(float)apex.x,(float)apex.y,z,ink);
                    }
                }
            }
        }
        Joint grip=scene.joints()[RIGHT_SWORD];
        var tip=grip.rotation().transform(new org.joml.Vector3f(0,23.535f,0));
        var brush=PrismBrush.start();
        VoidPrismField.finish(id,frame,grip.x()+tip.x,grip.y()+tip.y,grip.z()+tip.z,brush);
        brush.flush(pose,buffers);
    }
    @EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
    public static final class Actors {
        private static final Set<RuneTwinSequence> ACTIVE=Collections.newSetFromMap(new WeakHashMap<>());
        @SubscribeEvent public static void join(EntityJoinLevelEvent e){
            if(e.getLevel().isClientSide()&&e.getEntity() instanceof RuneTwinSequence seq)ACTIVE.add(seq);
        }
        @SubscribeEvent public static void leave(EntityLeaveLevelEvent e){
            if(e.getLevel().isClientSide()&&e.getEntity() instanceof RuneTwinSequence seq)ACTIVE.remove(seq);
        }
        @SubscribeEvent public static void audio(ClientTickEvent.Post event) {
            RuneTwinAudio.tick(ACTIVE);
        }

        static RuneTwinSequence localSequence(Entity viewed) {
            var client = Minecraft.getInstance();
            if (motion == null || viewed == null || viewed != client.player || viewed != client.getCameraEntity()) return null;
            for (var seq : ACTIVE) {
                if (seq.level() == client.level && !seq.isRemoved() && seq.caster() == viewed) return seq;
            }
            return null;
        }

        private static boolean performing(Player p){
            if(p==null||motion==null)return false;
            for(var s:ACTIVE)if(!s.isRemoved()&&s.level()==p.level()&&s.caster()==p)return true;
            return false;
        }
        @SubscribeEvent public static void renderPlayer(RenderPlayerEvent.Pre e){
            if(performing(e.getEntity()))e.setCanceled(true);
        }
        @SubscribeEvent public static void renderHands(RenderHandEvent e){
            if(performing(Minecraft.getInstance().player))e.setCanceled(true);
        }
    }
}
