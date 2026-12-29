package dev.eotp.core.compat.artifice;

import dev.eotp.core.compat.artifice.mixin.EchoEffectInvoker;
import dev.eotp.core.compat.artifice.mixin.EchoSpellInvoker;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.menu.GunContainer;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.effect.EchoingStrikesEffect;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class ArtificeEvents {
    public static void playerTick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (player.level().isClientSide() || player.tickCount % 20 != 0 || !ModList.get().isLoaded("appflux")) return;
        // A container menu owns a copy of the modifier inventory. Never update behind that copy.
        if (player.containerMenu instanceof io.redspace.irons_artifice.menu.GunModifierMenu) return;
        for (ItemStack stack : player.getInventory().items) charge(player, stack);
        for (ItemStack stack : player.getInventory().offhand) charge(player, stack);
    }
    private static void charge(net.minecraft.world.entity.player.Player player, ItemStack stack) {
        if (stack.getItem() instanceof EnergyMagazineItem) FluxMagazineCharging.charge(player, stack);
        else if (stack.getItem() instanceof GunItem) {
            GunContainer container = new GunContainer(stack);
            boolean changed = false;
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack accessory = container.getItem(i);
                if (accessory.getItem() instanceof EnergyMagazineItem && FluxMagazineCharging.charge(player, accessory) > 0) changed = true;
            }
            if (changed) container.setChanged();
        }
    }
    public static void damage(LivingDamageEvent.Post event) {
        if (event.getEntity().level().isClientSide() || event.getNewDamage() <= 0 || !(event.getEntity() instanceof Enemy)) return;
        if (!(event.getSource().getDirectEntity() instanceof Bullet bullet)
                || !(bullet.getOwner() instanceof LivingEntity owner)
                || !bullet.getProfile().peek(ArtificeContent.ECHO)) return;
        // Native bullet piercing already deduplicates targets. This also protects against repeated damage hooks.
        String key = "eotp_echo_" + event.getEntity().getUUID();
        if (bullet.getPersistentData().getBoolean(key)) return;
        bullet.getPersistentData().putBoolean(key, true);
        int amplifier = ((EchoSpellInvoker) SpellRegistry.ECHOING_STRIKES_SPELL.get()).eotp$amplifier(1, owner);
        float damage = event.getNewDamage() * EchoingStrikesEffect.getDamageModifier(amplifier, owner);
        EchoEffectInvoker.eotp$arrow(owner, owner.level(), event.getEntity(), damage);
    }
    public static void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.is(ArtificeContent.ECHO_ROUND.get()))
            event.getToolTip().add(Component.translatable("tooltip.eotp_core.echo_round").withStyle(ChatFormatting.LIGHT_PURPLE));
        if (stack.getItem() instanceof GunItem && EnergyReload.installed(stack)) {
            GunContainer inventory = new GunContainer(stack);
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack accessory = inventory.getItem(i);
                if (accessory.getItem() instanceof EnergyMagazineItem)
                    event.getToolTip().add(Component.translatable("tooltip.eotp_core.energy_magazine.energy",
                            new MagazineEnergyStorage(accessory).getEnergyStored(), EnergyMagazineItem.CAPACITY).withStyle(ChatFormatting.AQUA));
            }
        }
    }
}
