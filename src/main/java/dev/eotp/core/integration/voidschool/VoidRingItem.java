package dev.eotp.core.integration.voidschool;

import io.redspace.ironsspellbooks.item.curios.CurioBaseItem;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;
import java.util.List;

public final class VoidRingItem extends CurioBaseItem {
    public VoidRingItem(){super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));withAttributes("ring",new AttributeContainer(VoidContent.POWER,1,AttributeModifier.Operation.ADD_MULTIPLIED_BASE));}
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        if(!level.isClientSide())player.openMenu(new SimpleMenuProvider((id,inv,p)->new VoidRingMenu(id,inv,hand),Component.translatable("item.eotp_core.void_ring")),buf->buf.writeEnum(hand));
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand),level.isClientSide());
    }
    @Override public boolean canEquipFromUse(SlotContext slot,ItemStack stack){return false;}
    @Override public void appendHoverText(ItemStack stack,Item.TooltipContext context,List<Component> lines,TooltipFlag flag){
        lines.add(Component.translatable("tooltip.eotp_core.void_ring"));super.appendHoverText(stack,context,lines,flag);
    }
}
