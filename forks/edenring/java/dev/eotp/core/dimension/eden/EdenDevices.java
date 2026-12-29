package dev.eotp.core.dimension.eden;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import dev.eotp.core.dimension.eden.blocks.*;
import dev.eotp.core.dimension.eden.blocks.entities.EdenPortalBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class EdenDevices {
    public static final ResourceKey<Level> LEVEL = ResourceKey.create(Registries.DIMENSION, ForkContent.id( "edenring"));
    public static ResourceLocation id(String name) { return ForkContent.id( "edenring/" + name); }
    public static ResourceLocation texture(String path) {
        int split = path.lastIndexOf('/') + 1;
        return ForkContent.id( path.substring(0, split) + "edenring/" + path.substring(split));
    }
    public static final DeferredBlock<AstralliumOreBlock> ASTRALLIUM_ORE = ForkContent.BLOCKS.register("edenring/astrallium_ore", AstralliumOreBlock::new);
    public static final DeferredBlock<GravityCompressorBlock> COMPRESSOR = ForkContent.BLOCKS.register("edenring/gravity_compressor", GravityCompressorBlock::new);
    public static final DeferredBlock<RotatedPillarBlock> GRAVILITE = ForkContent.BLOCKS.register("edenring/gravilite_block", () -> new RotatedPillarBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).lightLevel(state -> 15)));
    public static final DeferredBlock<GraviliteAttachment> SHARDS = ForkContent.BLOCKS.register("edenring/gravilite_shards", () -> new GraviliteAttachment(15, 2, BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER).noCollission().lightLevel(state -> 15)));
    public static final DeferredBlock<GraviliteAttachment> LANTERN = ForkContent.BLOCKS.register("edenring/gravilite_lantern",
            () -> new GraviliteAttachment(8, 4, BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)));
    public static final DeferredBlock<GraviliteTallLantern> TALL_LANTERN = ForkContent.BLOCKS.register("edenring/gravilite_lantern_tall", GraviliteTallLantern::new);
    public static final DeferredBlock<EdenPortalBlock> FRAME = ForkContent.BLOCKS.register("edenring/portal_block", EdenPortalBlock::new);
    public static final DeferredBlock<EdenPortalCenterBlock> PORTAL = ForkContent.BLOCKS.register("edenring/portal_center", EdenPortalCenterBlock::new);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EdenPortalBlockEntity>> PORTAL_ENTITY =
        ForkContent.ENTITIES.register("edenring/portal_center", () -> BlockEntityType.Builder.of(EdenPortalBlockEntity::new, PORTAL.get()).build(null));
    private static final ForkContent.RegistryGroup<net.minecraft.world.entity.EntityType<?>> CREATURES = ForkContent.create(Registries.ENTITY_TYPE);
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<dev.eotp.core.dimension.eden.entities.DiskwingEntity>> DISKWING = CREATURES.register("edenring/diskwing", () -> net.minecraft.world.entity.EntityType.Builder.of(dev.eotp.core.dimension.eden.entities.DiskwingEntity::new, net.minecraft.world.entity.MobCategory.AMBIENT).sized(0.9F, 0.25F).build("edenring:edenring/diskwing"));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<dev.eotp.core.dimension.eden.entities.LightningRayEntity>> LIGHTNING_RAY = CREATURES.register("edenring/lightning_ray", () -> net.minecraft.world.entity.EntityType.Builder.<dev.eotp.core.dimension.eden.entities.LightningRayEntity>of(dev.eotp.core.dimension.eden.entities.LightningRayEntity::new, net.minecraft.world.entity.MobCategory.MISC).noSummon().sized(1, 1).build("edenring:edenring/lightning_ray"));
    public static final DeferredItem<net.neoforged.neoforge.common.DeferredSpawnEggItem> DISKWING_EGG = ForkContent.ITEMS.register("edenring/spawn_egg_diskwing", () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(DISKWING, 0x5b3e52, 0x978090, new net.minecraft.world.item.Item.Properties()));
    public static final DeferredHolder<net.minecraft.world.entity.EntityType<?>, net.minecraft.world.entity.EntityType<dev.eotp.core.dimension.eden.entities.EdenPainting>> PAINTING =
        CREATURES.register("edenring/limphium_painting", () -> net.minecraft.world.entity.EntityType.Builder.<dev.eotp.core.dimension.eden.entities.EdenPainting>of(dev.eotp.core.dimension.eden.entities.EdenPainting::new,
            net.minecraft.world.entity.MobCategory.MISC).sized(0.5F, 0.5F).updateInterval(Integer.MAX_VALUE).clientTrackingRange(10).noSummon().build("edenring:edenring/limphium_painting"));
    public static final DeferredItem<dev.eotp.core.dimension.eden.items.EdenPaintingItem> DECORATION = ForkContent.ITEMS.register("edenring/limphium_painting",
        () -> new dev.eotp.core.dimension.eden.items.EdenPaintingItem(net.minecraft.world.entity.EntityType.PAINTING, new net.minecraft.world.item.Item.Properties()));
    public static final DeferredItem<dev.eotp.core.dimension.eden.items.GuideBookItem> BOOK = ForkContent.ITEMS.register("edenring/guide_book",
        () -> new dev.eotp.core.dimension.eden.items.GuideBookItem(new net.minecraft.world.item.Item.Properties().stacksTo(16)));

    private static final ForkContent.RegistryGroup<net.minecraft.core.particles.ParticleType<?>> PARTICLES = ForkContent.create(Registries.PARTICLE_TYPE);
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, net.minecraft.core.particles.SimpleParticleType> AURITIS_LEAF_PARTICLE = PARTICLES.register("edenring/auritis_leaf_particle", () -> new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, net.minecraft.core.particles.SimpleParticleType> WIND_PARTICLE = PARTICLES.register("edenring/wind_particle", () -> new net.minecraft.core.particles.SimpleParticleType(false));
    public static final DeferredHolder<net.minecraft.core.particles.ParticleType<?>, net.minecraft.core.particles.SimpleParticleType> YOUNG_VOLVOX = PARTICLES.register("edenring/young_volvox", () -> new net.minecraft.core.particles.SimpleParticleType(false));
    private static final ForkContent.RegistryGroup<net.minecraft.sounds.SoundEvent> SOUNDS = ForkContent.create(Registries.SOUND_EVENT);
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> BLOCK_ELECTRIC = SOUNDS.register("edenring/block.electric", () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id("block.electric")));
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> DISKWING_AMBIENT = SOUNDS.register("edenring/entity.diskwing.ambient", () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id("entity.diskwing.ambient")));
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> DISKWING_DAMAGE = SOUNDS.register("edenring/entity.diskwing.damage", () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id("entity.diskwing.damage")));
    static {
        for (String sound : java.util.List.of("edenring/music.common", "edenring/ambience.golden_forest", "edenring/ambience.mycotic_forest", "edenring/ambience.lakeside_dessert", "edenring/ambience.brainstorm", "edenring/ambience.pulse_forest", "edenring/ambience.wind_valley")) {
            SOUNDS.register(sound, () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(ForkContent.EDEN, sound)));
        }
    }
    public static void register(IEventBus bus) {
        registerBookLoot();
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        CREATURES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent event) ->
            event.put(DISKWING.get(), dev.eotp.core.dimension.eden.entities.DiskwingEntity.createMobAttributes().build()));
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent event) ->
            event.register(DISKWING.get(), net.minecraft.world.entity.SpawnPlacementTypes.NO_RESTRICTIONS,
                net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                (type, level, reason, pos, random) -> level.getEntitiesOfClass(dev.eotp.core.dimension.eden.entities.DiskwingEntity.class,
                    new net.minecraft.world.phys.AABB(pos).inflate(16)).size() < 8,
                net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        ForkContent.ITEMS.registerSimpleBlockItem(LANTERN);
        ForkContent.ITEMS.registerSimpleBlockItem(TALL_LANTERN);
        ForkContent.ITEMS.registerSimpleBlockItem(SHARDS);
        ForkContent.ITEMS.registerSimpleBlockItem(ASTRALLIUM_ORE);
        ForkContent.ITEMS.registerSimpleBlockItem(COMPRESSOR);
        ForkContent.ITEMS.registerSimpleBlockItem(GRAVILITE);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                event.accept(DECORATION.get());
                event.accept(BOOK.get());
                event.accept(LANTERN.get());
                event.accept(TALL_LANTERN.get());
            }
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.SPAWN_EGGS) event.accept(DISKWING_EGG.get());
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.REDSTONE_BLOCKS) event.accept(COMPRESSOR.get());
            if (event.getTabKey() == net.minecraft.world.item.CreativeModeTabs.NATURAL_BLOCKS) { event.accept(ASTRALLIUM_ORE.get()); event.accept(GRAVILITE.get()); event.accept(SHARDS.get()); EdenFlora.ALL.forEach(block -> event.accept(block.get())); EdenFlora.LANTERNS.values().forEach(block -> event.accept(block.get())); }
        });
    }
    private static void registerBookLoot() {
        if (net.neoforged.fml.ModList.get().isLoaded("edenring")) return;
        final ResourceLocation[] possibleLocations = new ResourceLocation[] {
    ResourceLocation.parse("chests/end_city_treasure"),
    ResourceLocation.parse("chests/buried_treasure"),
    ResourceLocation.parse("chests/desert_pyramid"),
    ResourceLocation.parse("chests/jungle_temple"),
    ResourceLocation.parse("chests/pillager_outpost"),
    ResourceLocation.parse("chests/shipwreck_treasure"),
    ResourceLocation.parse("chests/simple_dungeon")
  };
  net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.LootTableLoadEvent event) -> {
    for (ResourceLocation resourceLocation: possibleLocations) {
      if (event.getName().equals(resourceLocation)) {
        event.getTable().addPool(LootPool.lootPool().name("edenring_guide")
                .setRolls(ConstantValue.exactly(1))
                .when(LootItemRandomChanceCondition.randomChance(0.4f))
                .add(LootItem.lootTableItem(BOOK.get())).build());
        break;
      }
    }
  });
    }
}
