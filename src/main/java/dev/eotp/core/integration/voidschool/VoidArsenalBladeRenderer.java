package dev.eotp.core.integration.voidschool;

import dev.eotp.core.client.fx.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

public final class VoidArsenalBladeRenderer extends EntityRenderer<VoidArsenalBlade> {
    private final net.minecraft.client.renderer.entity.ItemRenderer items;
    public VoidArsenalBladeRenderer(EntityRendererProvider.Context context){super(context);items=context.getItemRenderer();}
    @Override public ResourceLocation getTextureLocation(VoidArsenalBlade entity){return InventoryMenu.BLOCK_ATLAS;}
    @Override public void render(VoidArsenalBlade entity,float yaw,float partial,PoseStack pose,MultiBufferSource source,int light){
        renderTrail(entity,partial,pose,source);
        pose.pushPose();
        VoidArsenalWeaponRender.orient(pose,entity.getDeltaMovement());
        VoidArsenalWeaponRender.item(items,entity.weapon(),entity.level(),entity.getId(),pose,source,1.6f);
        pose.popPose();super.render(entity,yaw,partial,pose,source,light);
    }
    private void renderTrail(VoidArsenalBlade blade, float partial, PoseStack pose, MultiBufferSource buffers) {
        int count=blade.trailSize();
        if (count<2) return;
        int rgb=VoidArsenalContent.color(blade.colorIndex());
        Vec3 head=blade.getPosition(partial);
        Vec3 eye=entityRenderDispatcher.camera.getPosition().subtract(head);
        var out=new InkPass(pose,buffers,LiveInk.Family.GATE,false);
        Vec3 near=Vec3.ZERO;
        for (int i=1;i<=count;i++) {
            Vec3 newer=blade.trailPoint(i-1),older=blade.trailPoint(Math.min(count-1,i));
            Vec3 far=older.lerp(newer,partial).subtract(head);
            Vec3 line=near.subtract(far);
            if (line.lengthSqr()>1.0e-8) {
                Vec3 width=line.cross(eye.subtract(near)).normalize();
                if (width.lengthSqr()<.001) width=line.cross(new Vec3(0,1,0)).normalize();
                double from=1-(i-1)/5.;
                VoidWheel.trail(out,near.x,near.y,near.z,far.x,far.y,far.z,
                        width.x,width.y,width.z,i,rgb,(blade.tickCount+partial)/20.);
                if ((i&1)==1) {
                    double cycle=(blade.tickCount+partial)*.32+i*.67+blade.getId()*.19;
                    double fraction=.20+.53*(cycle-Math.floor(cycle));
                    Vec3 dot=near.lerp(far,fraction);
                    float flicker=(float)(.35+.65*Math.pow(Math.sin(cycle*Math.PI),2));
                    float rad=(float)(.06+.14*from)*flicker;
                    pose.pushPose();
                    pose.translate(dot.x,dot.y,dot.z);pose.mulPose(entityRenderDispatcher.cameraOrientation());
                    out.select(7,0,cycle);
                    out.card(0,0,.001,rad,rad,0,InkMesh.alpha(rgb,flicker));
                    pose.popPose();
                }
            }
            near=far;
        }
    }
}
