package dev.eotp.forks.betternether;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
public final class NetherBuilders implements KubeJSPlugin {
    @Override public void registerBuilderTypes(dev.latvian.mods.kubejs.registry.BuilderTypeRegistry registry) {
        registry.of(net.minecraft.core.registries.Registries.BLOCK, types -> types.add(net.minecraft.resources.ResourceLocation.parse("betternether:cut_soul_sandstone"), CutSandstoneBuilder.class, CutSandstoneBuilder::new));
    }
}
