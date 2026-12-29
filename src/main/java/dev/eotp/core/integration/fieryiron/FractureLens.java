package dev.eotp.core.integration.fieryiron;

import dev.eotp.core.EOTPCore;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.joml.Vector4f;

final class FractureLens {
    private static final Set<FieryIronIgnis> visible=new LinkedHashSet<>();
    private static PostChain lens;
    private static boolean failed;
    private static int width,height;
    static void register(IEventBus bus) {
        NeoForge.EVENT_BUS.addListener(FractureLens::render);
        bus.addListener((RegisterClientReloadListenersEvent e)->e.registerReloadListener(
                (ResourceManagerReloadListener) manager->reset()));
    }
    private static void reset() {
        visible.clear();
        EmberPass.reset();
        if(lens!=null) lens.close();
        lens=null; failed=false; width=height=0;
    }
    static void seen(FieryIronIgnis boss) { visible.add(boss); }

    private static Vector4f project(RenderLevelStageEvent e,Vec3 p) {
        var v=p.subtract(e.getCamera().getPosition());
        return new Vector4f((float)v.x,(float)v.y,(float)v.z,1).mul(e.getModelViewMatrix()).mul(e.getProjectionMatrix());
    }
    private static boolean pursuitActive(FieryIronIgnis b,float partial){
        var move=b.odachiMove();int at=b.odachiCast().getInt("Release");float age=b.odachiAge(partial)-at;
        return move!=null && move.name().equals("MAGIC_ATTACK") && at>0 && age>=0 && age<18.5f;
    }
    private static void render(RenderLevelStageEvent e) {
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL || visible.isEmpty()) return;
        var mc=Minecraft.getInstance();
        float partial=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        EmberPass.render(e,partial,visible);
        FieryIronIgnis closest=null; double best=96*96;
        for(var boss:visible) {
            float t=boss.barrageAge(partial);
            double dist=e.getCamera().getPosition().distanceToSqr(boss.barrageOrigin());
            boolean pursuit=pursuitActive(boss,partial);
            if(pursuit)dist=e.getCamera().getPosition().distanceToSqr(boss.position());
            if(boss.level()==mc.level && !boss.isRemoved() && (pursuit || t>=29 && t<173) && dist<best) {closest=boss;best=dist;}
        }
        visible.clear();
        if(closest==null || failed) return;
        float t=closest.barrageAge(partial);
        boolean finish=t>154.4;
        Set<ArenaBarrage.Cut> paths=new LinkedHashSet<>();
        boolean pursuit=pursuitActive(closest,partial);
        if(pursuit) {
            // The strike uses its latched blade and target endpoints below.
        } else if(finish) {
            for(int k=151;k<160;k++) for(var c:ArenaBarrage.BY_TICK.get(k)) if(c.main()&&c.start()>=152) paths.add(c);
        } else {
            for(var c:ArenaBarrage.BY_TICK.get((int)t)) if(c.main() && t>c.start() && t<c.start()+c.life()) paths.add(c);
        }
        if(paths.isEmpty() && !pursuit) return;
        var target=mc.getMainRenderTarget();
        try {
            if(lens==null) lens=new PostChain(mc.getTextureManager(),mc.getResourceManager(),target,
                    EOTPCore.id("shaders/post/iron_fracture.json"));
            if(width!=target.width || height!=target.height) {
                width=target.width;height=target.height;lens.resize(width,height);
            }
            int i=0;
            java.util.List<OdachiSkills.Ray> rays=new java.util.ArrayList<>();
            if(pursuit) rays.add(new OdachiSkills.Ray(OdachiSkills.point(closest.odachiCast(),"StartCut"),OdachiSkills.point(closest.odachiCast(),"EndCut")));
            for(var c:paths) rays.add(new OdachiSkills.Ray(closest.barrageOrigin().add(c.point(0)),closest.barrageOrigin().add(c.point(1))));
            for(var ray:rays) {
                if(i==4) break;
                Vector4f a=project(e,ray.a()),b=project(e,ray.b());
                if(a.w<=.05f && b.w<=.05f) continue;
                if(a.w<=.05f) a.lerp(b,(.05f-a.w)/(b.w-a.w));
                if(b.w<=.05f) b.lerp(a,(.05f-b.w)/(a.w-b.w));
                lens.setUniform("Ax"+i,.5f+.5f*a.x/a.w);lens.setUniform("Ay"+i,.5f+.5f*a.y/a.w);
                lens.setUniform("Bx"+i,.5f+.5f*b.x/b.w);lens.setUniform("By"+i,.5f+.5f*b.y/b.w);
                lens.setUniform("Za"+i,.5f+.5f*a.z/a.w);lens.setUniform("Zb"+i,.5f+.5f*b.z/b.w);
                i++;
            }
            if(i==0) return;
            lens.setUniform("Count",(float)i);
            float amount=finish?Mth.clamp((t-154.4f)/2.4f,0,1)*Mth.clamp((173-t)/10,0,1):.36f;
            if(pursuit){float age=closest.odachiAge(partial)-closest.odachiCast().getInt("Release");amount=Mth.clamp((age+.75f)/2.68f,0,1)*Mth.clamp((18.5f-age)/11.2f,0,1);}
            lens.setUniform("Power",amount*(float)Math.min(1,35/Math.sqrt(Math.max(1,best))));
            var depth=lens.getTempTarget("saved_depth");
            depth.copyDepthFrom(target);
            lens.process(partial);
            target.copyDepthFrom(depth);
        } catch(IOException | RuntimeException ex) {
            reset();failed=true;
            com.mojang.logging.LogUtils.getLogger().error("Could not load Ignis arena fracture lens",ex);
        } finally { target.bindWrite(true); }
    }
}
