package dev.eotp.core.integration.fieryiron;

import com.github.L_Ender.cataclysm.client.render.entity.Ignis_Renderer;
import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignis_Entity;
import com.github.L_Ender.cataclysm.client.render.layer.Ignis_Shield_Layer;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import com.github.L_Ender.cataclysm.client.model.entity.Ignis_Model;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class FieryIronIgnisRenderer extends Ignis_Renderer {
    private final Map<ResourceLocation, ResourceLocation> body = new HashMap<>();
    private final Map<ResourceLocation,ResourceLocation> glow=new HashMap<>();
    private final Map<RenderType, RenderType> armorLayers = new IdentityHashMap<>();

    public FieryIronIgnisRenderer(EntityRendererProvider.Context context) {
        super(context);
        var variantModel = new FracturePose();
        model = variantModel;
        layers.removeIf(layer -> layer instanceof Ignis_Shield_Layer);
        layers.add(0,new RenderLayer<Ignis_Entity,Ignis_Model>(this){
            @Override public void render(PoseStack pose,MultiBufferSource src,int light,Ignis_Entity entity,
                    float swing,float amount,float partial,float age,float yaw,float pitch){
                if(entity.isInvisible())return;
                var hot=glow.get(FieryIronIgnisRenderer.this.getTextureLocation(entity));
                if(hot==null)return;
                float heat=1-Math.abs((entity.tickCount+partial)%36-18)/18;
                if(heat<.004f)return;
                variantModel.renderToBuffer(pose,src.getBuffer(RenderType.entityTranslucent(hot)),light,
                        net.minecraft.client.renderer.entity.LivingEntityRenderer.getOverlayCoords(entity,0),
                        (Math.round(255*heat)<<24)|0xffffff);
            }
        });
        addLayer(new FieryIronOdachi(this, variantModel.swordMount()));
        for (int frame = 0; frame < 8; frame++) {
            addBody("ignis_idle_" + frame);
            addBody("ignis_soul_idle_" + frame);
        }
        for (int stage = 1; stage <= 3; stage++) {
            addArmor("ignis_armor_crack" + stage);
        }
    }

    static void register(IEventBus bus) {
        FractureLens.register(bus);
        bus.addListener(FieryIronOdachi::registerModel);
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                e.registerEntityRenderer(FieryIronRegistration.TYPE.get(), FieryIronIgnisRenderer::new));
    }

    private static ResourceLocation original(String name) {
        return ResourceLocation.fromNamespaceAndPath("cataclysm", "textures/entity/ignis/" + name + ".png");
    }

    private static ResourceLocation variant(String name) {
        return EOTPCore.id("textures/entity/fiery_iron_ignis/" + name + ".png");
    }

    @Override
    public boolean shouldRender(Ignis_Entity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double cameraX, double cameraY, double cameraZ) {
        if (super.shouldRender(entity,frustum,cameraX,cameraY,cameraZ)) return true;
        if (!(entity instanceof FieryIronIgnis boss)) return false;
        if(boss.odachiMove()!=null){
            var bounds=boss.getBoundingBox().inflate(18);
            var cast=boss.odachiCast();
            if(cast.contains("EndCutX")) bounds=bounds.expandTowards(OdachiSkills.point(cast,"EndCut").subtract(boss.position()));
            if(cast.contains("AimX")) bounds=bounds.expandTowards(OdachiSkills.point(cast,"Aim").subtract(boss.position()));
            return frustum.isVisible(bounds);
        }
        if(boss.barrageAge(0)<0) return false;
        var origin=boss.barrageOrigin();
        return frustum.isVisible(new net.minecraft.world.phys.AABB(origin.add(-33,-2,-33),origin.add(33,15,33)));
    }

    private void addBody(String name) {
        body.put(original(name), variant(name));
        glow.put(variant(name),variant("incandescent/"+name));
    }

    private void addArmor(String name) {
        armorLayers.put(RenderType.entityCutoutNoCull(original(name)), RenderType.entityCutoutNoCull(variant(name)));
    }

    @Override
    public ResourceLocation getGrowingTexture(Ignis_Entity entity, int frame) {
        ResourceLocation texture = super.getGrowingTexture(entity, frame);
        return body.getOrDefault(texture, texture);
    }

    @Override
    public void render(Ignis_Entity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        // Let the native layers choose armor damage states before substituting their textures.
        super.render(entity, yaw, partialTick, pose,
                layer -> buffers.getBuffer(armorLayers.getOrDefault(layer, layer)), light);
        if(entity instanceof FieryIronIgnis variant){
            FractureVisuals.draw(variant,partialTick,pose,buffers);
            if(variant.odachiMove()!=null||variant.barrageAge(partialTick)>=0)FractureLens.seen(variant);
            if(EmberPass.fallback()) OdachiVisuals.draw(variant,partialTick,pose,buffers);
        }
    }
}
