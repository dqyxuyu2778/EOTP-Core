package dev.eotp.core.integration.mining.mixin;

import committee.nova.mods.avaritia.api.common.enchant.InitEnchantment;
import committee.nova.mods.avaritia.api.iface.item.InitEnchantItem;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import java.util.List;

@Mixin(targets = "com.aetherteam.aether.item.tools.gravitite.GravititePickaxeItem", remap = false)
public abstract class GravititeFortuneMixin extends PickaxeItem implements InitEnchantItem {
    @Unique private static final InitEnchantment eotp$fortune = new InitEnchantment(Enchantments.FORTUNE, 3);

    protected GravititeFortuneMixin(Tier tier, Properties properties) { super(tier, properties); }

    @Override public int getInitEnchantLevel(ItemStack stack, Holder<Enchantment> enchantment) {
        return enchantment.is(Enchantments.FORTUNE) ? 3 : 0;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        eotp$fortune.appendHoverText(context, lines);
        super.appendHoverText(stack, context, lines, flag);
    }
}
