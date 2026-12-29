package dev.eotp.core.optical;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;

public final class LensItem extends Item implements MountedLens {
    public final LensCatalog.Lens definition;
    public LensItem(LensCatalog.Lens definition) {
        super(new Properties());
        this.definition = definition;
    }
    @Override public LensCatalog.Lens definition(ItemStack stack) { return definition; }
    @Override public Component getName(ItemStack stack) {
        return Component.translatableWithFallback(getDescriptionId(),definition.en());
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tips, TooltipFlag flag) {
        var attr = definition.attribute();
        tips.add(VeilOptics.ATTRIBUTE.equals(attr) ? VeilOptics.name() :
                LensCatalog.URANIUM.equals(attr) ? AlloyText.name() : Component.translatableWithFallback("beam_attribute." + attr.replace(':','.'),attr)
                .withColor(definition.color()));
        tips.add(Component.translatable("tooltip.eotp_core.optical_lens").withStyle(ChatFormatting.GRAY));
    }
}
