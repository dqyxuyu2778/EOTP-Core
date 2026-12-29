package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.item.curios.CurioBaseItem;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.*;
import java.util.List;

public final class GreatTrinityItem extends CurioBaseItem {
    public GreatTrinityItem(Holder<Attribute> power, Holder<Attribute> levels) {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
        withAttributes("head", new AttributeContainer(power, .6, Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(levels, 2, Operation.ADD_VALUE));
    }
    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack,context,lines,flag);
        line(lines,"damage",0x94c5e1);
        line(lines,"material",0x99dcff);
        line(lines,"spirit",0xffa7d9);
        line(lines,"soul",0xa6f7ae);
        line(lines,"secret",0xffe599);
    }
    private static void line(List<Component> lines,String key,int color) {
        lines.add(Component.translatable("tooltip.eotp_core.great_trinity."+key).withColor(color));
    }
}
