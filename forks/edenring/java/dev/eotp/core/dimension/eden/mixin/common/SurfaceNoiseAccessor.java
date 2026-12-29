package dev.eotp.core.dimension.eden.mixin.common;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
@Mixin(targets = "net.minecraft.world.level.levelgen.SurfaceRules$Context")
public interface SurfaceNoiseAccessor {
    @Accessor("stoneDepthAbove") int eotp$stoneDepthAbove();
    @Accessor("randomState") RandomState eotp$randomState();
}
