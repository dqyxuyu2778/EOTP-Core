package dev.eotp.core.integration.voidschool;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.eotp.core.client.fx.*;
import net.minecraft.client.model.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

public final class GreatTrinityRenderer implements ICurioRenderer {
    @Override public <T extends LivingEntity,M extends EntityModel<T>> void render(ItemStack item,SlotContext slot,
            PoseStack pose,RenderLayerParent<T,M> parent,MultiBufferSource buffers,int light,float swing,float amplitude,
            float partial,float age,float yaw,float pitch) {
        if(slot.entity().isInvisible() || !(parent.getModel() instanceof HumanoidModel<?> body))return;
        pose.pushPose();
        // Follow the head pivot (including crouch) without swinging the three axes when looking up.
        pose.translate(body.head.x/16.,(body.head.y-16.25)/16.,body.head.z/16.);
        pose.scale(1/16f,-1/16f,1/16f);
        double seconds=((slot.entity().tickCount%576)+partial)/20.;
        TrinityBand.halo(new InkPass(pose,buffers,LiveInk.Family.ORBIT,false),seconds);
        pose.popPose();
    }
}
