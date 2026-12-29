package dev.eotp.core.integration.fieryiron;

import com.github.L_Ender.cataclysm.entity.AnimationMonster.BossMonsters.Ignis_Entity;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FieryIronRegistration {
    private static final String ID = "fiery_iron_ignis";
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, EOTPCore.MOD_ID);
    static final DeferredHolder<EntityType<?>, EntityType<FieryIronIgnis>> TYPE = TYPES.register(ID,
            () -> EntityType.Builder.<FieryIronIgnis>of(FieryIronIgnis::new, MobCategory.MONSTER)
                    .sized(2.25F, 3.5F).fireImmune().clientTrackingRange(10)
                    .setShouldReceiveVelocityUpdates(true).build(EOTPCore.id(ID).toString()));
    private static final DeferredItem<DeferredSpawnEggItem> EGG = EOTPCore.ITEMS.register(ID + "_spawn_egg",
            () -> new DeferredSpawnEggItem(TYPE, 0x3C2323, 0xFBAD24, new Item.Properties()));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(), Ignis_Entity.ignis().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(EGG.get());
        });
        if (FMLEnvironment.dist == Dist.CLIENT) FieryIronIgnisRenderer.register(bus);
    }
}