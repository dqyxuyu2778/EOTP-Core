package dev.eotp.core.integration.aurora;

import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.texture.DynamicTexture;
import java.io.IOException;
import java.util.HashMap;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.logging.LogUtils;
import dev.eotp.core.client.fx.EffectSurface;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

import java.util.LinkedHashSet;
import java.util.Set;

final class AuroraMaledictusRenderer extends EntityRenderer<AuroraMaledictus> {
    static final Logger LOG=LogUtils.getLogger();
    static final ResourceLocation ARMOR=texture("maledictus_armor"),GHOST=texture("maledictus_ghost"),ARROW=texture("phantom_arrow");
    static ResourceLocation texture(String name){
        return ResourceLocation.fromNamespaceAndPath("cataclysm","textures/entity/maledictus/"+name+".png");
    }
    private static final Set<AuroraMaledictus> visible=new LinkedHashSet<>();
    private static boolean blocked,world;
    private static AuroraPass pass;
    private static final ResourceLocation SILVER=ResourceLocation.fromNamespaceAndPath("eotp_core","dynamic/aurora_silver");
    private static boolean silverReady, silverFailed;

    static void tintPreview(NativeImage image) throws IOException{
        var metals=JsonParser.parseString(EffectSurface.read("aurora/palette.json"))
                .getAsJsonObject().getAsJsonObject("metals");
        var lookup=new HashMap<Integer,Integer>();
        for(var group:metals.entrySet()){
            for(var entry:group.getValue().getAsJsonObject().entrySet()){
                int source=Integer.parseInt(entry.getKey(),16),dest=Integer.parseInt(entry.getValue().getAsString(),16);
                lookup.put(Integer.reverseBytes(source<<8),Integer.reverseBytes(dest<<8));
            }
        }
        for(int y=0;y<image.getHeight();y++)for(int x=0;x<image.getWidth();x++){
            int pixel=image.getPixelRGBA(x,y);
            Integer swap=lookup.get(pixel&0xffffff);
            if(swap!=null)image.setPixelRGBA(x,y,(pixel&0xff000000)|swap);
        }
    }
    private static ResourceLocation previewPlate(){
        if(silverReady)return SILVER;
        if(silverFailed)return ARMOR;
        Minecraft mc=Minecraft.getInstance();
        try(var stream=mc.getResourceManager().open(ARMOR)){
            NativeImage original=NativeImage.read(stream);
            try{
                tintPreview(original);
                mc.getTextureManager().register(SILVER,new DynamicTexture(original));
                silverReady=true;
                return SILVER;
            }finally{if(!silverReady)original.close();}
        }catch(IOException|RuntimeException failure){
            silverFailed=true;
            LOG.warn("Failed to colour the Aurora preview until next reload",failure);
            return ARMOR;
        }
    }
    private final AuroraRig rig;
    static void register(IEventBus bus) {
        bus.addListener((EntityRenderersEvent.RegisterRenderers event)->
                event.registerEntityRenderer(AuroraRegistration.TYPE.get(),AuroraMaledictusRenderer::new));
        bus.addListener((RegisterClientReloadListenersEvent e)->e.registerReloadListener(
                (ResourceManagerReloadListener) rm->{
                    if(RenderSystem.isOnRenderThread())reset();
                    else RenderSystem.recordRenderCall(AuroraMaledictusRenderer::reset);
                }));
        NeoForge.EVENT_BUS.addListener(AuroraMaledictusRenderer::drawScene);
        NeoForge.EVENT_BUS.addListener(AuroraAudio::tickEntity);
    }
    private static void reset(){
        visible.clear();
        if(silverReady)Minecraft.getInstance().getTextureManager().release(SILVER);
        silverReady=false;silverFailed=false;
        if(pass!=null)pass.close();
        pass=null;blocked=false;world=false;
    }
    AuroraMaledictusRenderer(EntityRendererProvider.Context context){
        super(context);this.shadowRadius=.74F;
        rig=new AuroraRig();
    }
    @Override public ResourceLocation getTextureLocation(AuroraMaledictus boss){
        return RenderSystem.isOnRenderThread()?previewPlate():ARMOR;
    }
    @Override public boolean shouldRender(AuroraMaledictus boss,Frustum camera,double x,double y,double z){
        if(boss.current()==0)return super.shouldRender(boss,camera,x,y,z);
        if(boss.current()==AuroraMotion.SKYFALL){
            var impact=boss.origin();
            return boss.shouldRender(x,y,z) && camera.isVisible(new net.minecraft.world.phys.AABB(
                    impact.add(-36,-5,-36),impact.add(36,100,36)));
        }
        return boss.shouldRender(x,y,z)&&camera.isVisible(boss.getBoundingBox().inflate(
                boss.current()==AuroraMotion.HORIZON?47:26));
    }
    @Override public void render(AuroraMaledictus boss,float yaw,float pt,PoseStack pose,MultiBufferSource draw,int light){
        if(world&&!blocked&&!boss.isInvisible())visible.add(boss);
        else if(!boss.isInvisible()){
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(180-yaw));pose.scale(-1,-1,1);pose.translate(0,-1.501,0);
            var root=rig.root();
            root.getAllParts().forEach(net.minecraft.client.model.geom.ModelPart::resetPose);
            root.render(pose,draw.getBuffer(RenderType.entityCutoutNoCull(previewPlate())),light,OverlayTexture.NO_OVERLAY,0xffffffff);
            root.render(pose,draw.getBuffer(RenderType.entityTranslucent(GHOST)),15728880,OverlayTexture.NO_OVERLAY,0x9c7fffea);
            pose.popPose();
        }
        super.render(boss,yaw,pt,pose,draw,light);
    }
    private static void drawScene(RenderLevelStageEvent e){
        if(e.getStage()==RenderLevelStageEvent.Stage.AFTER_SKY||e.getStage()==RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS){
            visible.clear();world=true;return;
        }
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_LEVEL)return;
        world=false;
        if(blocked||visible.isEmpty())return;
        Minecraft mc=Minecraft.getInstance();
        try(var state=new EffectSurface.State()){
            if(pass==null){
                pass=new AuroraPass();
                pass.initialize();
                LOG.info("Aurora rig ready: {} native parts, {} sword strokes",AuroraMotion.PATHS.length,AuroraMotion.STROKES);
            }
            for(AuroraMaledictus boss:visible)if(boss.level()==mc.level&&!boss.isRemoved()&&!boss.isInvisible())pass.render(e,boss);
        }catch(Exception|LinkageError failure){
            blocked=true;
            LOG.error("Aurora level effect disabled until next resource reload",failure);
            if(pass!=null)pass.close();
            pass=null;
        }finally{visible.clear();}
    }
}
