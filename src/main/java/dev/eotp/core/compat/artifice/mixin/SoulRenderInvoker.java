package dev.eotp.core.compat.artifice.mixin;
import com.github.L_Ender.cataclysm.items.Soul_Render;
import net.minecraft.world.level.Level;import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;import org.spongepowered.asm.mixin.gen.Invoker;
@Mixin(value=Soul_Render.class,remap=false)
public interface SoulRenderInvoker {
 @Invoker("spawnHalberd")void eotp$halberd(double x,double z,double minY,double maxY,float angle,int delay,Level level,LivingEntity owner);
}
