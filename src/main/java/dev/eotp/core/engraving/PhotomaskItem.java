package dev.eotp.core.engraving;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

final class PhotomaskItem extends Item {
    static final String DRAFT = "EotpPhotomaskCuts";
    final CircuitPattern design;

    PhotomaskItem(CircuitPattern design) {
        super(new Properties());
        this.design = design;
    }
    static CircuitPattern design(ItemStack stack) {
        return stack.getItem() instanceof PhotomaskItem mask ? mask.design : null;
    }
    static CircuitTrace draft(ItemStack stack) {
        var trace = CircuitTrace.freehand();
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        trace.restore(data.getIntArray(DRAFT), false);
        return trace;
    }
    @Override public Component getName(ItemStack stack) {
        if (design == null) return super.getName(stack);
        if (Circuits.CUSTOM_MASKS.contains(design.key())) return Circuits.tr("custom_mask", design.name());
        return Component.translatableWithFallback(getDescriptionId(), design.name() + " · Photomask");
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server) EngravingMenu.openMask(server, hand, design);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tips, TooltipFlag flag) {
        if (design != null) {
            tips.add(Circuits.tr("mask_reusable").copy().withStyle(ChatFormatting.GRAY));
        } else {
            int count = draft(stack).count();
            tips.add(Circuits.tr("mask_hint").copy().withStyle(ChatFormatting.GRAY));
            if (count != 0) tips.add(Circuits.tr("free", count).copy().withColor(0x9CD3FF));
        }
    }
}
