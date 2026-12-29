package dev.eotp.core.fluid.mixin;

import dev.eotp.core.fluid.MigratedPackFluids;
import dev.latvian.mods.kubejs.fluid.FluidTypeBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Use the authored animated sprites for migrated metals and drinks. Their colors are baked into the PNGs.
@Mixin(targets="dev.latvian.mods.kubejs.client.KubeJSClientEventHandler$1", remap=false)
public abstract class PackFluidAppearanceMixin implements IClientFluidTypeExtensions {
    @Shadow @Final private FluidTypeBuilder val$b;

    @Inject(method="getStillTexture()Lnet/minecraft/resources/ResourceLocation;", at=@At("HEAD"), cancellable=true)
    private void eotp$still(CallbackInfoReturnable<ResourceLocation> ci) {
        if (MigratedPackFluids.usesPackTexture(val$b.id)) ci.setReturnValue(val$b.stillTexture);
    }
    @Inject(method="getFlowingTexture()Lnet/minecraft/resources/ResourceLocation;", at=@At("HEAD"), cancellable=true)
    private void eotp$flow(CallbackInfoReturnable<ResourceLocation> ci) {
        if (MigratedPackFluids.usesPackTexture(val$b.id)) ci.setReturnValue(val$b.flowingTexture);
    }

    // KubeJS 2101.7.2 implements the no-context getters only. Keep those (and the stack path)
    // intact. NeoForge and Sodium both call the positional getters on the render thread/slice.
    @Unique private static final ResourceLocation eotp$carbonated = ResourceLocation.parse("kubejs:carbonated_water");
    @Unique private static final ResourceLocation eotp$realm = ResourceLocation.parse("eotp_core:soda_realm");
    @Unique private static final ResourceLocation eotp$sparklingStill = ResourceLocation.parse("eotp_core:block/soda/sparkling_still");
    @Unique private static final ResourceLocation eotp$sparklingFlow = ResourceLocation.parse("eotp_core:block/soda/sparkling_flow");

    @Unique private boolean eotp$useRiverTint(BlockAndTintGetter getter, BlockPos pos) {
        if (getter==null || pos==null || !eotp$carbonated.equals(val$b.id)) return false;
        var world=Minecraft.getInstance().level;
        return world!=null && eotp$realm.equals(world.dimension().location());
    }
    @Override public ResourceLocation getStillTexture(FluidState state, BlockAndTintGetter level, BlockPos pos) {
        return eotp$useRiverTint(level,pos) ? eotp$sparklingStill : getStillTexture();
    }
    @Override public ResourceLocation getFlowingTexture(FluidState state, BlockAndTintGetter level, BlockPos pos) {
        return eotp$useRiverTint(level,pos) ? eotp$sparklingFlow : getFlowingTexture();
    }
    @Override public int getTintColor(FluidState state, BlockAndTintGetter level, BlockPos pos) {
        if (!eotp$useRiverTint(level,pos)) return getTintColor();
        return 0xff000000 | BiomeColors.getAverageWaterColor(level,pos);
    }
}
