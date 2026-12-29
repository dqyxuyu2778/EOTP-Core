package dev.eotp.core.compat.aurora.client;

import com.hollingsworth.arsnouveau.common.block.SourceJar;
import dev.eotp.core.compat.aurora.AuroraLink;
import dev.eotp.core.compat.aurora.CreativeSourceJars;
import java.util.IdentityHashMap;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.compat.aurora.SpecialSource;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid=EOTPCore.MOD_ID, bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class JarItemAppearance {
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        if (!ModList.get().isLoaded("ars_nouveau")) return;
        event.enqueueWork(() -> {
            for (var kind : SpecialSource.all())
                ItemProperties.register(BlockRegistry.SOURCE_JAR.get().asItem(),kind.id,
                    (stack,level,holder,seed)->stack.getOrDefault(kind.amountComponent(),0L)/10000F);
        });
    }

    /** Bind the full model from the matching ordinary jar on every resource reload. */
    @SubscribeEvent
    public static void bakeCreativeJars(ModelEvent.ModifyBakingResult event) {
        if (!ModList.get().isLoaded("ars_nouveau")) return;
        var models = event.getModels();
        var jar = BlockRegistry.SOURCE_JAR.get().defaultBlockState().setValue(SourceJar.fill, 11);
        var creative = BlockRegistry.CREATIVE_SOURCE_JAR.get();
        var full = new IdentityHashMap<SpecialSource, BakedModel>();
        for (var source : SpecialSource.all()) {
            var state = jar.setValue(AuroraLink.AURORA, source.jarState);
            var model = models.get(BlockModelShaper.stateToModelLocation(state));
            if (model != null) full.put(source, model);
        }
        for (var state : creative.getStateDefinition().getPossibleStates()) {
            var source = CreativeSourceJars.kind(state);
            if (source != null && full.containsKey(source)) {
                models.put(BlockModelShaper.stateToModelLocation(state), full.get(source));
            }
        }
        var inventory = ModelResourceLocation.inventory(BuiltInRegistries.ITEM.getKey(creative.asItem()));
        models.computeIfPresent(inventory, (location, base) -> new BakedModelWrapper<BakedModel>(base) {
            private final ItemOverrides variants = new ItemOverrides() {
                @Override
                public BakedModel resolve(BakedModel model, ItemStack stack, ClientLevel level, LivingEntity entity, int seed) {
                    var type = SpecialSource.in(stack);
                    if (type == null) return base.getOverrides().resolve(base, stack, level, entity, seed);
                    return full.getOrDefault(type, base);
                }
            };
            @Override public ItemOverrides getOverrides() { return variants; }
        });
    }

    private JarItemAppearance() {}
}
