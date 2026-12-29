package dev.eotp.core.compat.artifice.mixin;
import dev.eotp.core.compat.artifice.CapacityContext;
import net.minecraft.client.*;import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.*;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
@Pseudo @Mixin(targets="io.redspace.irons_artifice.client.gui.AmmoCountHudOverlay",remap=false)
public abstract class AmmoHudMixin {
 @WrapMethod(method="render") private static void eotp$hud(GuiGraphics g,DeltaTracker t,Operation<Void> original){var p=Minecraft.getInstance().player;if(p==null){original.call(g,t);return;}CapacityContext.run(p.getMainHandItem(),()->original.call(g,t));}
}
