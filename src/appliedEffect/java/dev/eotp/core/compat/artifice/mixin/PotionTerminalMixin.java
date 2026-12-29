package dev.eotp.core.compat.artifice.mixin;
import dev.eotp.core.compat.artifice.PotionBullet;
import dev.ae2effects.*;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.*;
@Pseudo @Mixin(value=PotionTerminalMenu.class,remap=false)
public abstract class PotionTerminalMixin {
 @Shadow @Final private PotionTerminalPart terminal;
 @Inject(method="fillCarriedBottle",at=@At("HEAD"),cancellable=true)
 private void eotp$fill(EffectKey key,CallbackInfoReturnable<Boolean> cir){
  var self=(PotionTerminalMenu)(Object)this;if(!PotionBullet.is(self.getCarried()))return;
  if(self.isClientSide()||!self.stillValid(self.getPlayer())||!terminal.getMainNode().isActive()){cir.setReturnValue(false);return;}
  cir.setReturnValue(PotionBullet.fill(self,key,terminal.getMainNode().getGrid(),self.getActionSource(),key.effect(),key.amplifier()));
 }
}
