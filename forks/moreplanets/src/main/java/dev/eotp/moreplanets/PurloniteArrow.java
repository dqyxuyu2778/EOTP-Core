package dev.eotp.moreplanets;
import net.minecraft.core.Position;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
/** Native projectile persistence, damage, pickup, enchantments and dispenser support. */
public final class PurloniteArrow extends AbstractArrow {
    public PurloniteArrow(EntityType<? extends PurloniteArrow> type,Level level) { super(type,level); }
    public PurloniteArrow(Level level,LivingEntity owner,ItemStack stack,ItemStack weapon) { super(ExpansionContent.ARROW_ENTITY.get(),owner,level,stack.copyWithCount(1),weapon); }
    public PurloniteArrow(Level level,Position pos,ItemStack stack) { super(ExpansionContent.ARROW_ENTITY.get(),pos.x(),pos.y(),pos.z(),level,stack.copyWithCount(1),null); }
    @Override protected ItemStack getDefaultPickupItem() { return new ItemStack(ExpansionContent.ARROW.get()); }
    @Override protected void doPostHurtEffects(LivingEntity target) { super.doPostHurtEffects(target); target.addEffect(new MobEffectInstance(ExpansionContent.PURLONITE,100,0),getOwner()); }
}
