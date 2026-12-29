package dev.eotp.moreplanets;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** ModelDarkEnergyBlock and ModelAlienDefenderBeacon, More Planets (SteveKunG, MIT).
 * Model parts are shared by the in-world and inventory renderers. */
@EventBusSubscriber(modid = MorePlanets.MOD_ID, value = Dist.CLIENT)
public final class IndependentRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    private record Model(ModelPart base, ModelPart light, ResourceLocation texture, ResourceLocation glow, boolean core) {}
    private static Model create(MeshDefinition mesh, String name, boolean core) {
        var p=LayerDefinition.create(mesh,128,64).bakeRoot();
        return new Model(p.getChild("base"),p.getChild("light"),
                IndependentContent.id("textures/model/"+name+".png"),IndependentContent.id("textures/model/"+name+"_glow.png"),core);
    }
    private static Model core() {
        var mesh=new MeshDefinition();
        var base=mesh.getRoot().addOrReplaceChild("base",CubeListBuilder.create(),PartPose.ZERO);
        var light=mesh.getRoot().addOrReplaceChild("light",CubeListBuilder.create(),PartPose.ZERO);
        base.addOrReplaceChild("base1", CubeListBuilder.create().texOffs(0, 50).addBox(-6f, 0f, -6f, 12, 2, 12), PartPose.offset(0f, 22f, 0f));
        base.addOrReplaceChild("base2", CubeListBuilder.create().texOffs(0, 33).addBox(-7f, 1f, -7f, 14, 3, 14), PartPose.offset(0f, 18f, 0f));
        base.addOrReplaceChild("base3", CubeListBuilder.create().texOffs(0, 15).addBox(-8f, 0f, -8f, 16, 2, 16), PartPose.offset(0f, 17f, 0f));
        base.addOrReplaceChild("base4", CubeListBuilder.create().texOffs(68, 46).addBox(-7.5f, 0f, -7.5f, 15, 3, 15), PartPose.offset(0f, 14f, 0f));
        base.addOrReplaceChild("rod1", CubeListBuilder.create().texOffs(0, 8).addBox(-1f, -4f, -1f, 2, 4, 2), PartPose.offsetAndRotation(6f, 14.5f, -6f, -0.2617994f, -0.7853982f, 0f));
        base.addOrReplaceChild("rod2", CubeListBuilder.create().texOffs(0, 8).addBox(-1f, -4f, -1f, 2, 4, 2), PartPose.offsetAndRotation(-6f, 14.5f, -6f, -0.2617994f, 0.7853982f, 0f));
        base.addOrReplaceChild("rod3", CubeListBuilder.create().texOffs(0, 8).addBox(-1f, -4f, -1f, 2, 4, 2), PartPose.offsetAndRotation(-6f, 14.5f, 6f, 0.2617994f, -0.7853982f, 0f));
        base.addOrReplaceChild("rod4", CubeListBuilder.create().texOffs(0, 8).addBox(-1f, -4f, -1f, 2, 4, 2), PartPose.offsetAndRotation(6f, 14.5f, 6f, 0.2617994f, 0.7853982f, 0f));
        base.addOrReplaceChild("rod5", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -3f, -0.5f, 1, 3, 1), PartPose.offsetAndRotation(-5.5f, 11f, -5.5f, -0.6108652f, 0.7853982f, 0f));
        base.addOrReplaceChild("rod6", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -3f, -0.5f, 1, 3, 1), PartPose.offsetAndRotation(-5.5f, 11f, 5.5f, 0.6108652f, -0.7853982f, 0f));
        base.addOrReplaceChild("rod7", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -3f, -0.5f, 1, 3, 1), PartPose.offsetAndRotation(5.5f, 11f, -5.5f, -0.6108652f, -0.7853982f, 0f));
        base.addOrReplaceChild("rod8", CubeListBuilder.create().texOffs(0, 0).addBox(-0.5f, -3f, -0.5f, 1, 3, 1), PartPose.offsetAndRotation(5.5f, 11f, 5.5f, 0.6108652f, 0.7853982f, 0f));
        light.addOrReplaceChild("energyBall", CubeListBuilder.create().texOffs(104, 24).addBox(-3f, -3f, -3f, 6, 6, 6), PartPose.offset(0f, 1f, 0f));
        return create(mesh,"dark_energy_core",true);
    }
    private static Model beacon() {
        var mesh=new MeshDefinition();
        var base=mesh.getRoot().addOrReplaceChild("base",CubeListBuilder.create(),PartPose.ZERO);
        var light=mesh.getRoot().addOrReplaceChild("light",CubeListBuilder.create(),PartPose.ZERO);
        base.addOrReplaceChild("decor3", CubeListBuilder.create().texOffs(0, 37).addBox(-1.0f, 0.0f, -1.0f, 2, 1, 2), PartPose.offset(-6.5f, 21.5f, -6.5f));
        base.addOrReplaceChild("decor2", CubeListBuilder.create().texOffs(0, 37).addBox(-1.0f, 0.0f, -1.0f, 2, 1, 2), PartPose.offset(-6.5f, 21.5f, 6.5f));
        light.addOrReplaceChild("beam1", CubeListBuilder.create().texOffs(56, 26).addBox(-2.0f, 0.0f, 0.0f, 4, 20, 0), PartPose.offset(0.0f, 1.0f, -2.0f));
        light.addOrReplaceChild("beam2", CubeListBuilder.create().texOffs(56, 26).addBox(-2.0f, 0.0f, 0.0f, 4, 20, 0), PartPose.offset(0.0f, 1.0f, 2.0f));
        base.addOrReplaceChild("decor1", CubeListBuilder.create().texOffs(0, 37).addBox(-1.0f, 0.0f, -1.0f, 2, 1, 2), PartPose.offset(6.5f, 21.5f, 6.5f));
        light.addOrReplaceChild("beam3", CubeListBuilder.create().texOffs(56, 26).addBox(-2.0f, 0.0f, 0.0f, 4, 20, 0), PartPose.offsetAndRotation(-2.0f, 1.0f, 0.0f, 0.0f, 1.5707963267948966f, 0.0f));
        base.addOrReplaceChild("light", CubeListBuilder.create().texOffs(0, 40).addBox(-2.0f, 0.0f, -2.0f, 4, 2, 4), PartPose.offset(0.0f, 21.0f, 0.0f));
        light.addOrReplaceChild("beam4", CubeListBuilder.create().texOffs(56, 26).addBox(-2.0f, 0.0f, 0.0f, 4, 20, 0), PartPose.offsetAndRotation(2.0f, 1.0f, 0.0f, 0.0f, 1.5707963267948966f, 0.0f));
        base.addOrReplaceChild("decor4", CubeListBuilder.create().texOffs(0, 37).addBox(-1.0f, 0.0f, -1.0f, 2, 1, 2), PartPose.offset(6.5f, 21.5f, -6.5f));
        base.addOrReplaceChild("base", CubeListBuilder.create().texOffs(0, 46).addBox(-8.0f, 0.0f, -8.0f, 16, 2, 16), PartPose.offset(0.0f, 22.0f, 0.0f));
        return create(mesh,"alien_defender_beacon",false);
    }
    private static final Model ENERGY = core();
    private static final Model SIGNAL = beacon();
    private final Model model;
    private IndependentRenderer(Model model) { this.model=model; }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(IndependentContent.CORE_TYPE.get(),ctx -> new IndependentRenderer<>(ENERGY));
        event.registerBlockEntityRenderer(IndependentContent.BEACON_TYPE.get(),ctx -> new IndependentRenderer<>(SIGNAL));
    }

    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private BlockEntityWithoutLevelRenderer renderer;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                Minecraft mc=Minecraft.getInstance();
                if (renderer == null) renderer=new BlockEntityWithoutLevelRenderer(mc.getBlockEntityRenderDispatcher(),mc.getEntityModels()) {
                    @Override public void renderByItem(ItemStack item, ItemDisplayContext context, PoseStack poses,
                                                       MultiBufferSource buffers, int light, int overlay) {
                        float time=mc.level==null ? 0 : (mc.level.getGameTime()%100000)+mc.getTimer().getGameTimeDeltaPartialTick(false);
                        draw(item.is(IndependentContent.CORE.get().asItem()) ? ENERGY : SIGNAL,poses,buffers,light,overlay,time);
                    }
                };
                return renderer;
            }
        },IndependentContent.CORE.get().asItem(),IndependentContent.BEACON.get().asItem());
    }
    @Override public AABB getRenderBoundingBox(T be) { return new AABB(be.getBlockPos()).expandTowards(0,1,0); }
    @Override public void render(T be,float partial,PoseStack poses,MultiBufferSource buffers,int light,int overlay) {
        float age=be.hasLevel() ? (be.getLevel().getGameTime()%100000)+partial : 0;
        draw(model,poses,buffers,light,overlay,age);
    }
    private static void draw(Model m,PoseStack p,MultiBufferSource out,int light,int overlay,float age) {
        p.pushPose();
        p.translate(0.5,1.5,0.5);
        p.mulPose(Axis.ZP.rotationDegrees(180));
        var solid=RenderType.entityCutoutNoCull(m.texture);
        var glow=RenderType.entityTranslucent(m.glow);
        m.base.render(p,out.getBuffer(solid),light,overlay);
        int b=m.core ? Mth.clamp((int)(255*(0.65F+0.5F*Mth.sin(age/4))),0,255) : 255;
        int color=0xff000000 | b*0x010101;
        m.base.render(p,out.getBuffer(glow),LightTexture.FULL_BRIGHT,overlay,color);
        if (m.core) {
            float wave=1+Mth.sin(age/8)*0.1F;
            p.translate(0,-0.25F+0.2F*(wave*wave+wave),0);
            m.light.render(p,out.getBuffer(solid),light,overlay);
        }
        m.light.render(p,out.getBuffer(glow),LightTexture.FULL_BRIGHT,overlay,color);
        p.popPose();
    }
}
