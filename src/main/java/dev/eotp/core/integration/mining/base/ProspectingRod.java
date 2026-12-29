package dev.eotp.core.integration.mining.base;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;

import java.util.List;

/** A column probe. Query IE's own map; never sample an ore or generate remote chunks. */
public final class ProspectingRod extends Item {
    private static final String PREFIX = "item.eotp_core.prospecting_rod.";

    public ProspectingRod() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null) return InteractionResult.PASS;
        Level level = context.getLevel();
        probe(level, player, context.getClickedPos());
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        probe(level, player, player.blockPosition());
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(PREFIX + "use").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable(PREFIX + "detail").withStyle(ChatFormatting.DARK_AQUA));
    }

    private void probe(Level level, Player player, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || player.getCooldowns().isOnCooldown(this)) return;
        player.getCooldowns().addCooldown(this, 10);
        if (ModList.get().isLoaded("immersiveengineering")) {
            Deposits.read(server, player, pos);
        } else {
            player.displayClientMessage(Component.translatable(PREFIX + "missing"), true);
        }
    }

    private static final class Deposits {
        static void read(ServerLevel level, Player player, BlockPos pos) {
            var info = ExcavatorHandler.getMineralWorldInfo(level, pos);
            boolean detail = player.isShiftKeyDown();
            var result = Component.translatable(PREFIX + "position", pos.getX(), pos.getZ())
                    .withStyle(ChatFormatting.GRAY);
            int found = 0;
            for (var pair : info.getAllVeins()) {
                var vein = pair.getFirst();
                var id = vein.getMineralName();
                if (id == null) continue;
                var mix = vein.getMineral(level);
                if (mix == null) continue;
                if (found++ > 0) result.append(detail ? "\n" : " · ");
                result.append(Component.translatableWithFallback(MineralMix.getTranslationKey(id),
                        MineralMix.getPlainName(id)).withStyle(ChatFormatting.GOLD));
                if (vein.isDepleted()) {
                    result.append(Component.translatable(PREFIX + "depleted").withStyle(ChatFormatting.RED));
                }
                if (!detail) continue;
                var remaining = ExcavatorHandler.mineralVeinYield <= 0
                        ? Component.translatable(PREFIX + "infinite")
                        : Component.literal(String.valueOf(Math.max(0, ExcavatorHandler.mineralVeinYield - vein.getDepletion())));
                result.append(Component.translatable(PREFIX + "deposit", vein.getPos().x(), vein.getPos().z(),
                        remaining).withStyle(ChatFormatting.AQUA));
                boolean first = true;
                for (var ore : mix.outputs) {
                    var sample = ore.stack().get();
                    if (sample.isEmpty()) continue;
                    result.append(first ? "\n  " : " · ");
                    result.append(sample.getHoverName().copy().withStyle(ChatFormatting.WHITE));
                    result.append(" " + Math.round(ore.chance() * 100) + "%");
                    first = false;
                }
            }
            if (found == 0) result.append(Component.translatable(PREFIX + "empty"));
            player.displayClientMessage(result, !detail);
        }
    }
}
