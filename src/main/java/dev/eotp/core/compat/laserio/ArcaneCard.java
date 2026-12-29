package dev.eotp.core.compat.laserio;

import com.direwolf20.laserio.common.items.cards.BaseCard;
import com.direwolf20.laserio.common.items.upgrades.OverclockerCard;
import dev.eotp.core.compat.laserio.LaserEndpoints.Family;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import java.util.List;

public final class ArcaneCard extends BaseCard {
    public final Family family;
    private final CardRule initial;

    ArcaneCard(Family family) {
        // Native 1.9.11 cache classifies all unknown BaseCards as MISSING. Never masquerade
        // as ITEM/FLUID/ENERGY/CHEMICAL or allow a stocker to access another family.
        CARDTYPE = CardType.MISSING;
        this.family = family;
        this.initial = CardRule.initial(family);
    }

    CardRule rule(ItemStack stack) {
        return stack.getOrDefault(LaserCards.RULE.get(), initial);
    }

    static int upgrades(ItemStack card) {
        var stack = getInventory(card).getStackInSlot(1);
        return stack.getItem() instanceof OverclockerCard ? Math.clamp(stack.getCount(), 0, 4) : 0;
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer server && stack.getCount() == 1)
            ArcaneCardMenu.open(server, stack, null, (byte)-1, -1);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @OnlyIn(Dist.CLIENT)
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        var rule = rule(stack);
        tooltip.add(Component.translatable(rule.allow() ? "gui.eotp_core.laser.allow" : "gui.eotp_core.laser.deny",
            rule.selection().size()).withStyle(ChatFormatting.DARK_AQUA));
        CardRule.Cargo cargo = stack.get(LaserCards.CARGO.get());
        if (cargo != null) tooltip.add(Component.translatable("gui.eotp_core.laser.pending",
            cargo.key().toString(), cargo.units()).withStyle(ChatFormatting.GOLD));
    }
}