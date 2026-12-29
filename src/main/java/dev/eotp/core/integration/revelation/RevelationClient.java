package dev.eotp.core.integration.revelation;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.holy.AetherArtRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@EventBusSubscriber(modid=EOTPCore.MOD_ID,value=Dist.CLIENT)
public final class RevelationClient {
    private static long previousStart=Long.MIN_VALUE;

    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        var mc=Minecraft.getInstance();
        AltarLights.tick(mc);
        if(mc.player==null || mc.level==null){previousStart=Long.MIN_VALUE;return;}
        var data=mc.player.getPersistentData();
        if(!data.contains(RitualStart.KEY)){previousStart=Long.MIN_VALUE;return;}
        var shot=data.getCompound(RitualStart.KEY);
        int tier=shot.getInt("tier");
        long start=shot.getLong("start");
        if((mc.level.getGameTime()-start)*3>=RevelationAltar.FRAMES[tier]*2L){
            data.remove(RitualStart.KEY);
            if(mc.screen instanceof Movie) mc.setScreen(null);
        }else if(shot.getBoolean("cinematic") && start!=previousStart){
            previousStart=start;
            try{mc.setScreen(new Movie(tier,start));}
            catch(IOException ex){com.mojang.logging.LogUtils.getLogger().error("Cannot load approved ritual layers",ex);}
        }
    }

    @SubscribeEvent public static void altar(RenderLevelStageEvent event){
        var movie=Minecraft.getInstance().screen instanceof Movie m?m:null;
        if(event.getStage()==RenderLevelStageEvent.Stage.AFTER_LEVEL){
            // LevelRenderer has popped the world model-view before this NeoForge event.
            var matrices=com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
            matrices.pushMatrix().mul(event.getModelViewMatrix());
            com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
            try{
                AltarEffects.drawStage(event);
                AetherArtRenderer.Frame.draw(event);
                if(movie!=null && movie.compositesWorld())movie.director.capture(event);
            }finally{
                matrices.popMatrix();
                com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
            }
            return;
        }
        AltarEffects.drawStage(event);
        AetherArtRenderer.Frame.draw(event);
        AltarLights.draw(event);
        LiveRitual.draw(event);
    }
    public static boolean directing(){return Minecraft.getInstance().screen instanceof Movie;}
    static boolean compositingHalos(){return Minecraft.getInstance().screen instanceof Movie m && m.compositesWorld();}
    static DirectorPlate director(){return Minecraft.getInstance().screen instanceof Movie m?m.director:null;}
    @SubscribeEvent public static void fov(net.neoforged.neoforge.client.event.ViewportEvent.ComputeFov e){
        var d=director();
        if(d!=null && e.usedConfiguredFov()){
            var shot=LiveRitual.sample((float)e.getPartialTick());
            if(shot!=null)e.setFOV(d.pose(shot.frame())[5]);
        }
    }
    @SubscribeEvent public static void hand(net.neoforged.neoforge.client.event.RenderHandEvent e){if(directing())e.setCanceled(true);}
    @SubscribeEvent public static void hud(net.neoforged.neoforge.client.event.RenderGuiEvent.Pre e){if(directing())e.setCanceled(true);}
    /** The approved fixed-camera presentation includes the independent sampled island.
     * Only the initiating client takes the camera. Its world keeps ticking normally. */
    private static final class Movie extends Screen {
        private final int tier;
        private final long start;
        private final RevelationIslandScene island;
        private boolean terrainHidden;
        final DirectorPlate director;
        Movie(int tier,long start) throws IOException {
            super(Component.translatable("ritual.eotp_core.title"));
            this.tier=tier;
            this.start=start;
            director=new DirectorPlate(tier);
            var resources=Minecraft.getInstance().getResourceManager();
            try(var vertex=resources.open(EOTPCore.id("shaders/ritual_island.vsh"));
                var fragment=resources.open(EOTPCore.id("shaders/ritual_island.fsh"));
                var scene=resources.open(EOTPCore.id("bb_altar/island.scene"))){
                island=new RevelationIslandScene(tier,scene,new String(vertex.readAllBytes(),StandardCharsets.UTF_8),
                        new String(fragment.readAllBytes(),StandardCharsets.UTF_8));
            }catch(IOException | RuntimeException ex){
                director.close();
                throw ex;
            }
        }
        boolean compositesWorld(){
            if(minecraft==null||minecraft.level==null||terrainHidden)return false;
            return minecraft.level.getGameTime()>=start;
        }
        @Override public boolean isPauseScreen(){return false;}
        @Override public void render(GuiGraphics gui,int mouseX,int mouseY,float delta){
            if(minecraft.level==null){onClose();return;}
            float partial=minecraft.getTimer().getGameTimeDeltaPartialTick(false);
            float elapsed=Math.min(RevelationAltar.FRAMES[tier]-1,(minecraft.level.getGameTime()-start+partial)*1.5f);
            int target=net.minecraft.util.Mth.floor(elapsed);
            if(target<0)return; // The live column rays play before the first approved sigil frame.
            int end=LiveRitual.END[tier], split=end+63;
            int mist=tier==2?0xfff8e9:tier==1?0x20273e:0x647e99;
            if(target<split || !terrainHidden){
                gui.flush();
                try{director.draw(elapsed);}
                catch(IOException|RuntimeException ex){com.mojang.logging.LogUtils.getLogger().error("Cannot composite ritual",ex);onClose();return;}
                int veil=(int)(255*LiveRitual.ease((target-end-34)/24.0));
                if(veil>0)gui.fill(0,0,width,height,(veil<<24)|mist);
                if(veil==255)terrainHidden=true;
                return;
            }
            gui.fill(0,0,width,height,0xff000000);
            gui.flush();
            try{island.draw(elapsed-split);}
            catch(IOException|RuntimeException ex){com.mojang.logging.LogUtils.getLogger().error("Cannot render revelation island",ex);onClose();return;}
            int veil=(int)(255*(1-LiveRitual.ease((target-split)/20.0)));
            if(veil>0)gui.fill(0,0,width,height,(veil<<24)|mist);
        }
        @Override public void removed(){
            island.close();
            director.close();
        }
    }
}
