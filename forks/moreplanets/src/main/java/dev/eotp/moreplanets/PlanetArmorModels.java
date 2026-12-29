package dev.eotp.moreplanets;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid="moreplanets", value=Dist.CLIENT)
public final class PlanetArmorModels {
    private static final Map<String, HumanoidModel<?>> MODELS = new HashMap<>();
    private static ModelLayerLocation layer(String id) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("moreplanets", id), "armor");
    }
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (String key : PlanetEquipmentGeometry.PARTS.keySet()) {
            if (!key.startsWith("armor/")) continue;
            String id = key.substring(6);
            event.registerLayerDefinition(layer(id), () -> {
                var mesh = HumanoidArmorModel.createBodyLayer(new CubeDeformation(id.endsWith("_leggings") ? .5F : 1F));
                PlanetEquipmentGeometry.attach(mesh.getRoot(), key);
                return LayerDefinition.create(mesh, 64, 32);
            });
        }
    }
    @SubscribeEvent public static void bake(EntityRenderersEvent.AddLayers event) {
        MODELS.clear();
        for (String key : PlanetEquipmentGeometry.PARTS.keySet()) {
            if (key.startsWith("armor/")) {
                String id = key.substring(6);
                MODELS.put(id, new HumanoidArmorModel<>(event.getEntityModels().bakeLayer(layer(id))));
            }
        }
    }
    @SubscribeEvent public static void extensions(RegisterClientExtensionsEvent event) {
        for (String key : PlanetEquipmentGeometry.PARTS.keySet()) {
            if (!key.startsWith("armor/")) continue;
            String id = key.substring(6);
            var item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("moreplanets", id)).orElseThrow();
            event.registerItem(new IClientItemExtensions() {
                @Override public HumanoidModel<?> getHumanoidArmorModel(LivingEntity wearer, ItemStack stack,
                        EquipmentSlot slot, HumanoidModel<?> original) {
                    return MODELS.getOrDefault(id, original);
                }
            }, item);
        }
    }
}
