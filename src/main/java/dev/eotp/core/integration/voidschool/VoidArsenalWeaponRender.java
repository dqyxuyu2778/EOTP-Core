package dev.eotp.core.integration.voidschool;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
final class VoidArsenalWeaponRender {
    static void orient(PoseStack pose,Vec3 direction){pose.mulPose(VoidArsenalGeometry.orientation(direction));}
    static void item(ItemRenderer items,ItemStack weapon,Level level,int seed,PoseStack pose,MultiBufferSource buffers,float scale){
        pose.pushPose();pose.mulPose(Axis.XP.rotationDegrees(90));pose.mulPose(Axis.ZP.rotationDegrees(-45));pose.scale(scale,scale,scale);
        items.renderStatic(weapon,ItemDisplayContext.NONE,0xf000f0,OverlayTexture.NO_OVERLAY,pose,buffers,level,seed);pose.popPose();
    }
}
