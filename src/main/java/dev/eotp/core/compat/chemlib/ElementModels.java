package dev.eotp.core.compat.chemlib;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.BakedModelWrapper;

/** ChemLib's renderer draws the abbreviation and chooses a standalone model for each state.
 * Route only our samples to their painted contents at the NeoForge item render pass. */
final class ElementModels extends BakedModelWrapper<BakedModel> {
    private final Map<Item, BakedModel> samples;

    private ElementModels(BakedModel base, Map<Item, BakedModel> samples) {
        super(base);
        this.samples = Map.copyOf(samples);
    }

    static void register(IEventBus bus) {
        bus.addListener((ModelEvent.RegisterAdditional event) -> {
            for (var d : ElementCatalog.INSTANCE.definitions())
                if (d.texture() != null) event.register(ModelResourceLocation.standalone(d.model()));
        });
        bus.addListener(ElementModels::onBake);
    }

    private static void onBake(ModelEvent.ModifyBakingResult event) {
        var models = event.getModels();
        var byState = new HashMap<ModelResourceLocation, Map<Item, BakedModel>>();
        for (var d : ElementCatalog.INSTANCE.definitions()) {
            if (d.texture() == null) continue;
            var sample = models.get(ModelResourceLocation.standalone(d.model()));
            var parent = ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(
                    "chemlib", "item/element_" + d.state() + "_model"));
            if (sample == null || !models.containsKey(parent)) {
                com.mojang.logging.LogUtils.getLogger().warn("Missing ChemLib model for {}", d.id());
                continue;
            }
            byState.computeIfAbsent(parent, ignored -> new HashMap<>()).put(BuiltInRegistries.ITEM.get(d.id()), sample);
        }
        byState.forEach((id, variants) -> models.computeIfPresent(id, (key, base) -> new ElementModels(base, variants)));
    }

    @Override public BakedModel applyTransform(ItemDisplayContext context, PoseStack poses, boolean left) {
        var transformed = super.applyTransform(context, poses, left);
        return transformed == originalModel ? this : transformed;
    }

    @Override public List<BakedModel> getRenderPasses(ItemStack stack, boolean fabulous) {
        var sample = samples.get(stack.getItem());
        return sample == null ? super.getRenderPasses(stack, fabulous) : sample.getRenderPasses(stack, fabulous);
    }
}
