package dev.eotp.core.integration.aurora;

import com.github.L_Ender.cataclysm.entity.InternalAnimationMonster.IABossMonsters.Maledictus.Maledictus_Entity;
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

public final class AuroraRegistration {
    private static final String ID = "aurora_maledictus";
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, EOTPCore.MOD_ID);
    static final DeferredHolder<EntityType<?>, EntityType<AuroraMaledictus>> TYPE = TYPES.register(ID,
            () -> EntityType.Builder.<AuroraMaledictus>of(AuroraMaledictus::new, MobCategory.MONSTER)
                    .sized(1.65F, 3.15F).fireImmune().clientTrackingRange(12).updateInterval(1)
                    .setShouldReceiveVelocityUpdates(true).build(EOTPCore.id(ID).toString()));
    private static final DeferredItem<DeferredSpawnEggItem> EGG = EOTPCore.ITEMS.register(ID + "_spawn_egg",
            () -> new DeferredSpawnEggItem(TYPE, 0x192749, 0x4DF8CF, new Item.Properties()));

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(TYPE.get(), Maledictus_Entity.maledictus().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(EGG.get());
        });
        if (FMLEnvironment.dist == Dist.CLIENT) AuroraMaledictusRenderer.register(bus);
    }
}
