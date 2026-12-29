package dev.eotp.core.dimension.machine.mixin;
import dev.eotp.core.dimension.end.EnderscapeLayers;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.*;
import org.spongepowered.asm.mixin.*;


@Mixin(value=MultiNoiseBiomeSource.class,priority=500)
abstract class EndMultiNoisePortMixin implements EnderscapeLayers.Source {
    @Unique private volatile EnderscapeLayers eotp$endLayers;
    @Override public void eotp$setEndLayers(EnderscapeLayers layers){eotp$endLayers=layers;}
    @Override public EnderscapeLayers eotp$getEndLayers(){return eotp$endLayers;}
    @WrapMethod(method="getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;")
    private Holder<Biome> eotp$endBiome(int x,int y,int z,Climate.Sampler sampler,Operation<Holder<Biome>> sample){
        var original=sample.call(x,y,z,sampler);
        var layers=eotp$endLayers;
        return layers==null ? original : layers.sample(x,z,original);
    }
}
