package dev.eotp.core.dimension.nether;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.*;

public final class Fireflies {
    private static final ForkContent.RegistryGroup<EntityType<?>> ENTITIES = ForkContent.create(Registries.ENTITY_TYPE);
    private static final ForkContent.RegistryGroup<SoundEvent> SOUNDS = ForkContent.create(Registries.SOUND_EVENT);
    static final TagKey<Block> FLOWERS = TagKey.create(Registries.BLOCK, ForkContent.id("betternether/firefly_flowers"));
    static final TagKey<Block> AVOID_LANDING = TagKey.create(Registries.BLOCK, ForkContent.id("betternether/firefly_avoids_landing"));
    public static final DeferredHolder<EntityType<?>, EntityType<EntityFirefly>> TYPE = ENTITIES.register("betternether/firefly",
        () -> EntityType.Builder.of(EntityFirefly::new, MobCategory.AMBIENT).sized(0.5F, 0.5F).fireImmune().build("betternether:betternether/firefly"));
    static final DeferredHolder<SoundEvent, SoundEvent> FOREST = SOUNDS.register("betternether/ambient.mushroom_forest",
        () -> SoundEvent.createVariableRangeEvent(ForkContent.id("betternether/ambient.mushroom_forest")));
    static final DeferredHolder<SoundEvent, SoundEvent> FLIGHT = SOUNDS.register("betternether/mob.firefly.fly",
        () -> SoundEvent.createVariableRangeEvent(ForkContent.id("betternether/mob.firefly.fly")));
    static final DeferredItem<DeferredSpawnEggItem> EGG = ForkContent.ITEMS.register("betternether/spawn_egg_firefly",
        () -> new DeferredSpawnEggItem(TYPE, 0xffdfa8, 0xe9b65f, new Item.Properties()));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        SOUNDS.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> event.put(TYPE.get(), EntityFirefly.createMobAttributes().build()));
        bus.addListener((RegisterSpawnPlacementsEvent event) -> event.register(TYPE.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EntityFirefly::canSpawn, RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) event.accept(EGG.get());
        });
    }
}
