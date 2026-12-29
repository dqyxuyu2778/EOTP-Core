package dev.eotp.core.dimension.end.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.*;
import dev.eotp.core.dimension.end.EndArmor;

@EventBusSubscriber(modid="betterend",value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class CrystaliteClient {
    interface CopyExtraState { void copyPropertiesFrom(HumanoidModel<LivingEntity> original); }
    @SubscribeEvent public static void register(RegisterClientExtensionsEvent event) {
        var extensions=new IClientItemExtensions() {
            final HumanoidModel<LivingEntity> helmet=CrystaliteHelmetModel.createModel(null), boots=CrystaliteBootsModel.createModel(null),
                legs=CrystaliteLeggingsModel.createModel(null), chest=CrystaliteChestplateModel.createRegularModel(null),
                slim=CrystaliteChestplateModel.createThinModel(null);
            @Override @SuppressWarnings("unchecked") public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack,
                    EquipmentSlot slot,HumanoidModel<?> original) {
                var model=switch(slot) {
                    case HEAD -> helmet;
                    case FEET -> boots;
                    case LEGS -> legs;
                    case CHEST -> entity instanceof AbstractClientPlayer p && p.getSkin().model().id().equals("slim") ? slim : chest;
                    default -> null;
                };
                if(model==null)return original;
                var parent=(HumanoidModel<LivingEntity>)original;
                parent.copyPropertiesTo(model);
                if(model instanceof CopyExtraState copy)copy.copyPropertiesFrom(parent);
                return model;
            }
        };
        event.registerItem(extensions,BuiltInRegistries.ITEM.stream().filter(i->i instanceof EndArmor.Crystalite).toArray(Item[]::new));
    }
}
