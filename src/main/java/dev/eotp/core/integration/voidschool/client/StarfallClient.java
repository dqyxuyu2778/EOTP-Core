package dev.eotp.core.integration.voidschool.client;

import com.mojang.logging.LogUtils;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.client.fx.EffectSurface;
import dev.eotp.core.integration.revelation.LiveRitual.CameraPose;
import dev.eotp.core.integration.voidschool.*;
import io.redspace.ironsspellbooks.player.ClientMagicData;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.resources.sounds.*;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.*;
import org.joml.Matrix4f;
import org.slf4j.Logger;

/** Never opens a Screen or takes a key binding: Iron still receives the actual hold/release. */
@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class StarfallClient {
    private static final Logger LOG=LogUtils.getLogger();
    private static final Set<StarfallImpact> fields=new LinkedHashSet<>();
    private static final String SPELL=AbyssStarfallSpell.ID.toString();
    private static StarfallRenderer movie;
    private static SoundInstance theme;
    private static EffectSurface surface;
    private static EffectSurface.Program pillar;
    private static boolean movieFailed,fieldFailed;
    private static double verticalFov;
    private static int filmRealm;
    private static final float CINEMATIC_FOV=40;

    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(VoidArsenalContent.STARFALL.get(),NoopRenderer::new);
    }
    @SubscribeEvent public static void joined(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide && e.getEntity() instanceof StarfallImpact field) fields.add(field);
    }
    @SubscribeEvent public static void left(EntityLeaveLevelEvent e) {
        if (e.getLevel().isClientSide && e.getEntity() instanceof StarfallImpact field) fields.remove(field);
    }
    private static boolean channel() {
        var mc=Minecraft.getInstance();
        return mc.player!=null && mc.level!=null && mc.player.isAlive() && !mc.player.isSpectator()
                && mc.player==mc.getCameraEntity() && ClientMagicData.isCasting()
                && SPELL.equals(ClientMagicData.getCastingSpellId());
    }
    private static void closeFilm() {
        if (movie!=null) {movie.close();movie=null;}
        if (theme!=null) {Minecraft.getInstance().getSoundManager().stop(theme);theme=null;}
    }
    private static void closeField() {
        if (surface!=null) {surface.close();surface=null;pillar=null;}
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e) {
        closeFilm();closeField();
        fields.clear();
        movieFailed=fieldFailed=false;
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e) {
        var mc=Minecraft.getInstance();
        fields.removeIf(f->f.level()!=mc.level || f.isRemoved() || f.age(0)>StarfallTiming.DURATION+2);
        if(fields.isEmpty()) {closeField();fieldFailed=false;}
        if(!channel()) {closeFilm();movieFailed=false;}
    }

    private static StarfallImpact local() {
        if (fields.isEmpty()) return null;
        var mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || !mc.player.isAlive() || mc.getCameraEntity()!=mc.player
                || mc.player.isSpectator()) return null;
        for(var f:fields) if(f.level()==mc.level && !f.isRemoved() && f.casterId()==mc.player.getId()
                && f.age(0)<StarfallTiming.DURATION) return f;
        return null;
    }

    /** Look straight down from the centre frozen by the server. The entire 32 x 18 floor fits any aspect ratio. */
    public static CameraPose camera(Entity viewed,float partial) {
        var f=local();
        if(f==null || viewed!=Minecraft.getInstance().player) return null;
        var window=Minecraft.getInstance().getWindow();
        double ratio=(double)Math.max(window.getWidth(),1)/Math.max(window.getHeight(),1);
        double height=StarfallTiming.verticalDistance(CINEMATIC_FOV,ratio);
        Vec3 focus=f.position();
        var roof=f.level().clip(new ClipContext(focus.add(0,1.1,0),focus.add(0,height,0),
                ClipContext.Block.VISUAL,ClipContext.Fluid.NONE,viewed));
        if(roof.getType()==HitResult.Type.BLOCK)
            height=Math.clamp(roof.getLocation().y-focus.y-.18,1.15,height);
        verticalFov=Math.toDegrees(2*Math.atan(Math.max(StarfallTiming.FORWARD,StarfallTiming.SIDE/ratio)/height));
        return new CameraPose(focus.add(0,height,0),f.heading(),90f,0f);
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void lens(ViewportEvent.ComputeFov e) {
        if(e.usedConfiguredFov() && local()!=null && verticalFov>0) e.setFOV(verticalFov);
    }
    @SubscribeEvent public static void hands(RenderHandEvent e) {
        if ((channel() && !movieFailed) || local()!=null) e.setCanceled(true);
    }
    @SubscribeEvent public static void hud(RenderGuiEvent.Pre e) {
        if ((channel() && !movieFailed) || local()!=null) e.setCanceled(true);
    }
    private static void renderFilm(float partial) {
        var mc=Minecraft.getInstance();
        try {
            if(movie==null) {
                var target=mc.getMainRenderTarget();
                int scale=Math.clamp(Math.min(target.width/16,target.height/9),20,100);
                movie=new StarfallRenderer(name -> mc.getResourceManager().open(EOTPCore.id("abyss_starfall/"+name)),
                        scale*16,scale*9);
                filmRealm=StarfallTiming.destination(mc.level.dimension().location().toString());
                theme=SimpleSoundInstance.forUI(VoidArsenalContent.STARFALL_THEME.get(),1f,1f);
                mc.getSoundManager().play(theme);
            }
            float elapsed=ClientMagicData.getCastDuration()-ClientMagicData.getCastDurationRemaining()+partial;
            movie.draw(filmRealm,elapsed/20f);
        } catch(Exception|LinkageError failure) {
            movieFailed=true;
            closeFilm();
            LOG.error("Failed to draw Abyssal Starfall, leaving the native targeting view active",failure);
        }
    }
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void draw(RenderLevelStageEvent e) {
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL) return;
        float partial=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        StarfallImpact local=local();
        if (local==null && channel() && !movieFailed) {renderFilm(partial);return;}
        if(movie!=null) closeFilm();
        if (fields.isEmpty() || fieldFailed) return;
        var mc=Minecraft.getInstance();
        try(var state=new EffectSurface.State()){
            for(StarfallImpact f:fields) {
                if(f.isRemoved() || f.level()!=mc.level || f.casterId()<0
                        || f.position().distanceToSqr(e.getCamera().getPosition())>192*192) continue;
                if(surface==null) {
                    surface=new EffectSurface();
                    surface.prepare();
                    pillar=surface.program("starfall",EffectSurface.read("aurora/full.vert"),EffectSurface.read("abyss_starfall/impact.fsh"));
                }
                // Reconstruct each camera ray against the actual level depth. No drawing through solid cover.
                Vec3 rel=f.position().subtract(e.getCamera().getPosition());
                Matrix4f clip=new Matrix4f(e.getProjectionMatrix()).mul(e.getModelViewMatrix())
                        .translate((float)rel.x,(float)rel.y,(float)rel.z).rotateY(-f.heading()*Mth.DEG_TO_RAD);
                var target=mc.getMainRenderTarget();
                surface.start(target);
                pillar.start();
                pillar.matrix("unproject",clip.invert());
                pillar.vec("eye",rel.scale(-1).yRot(f.heading()*Mth.DEG_TO_RAD));
                pillar.set("clock",f.age(partial)/20f);
                pillar.set("overhead",f==local?1:0);
                pillar.pair("halfSize",(float)StarfallTiming.SIDE,(float)StarfallTiming.FORWARD);
                surface.composite(target,pillar);
            }
        } catch(Exception|LinkageError failure) {
            fieldFailed=true;
            LOG.error("Failed to draw the Abyssal Starfall impact",failure);
            closeField();
        }
    }
}
