package dev.eotp.core.integration.creeponia;

import com.benjamin.aoaplus.entity.base.LegacySpawns;
import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.creeponia.fx.BlastMesh.Kind;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The same registry path denotes a block, its item and its primed entity in separate registries. */
public final class CreeponiaContent {
    private static final ResourceLocation CREEPONIA = ResourceLocation.parse("aoa3:creeponia");
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, EOTPCore.MOD_ID);
    static final List<Family> FAMILIES = List.of(
            new Family("gem"), new Family("black_hole"), new Family("white_hole"),
            new Family("nuclear"), new Family("stormflash"));

    static final DeferredHolder<EntityType<?>, EntityType<HoleEntity>> BLACK_HOLE =
            hole("black_hole", Kind.BLACK_TNT);
    static final DeferredHolder<EntityType<?>, EntityType<HoleEntity>> WHITE_HOLE =
            hole("white_hole", Kind.WHITE_TNT);

    private static DeferredHolder<EntityType<?>, EntityType<HoleEntity>> hole(String id, Kind kind) {
        return TYPES.register(id, () -> EntityType.Builder.<HoleEntity>of(
                (type, level) -> new HoleEntity(type, level, kind), MobCategory.MISC)
                .sized(.17F, .17F).fireImmune().noSave().noSummon()
                .clientTrackingRange(5).updateInterval(Integer.MAX_VALUE).build(EOTPCore.id(id).toString()));
    }

    private CreeponiaContent() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(CreeponiaContent::attributes);
        bus.addListener(CreeponiaContent::placements);
        bus.addListener(CreeponiaContent::creativeTab);
        bus.addListener(CreeponiaContent::commonSetup);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        for (Family family : FAMILIES)
            event.put(family.creeper.get(), Creeper.createAttributes().build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        // AoAPlus 1.17f restores Creeponia. Its spawn predicate tests block light, even by day.
        boolean restored = ModList.get().isLoaded("aoaplus");
        for (Family family : FAMILIES) {
            event.register(family.creeper.get(), SpawnPlacementTypes.ON_GROUND,
                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                    (type, level, reason, pos, random) -> restored
                            && CREEPONIA.equals(level.getLevel().dimension().location())
                            && LegacySpawns.monster(type, level, reason, pos, random),
                    RegisterSpawnPlacementsEvent.Operation.REPLACE);
        }
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (!event.getTabKey().location().equals(EOTPCore.id("main"))) return;
        for (Family family : FAMILIES) {
            event.accept(family.tntItem.get());
            event.accept(family.essence.get());
        }
    }

    private static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (Family family : FAMILIES)
                DispenserBlock.registerBehavior(family.tntItem.get(), family.block.get().dispenseBehavior());
        });
    }

    static final class Family {
        final String id;
        final DeferredBlock<CreeponiaTntBlock> block;
        final DeferredItem<BlockItem> tntItem;
        final DeferredItem<Item> essence;
        final DeferredHolder<EntityType<?>, EntityType<CreeponiaPrimedTnt>> primed;
        final DeferredHolder<EntityType<?>, EntityType<Creeper>> creeper;

        private Family(String id) {
            this.id = id;
            String tntId = id + "_tnt";
            String mobId = id + "_creeper";
            block = EOTPCore.BLOCKS.register(tntId, () -> new CreeponiaTntBlock(this));
            tntItem = EOTPCore.ITEMS.registerSimpleBlockItem(block);
            essence = EOTPCore.ITEMS.registerSimpleItem(id + "_gunpowder_essence");
            primed = TYPES.register(tntId, () -> EntityType.Builder.<CreeponiaPrimedTnt>of(
                    (type, level) -> new CreeponiaPrimedTnt(type, level, block.get()), MobCategory.MISC)
                    .fireImmune().sized(0.98F, 0.98F).eyeHeight(0.15F).clientTrackingRange(10)
                    .updateInterval(10).build(EOTPCore.id(tntId).toString()));
            creeper = TYPES.register(mobId, () -> EntityType.Builder.of(Creeper::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.7F).clientTrackingRange(8).build(EOTPCore.id(mobId).toString()));
        }
    }
}
