package dev.eotp.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.EOTPCore;
import io.redspace.irons_artifice.client.gun.GunGeoModel;
import io.redspace.irons_artifice.client.gun.GunInHandRenderer;
import io.redspace.irons_artifice.item.GunItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import software.bernie.geckolib.animatable.client.GeoRenderProvider;
import software.bernie.geckolib.cache.object.GeoBone;

public final class MagicBulletItemRenderer implements GeoRenderProvider {
    private final boolean gatling;
    private GunInHandRenderer renderer;
    public MagicBulletItemRenderer() { this(false); }
    public MagicBulletItemRenderer(boolean gatling) { this.gatling=gatling; }
    @Override public BlockEntityWithoutLevelRenderer getGeoItemRenderer() {
        if(renderer==null) renderer=new MuzzleRenderer(gatling);
        return renderer;
    }

    private static final class MuzzleRenderer extends GunInHandRenderer {
        private Matrix4f muzzle;
        private final GatlingReloadMist reloadMist;
        private boolean captureReload;

        private final boolean gatling;
        MuzzleRenderer(boolean gatling) {
            super(new GunGeoModel(EOTPCore.id(gatling ? "magic_bullet_gatling" : "magic_bullet")) {
                @Override public ResourceLocation getAnimationResource(GunItem item) {
                    return gatling ? EOTPCore.id("animations/item/magic_bullet_gatling.animation.json")
                            : ResourceLocation.fromNamespaceAndPath("irons_artifice","animations/item/musket.animation.json");
                }
            });
            this.gatling=gatling;
            this.reloadMist=gatling ? new GatlingReloadMist() : null;
        }
        @Override public void renderRecursively(PoseStack pose, GunItem gun, GeoBone bone,
                net.minecraft.client.renderer.RenderType type, MultiBufferSource buffers,
                com.mojang.blaze3d.vertex.VertexConsumer vertices, boolean rerender,
                float partial, int light, int overlay, int color) {
            if (gatling && bone.getName().equals("root") && isHandPerspective(renderPerspective)) {
                var owner=currentItemOwner();
                if(owner==null && isFirstPersonPerspective(renderPerspective)) owner=Minecraft.getInstance().player;
                pose.pushPose();
                try {
                    MagicBulletEffects.applyBurstPose(owner,partial,pose);
                    super.renderRecursively(pose,gun,bone,type,buffers,vertices,rerender,partial,light,overlay,color);
                } finally { pose.popPose(); }
                return;
            }
            if (gatling && bone.getName().equals("rotor_glow")) {
                var owner = currentItemOwner();
                if (owner == null && isFirstPersonPerspective(renderPerspective)) owner = Minecraft.getInstance().player;
                float glow = MagicBulletEffects.barrelGlow(owner, partial);
                int tint = net.minecraft.util.FastColor.ARGB32.color(255, (int)(105 + 150 * glow),
                        (int)(48 + 207 * glow), (int)(74 + 181 * glow));
                if (glow > 0)
                    super.renderRecursively(pose,gun,bone,type,buffers,vertices,rerender,partial,
                            net.minecraft.client.renderer.LightTexture.FULL_BRIGHT,overlay,tint);
                return;
            }
            if (!gatling || !bone.getName().equals("rotor")) {
                super.renderRecursively(pose,gun,bone,type,buffers,vertices,rerender,partial,light,overlay,color);
                return;
            }
            float rest=bone.getRotZ();
            try {
                bone.setRotZ(rest+MagicBulletEffects.rotorAngle(currentItemOwner(),partial));
                super.renderRecursively(pose,gun,bone,type,buffers,vertices,rerender,partial,light,overlay,color);
            } finally { bone.setRotZ(rest); }
        }
        @Override protected void handleMuzzleFlashEmission(PoseStack pose, GeoBone bone) {
            if (captureReload) {
                String name = bone.getName();
                if (reloadMist.uses(name))
                    atBonePivot(pose, bone, p -> reloadMist.capture(name, p.last().pose()));
            }
            if (!gatling) super.handleMuzzleFlashEmission(pose,bone);
            if((gatling ? isHandPerspective(renderPerspective) : isFirstPersonPerspective(renderPerspective)) && bone.getName().equals("attachment_muzzle")) {
                // Native attachment (0,1.75,-31.65); actual barrel end (0,1,-31.75), in model pixels.
                atBonePivot(pose,bone,p -> {
                    muzzle=new Matrix4f(p.last().pose());
                    if (!gatling) muzzle.translate(0,-.75f/16,-.10f/16);
                });
            }
        }
        @Override public void renderByItem(ItemStack stack,ItemDisplayContext context,PoseStack pose,
                                           MultiBufferSource buffers,int light,int overlay) {
            muzzle=null;
            captureReload = gatling && isHandPerspective(context) && GunItem.isReloading(stack);
            if (captureReload) reloadMist.reset();
            try {
                super.renderByItem(stack,context,pose,buffers,light,overlay);
                var client = Minecraft.getInstance();
                if (captureReload) {
                    var state = io.redspace.irons_artifice.item.ReloadState.get(stack);
                    if (state != null && state.duration() > 0)
                        reloadMist.draw(buffers, 5f * state.percent(client.getTimer().getGameTimeDeltaPartialTick(false)));
                }
            } finally {
                captureReload = false;
            }
            var player=Minecraft.getInstance().player;
            if (gatling && muzzle!=null) {
                var owner=currentItemOwner();
                if(owner==null && isFirstPersonPerspective(context)) owner=player;
                if(owner!=null && isLeftHandPerspective(context)==(owner.getMainArm()==HumanoidArm.LEFT)) {
                    if (isFirstPersonPerspective(context) && owner==player)
                        GatlingBolts.captureHand(muzzle,Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
                    MagicBulletEffects.drawGatlingFlash(owner,muzzle,buffers);
                }
            } else if(muzzle!=null && player!=null && isLeftHandPerspective(context)==(player.getMainArm()==HumanoidArm.LEFT))
                MagicBulletEffects.drawAtMuzzle(muzzle,buffers);
            muzzle=null;
        }
    }
}
