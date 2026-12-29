package dev.eotp.core.compat.artifice.mixin;
import io.redspace.irons_artifice.menu.GunModifierScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.*;import org.spongepowered.asm.mixin.injection.*;import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo @Mixin(value=GunModifierScreen.class,remap=false)
public abstract class GunModifierScreenMixin extends net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<io.redspace.irons_artifice.menu.GunModifierMenu> {
 protected GunModifierScreenMixin(io.redspace.irons_artifice.menu.GunModifierMenu menu,net.minecraft.world.entity.player.Inventory inv,net.minecraft.network.chat.Component title){super(menu,inv,title);}
 @Inject(method="init",at=@At("TAIL"))private void eotp$title(CallbackInfo ci){if(getMenu().getModifierSlots().size()>16)titleLabelY=-12;}
 @Inject(method="renderGunPreview",at=@At("HEAD"),cancellable=true)private void eotp$preview(GuiGraphics g,float partial,CallbackInfo ci){if(((GunModifierScreen)(Object)this).getMenu().getModifierSlots().size()>8)ci.cancel();}
}

