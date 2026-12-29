package dev.eotp.core.compat.largejar;

import blusunrize.immersiveengineering.common.items.HammerItem;
import blusunrize.immersiveengineering.common.register.IEItems;
import dev.eotp.core.EOTPCore;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

public final class ZaniteHammer extends HammerItem {
    static void register(IEventBus bus) {
        var item = EOTPCore.ITEMS.register("zanite_hammer", ZaniteHammer::new);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, ZaniteHammer::tryFormJar);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey()==CreativeModeTabs.TOOLS_AND_UTILITIES) event.accept(item.get());
        });
    }

    private static void tryFormJar(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_BEFORE_BLOCK || event.getPlayer() == null) return;
        var stack = event.getItemStack();
        if (!(stack.getItem() instanceof ZaniteHammer) && !stack.is(IEItems.Tools.HAMMER.get())) return;

        var context = event.getUseOnContext();
        var player = event.getPlayer();
        // This hook runs just before ItemStack applies its adventure-mode placement check.
        if (!player.getAbilities().mayBuild && !stack.canPlaceOnBlockInAdventureMode(
                new BlockInWorld(context.getLevel(), context.getClickedPos(), false))) return;
        var base = LargeJar.find(context);
        if (base == null) return;
        if (context.getLevel() instanceof ServerLevel level) {
            if (!LargeJar.form(level, base, context)) {
                event.cancelWithResult(ItemInteractionResult.FAIL);
                return;
            }
            level.playSound(null, context.getClickedPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 0.85f);
        }
        var result = ItemInteractionResult.sidedSuccess(context.getLevel().isClientSide);
        if (result.result().indicateItemUse()) player.awardStat(Stats.ITEM_USED.get(stack.getItem()));
        event.cancelWithResult(result);
    }
}
