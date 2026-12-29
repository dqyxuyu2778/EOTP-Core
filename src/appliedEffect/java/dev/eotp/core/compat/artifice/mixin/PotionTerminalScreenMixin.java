package dev.eotp.core.compat.artifice.mixin;
import dev.eotp.core.compat.artifice.PotionBullet;
import dev.ae2effects.client.PotionTerminalScreen;
import dev.ae2effects.EffectKey;
import appeng.menu.me.common.GridInventoryEntry;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(value=PotionTerminalScreen.class,remap=false)
public abstract class PotionTerminalScreenMixin {
 @Inject(method="handleGridInventoryEntryMouseClick",at=@At("HEAD"),cancellable=true)
 private void eotp$fill(GridInventoryEntry entry,int button,ClickType click,CallbackInfo ci){var menu=((PotionTerminalScreen)(Object)this).getMenu();if(button==0&&entry!=null&&entry.getWhat() instanceof EffectKey&&PotionBullet.is(menu.getCarried())){menu.handleInteraction(entry.getSerial(),appeng.helpers.InventoryAction.FILL_ITEM);ci.cancel();}}
}
