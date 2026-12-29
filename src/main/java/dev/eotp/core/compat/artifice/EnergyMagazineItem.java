package dev.eotp.core.compat.artifice;

import appeng.api.ids.AEComponents;
import io.redspace.irons_artifice.modifier.ModifierItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import java.util.List;

public final class EnergyMagazineItem extends ModifierItem {
    public static final int CAPACITY = 20_000_000;
    public static final int RELOAD_COST = 1_000_000;
    public EnergyMagazineItem(Properties properties) { super(properties, components -> {}); }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flags) {
        super.appendHoverText(stack, context, lines, flags);
        lines.add(Component.translatable("tooltip.eotp_core.energy_magazine.energy", new MagazineEnergyStorage(stack).getEnergyStored(), CAPACITY).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("tooltip.eotp_core.energy_magazine.cost", RELOAD_COST).withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(stack.has(AEComponents.WIRELESS_LINK_TARGET) ? "tooltip.eotp_core.energy_magazine.linked" : "tooltip.eotp_core.energy_magazine.unlinked").withStyle(stack.has(AEComponents.WIRELESS_LINK_TARGET) ? ChatFormatting.GREEN : ChatFormatting.GRAY));
    }
    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarWidth(ItemStack stack) { return Math.round(13f * new MagazineEnergyStorage(stack).getEnergyStored() / CAPACITY); }
    @Override public int getBarColor(ItemStack stack) { return 0x36D9E8; }
}
