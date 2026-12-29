package dev.eotp.core.integration.hymn;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Apple variant of the hymn orbits. The mother uses a GROUND cube transform, not a flat item. */
final class AppleVoidTrail {
    private AppleVoidTrail() {}

    // The same channel order as the recolored JEI sheet: gold, red, green.
    static final int[] COLORS = {0xFFA51F, 0xF33D52, 0x43C971};

    static float center(ItemEntity item, float partial) {
        var stack = item.getItem();
        var model = Minecraft.getInstance().getItemRenderer().getModel(stack, item.level(), null, item.getId());
        var ground = model.getTransforms().getTransform(ItemDisplayContext.GROUND);
        float bob = IClientItemExtensions.of(stack).shouldBobAsEntity(stack)
                ? Mth.sin((item.getAge()+partial)/10F+item.bobOffs)*.1F+.1F : 0;
        return bob + .25F * ground.scale.y() + ground.translation.y();
    }
}
