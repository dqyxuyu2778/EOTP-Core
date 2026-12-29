package dev.eotp.core.compat.laserio;

import com.direwolf20.laserio.client.blockentityrenders.LaserNodeBERender;
import com.direwolf20.laserio.common.blockentities.LaserNodeBE;
import com.direwolf20.laserio.common.items.cards.BaseCard;
import com.direwolf20.laserio.util.CardRender;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Only reached through FMLEnvironment.dist == CLIENT or the client-only beam mixin. */
public final class LaserClient {
    private LaserClient() {}

    static void register(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent e) -> e.register(LaserCards.MENU.get(), ArcaneCardScreen::new));
        bus.addListener((RegisterColorHandlersEvent.Item e) -> LaserCards.CARDS.forEach(card ->
            e.register((stack, tint) -> tint == 2 ? LaserNodeBERender.colors[BaseCard.getChannel(stack) & 15].getRGB()
                : 0xFFFFFFFF, card.get())));
        bus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> LaserCards.CARDS.forEach(card ->
            ItemProperties.register(card.get(), ResourceLocation.fromNamespaceAndPath("laserio", "mode"),
                (stack, world, holder, seed) -> BaseCard.getTransferMode(stack)))));
    }

    public static void beams(LaserNodeBE node) {
        var world = node.getLevel();
        if (world == null || !world.isClientSide) return;
        for (Direction direction : Direction.values()) {
            var handler = node.nodeSideCaches[direction.ordinal()].itemHandler;
            for (int slot = 0; slot < 9; slot++) {
                var stack = handler.getStackInSlot(slot);
                if (!(stack.getItem() instanceof ArcaneCard card)) continue;
                int override = BaseCard.getSneaky(stack);
                if (!LaserTransfer.validDirection(override) || BaseCard.getChannel(stack) < 0 ||
                    BaseCard.getChannel(stack) >= 16 || BaseCard.getTransferMode(stack) < 0 ||
                    BaseCard.getTransferMode(stack) > 1 || !LaserEndpoints.visible(world,
                        node.getBlockPos().relative(direction), LaserTransfer.side(direction, override), card.family)) continue;
                boolean enabled = LaserTransfer.enabled(node, stack);
                var beam = new CardRender(direction, slot, stack, node.getBlockPos(), world, enabled);
                int color = switch (card.family) {
                    case SOURCE -> 0xC681FF;
                    case ESSENTIA -> 0xFFB878;
                    case LUMEN -> 0x8FFAFF;
                };
                float scale = enabled ? 1f / 255f : 0.25f / 255f;
                beam.r = (color >> 16) * scale;
                beam.g = (color >> 8 & 255) * scale;
                beam.b = (color & 255) * scale;
                node.cardRenders.add(beam);
            }
        }
    }
}