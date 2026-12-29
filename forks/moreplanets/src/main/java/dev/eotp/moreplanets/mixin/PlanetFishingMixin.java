package dev.eotp.moreplanets.mixin;
import dev.eotp.moreplanets.PlanetFishing;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
@Mixin(FishingHook.class)
public abstract class PlanetFishingMixin {
 @ModifyArg(method="retrieve",at=@At(value="INVOKE",target="Lnet/minecraft/server/ReloadableServerRegistries$Holder;getLootTable(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/level/storage/loot/LootTable;"),index=0)
 private ResourceKey<LootTable> moreplanets$catchTable(ResourceKey<LootTable> original){return PlanetFishing.loot((FishingHook)(Object)this,original);}
}
