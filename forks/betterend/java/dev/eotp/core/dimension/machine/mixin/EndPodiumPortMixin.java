package dev.eotp.core.dimension.machine.mixin;

import dev.eotp.core.dimension.end.DragonArena;
import net.minecraft.world.level.levelgen.feature.EndPodiumFeature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndPodiumFeature.class)
abstract class EndPodiumPortMixin {
    @Shadow @Final private boolean active;
    @Inject(method="place", at=@At("HEAD"), cancellable=true)
    private void eotp$place(FeaturePlaceContext<NoneFeatureConfiguration> ctx, CallbackInfoReturnable<Boolean> ci) {
        var world=ctx.level();
        if (!DragonArena.enabled(world)) return;
        var template=DragonArena.template(world,"portal/end_portal_"+(active?"active":"inactive"));
        var size=template.getSize();
        var pos=DragonArena.podium(world).offset(-(size.getX()>>1),-3,-(size.getZ()>>1));
        ci.setReturnValue(template.placeInWorld(world,pos,pos,new StructurePlaceSettings(),ctx.random(),2));
    }
}
