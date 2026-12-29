package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.client.fx.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public final class TrinityImpactRenderer extends EntityRenderer<TrinityImpact> {
    public TrinityImpactRenderer(EntityRendererProvider.Context ctx){super(ctx);}
    @Override public ResourceLocation getTextureLocation(TrinityImpact fx){return InventoryMenu.BLOCK_ATLAS;}
    @Override public void render(TrinityImpact fx,float yaw,float partial,PoseStack p,MultiBufferSource buffers,int light){
        float t=fx.age(partial);double sec=t/20.;var target=fx.target();
        p.pushPose();
        if(fx.kind()==TrinityImpact.MATERIAL&&target!=null){
            Vec3 anchor=target.getPosition(partial).add(0,target.getBbHeight()*.5,0);
            Vec3 delta=anchor.subtract(fx.getPosition(partial));
            p.translate(delta.x,delta.y,delta.z);
        }
        if(fx.kind()==TrinityImpact.MATERIAL){
            p.mulPose(entityRenderDispatcher.cameraOrientation());
            p.translate(0,0,target==null?.25:target.getBbWidth()*.54);
            p.mulPose(Axis.ZP.rotationDegrees(fx.roll()));
            LiveCuts.melee(new InkPass(p,buffers,LiveInk.Family.BLADE,false),sec);
        } else {
            var n=fx.normal().toVector3f();
            p.mulPose(new Quaternionf().rotationTo(0,1,0,n.x,n.y,n.z));
            p.mulPose(Axis.YP.rotationDegrees(fx.roll()));
            VoidWheel.shock(new InkPass(p,buffers,LiveInk.Family.GATE,false),eye(p),fx.theme(),sec);
        }
        p.popPose();
    }
    private Sight eye(PoseStack p) {
        return new Sight(p.last().pose().getUnnormalizedRotation(new Quaternionf()).conjugate()
            .mul(entityRenderDispatcher.cameraOrientation()));
    }
}
