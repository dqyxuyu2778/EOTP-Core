package dev.eotp.core.dimension.machine.mixin;
import java.util.Set;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.eotp.core.dimension.end.EnderscapeLayers;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
@Mixin(BiomeSource.class)
abstract class EndPossibleBiomesPortMixin {
    @ModifyReturnValue(method="possibleBiomes",at=@At("RETURN"))
    private Set<Holder<Biome>> eotp$endStructureBiomes(Set<Holder<Biome>> original){
        if(this instanceof EnderscapeLayers.Source source && source.eotp$getEndLayers()!=null)
            return source.eotp$getEndLayers().possible();
        return original;
    }
}
