package dev.eotp.core.integration.voidschool;

import dev.eotp.core.EOTPCore;
import dev.eotp.core.integration.holy.AetherArtEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class FuriosoContent {
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, EOTPCore.MOD_ID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, EOTPCore.MOD_ID);
    public static final DeferredHolder<EntityType<?>,EntityType<dev.eotp.core.integration.holy.TrinityConvergenceEntity>> CONVERGENCE = ENTITIES.register("trinity_convergence", () -> EntityType.Builder.of(dev.eotp.core.integration.holy.TrinityConvergenceEntity::new,MobCategory.MISC).sized(.2f,.2f).clientTrackingRange(10).updateInterval(1).noSave().noSummon().build("eotp_core:trinity_convergence"));
    public static final DeferredHolder<EntityType<?>,EntityType<dev.eotp.core.integration.holy.SpaceSlashEntity>> SPACE_SLASH =
            ENTITIES.register("space_slash", () -> EntityType.Builder.of(dev.eotp.core.integration.holy.SpaceSlashEntity::new,MobCategory.MISC)
                    .sized(.1f,.1f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build("eotp_core:space_slash"));
    public static final DeferredHolder<SoundEvent,SoundEvent> CONVERGENCE_AUDIO = SOUNDS.register("trinity_convergence", () -> SoundEvent.createVariableRangeEvent(EOTPCore.id("trinity_convergence")));
    public static final DeferredHolder<SoundEvent,SoundEvent> SPACE_SLASH_AUDIO = SOUNDS.register("space_slash",
            () -> SoundEvent.createVariableRangeEvent(EOTPCore.id("space_slash")));
    public static final DeferredHolder<EntityType<?>,EntityType<AetherArtEntity>> AETHER_ART=ENTITIES.register("aether_art",
            ()->EntityType.Builder.<AetherArtEntity>of(AetherArtEntity::new,MobCategory.MISC)
                    .sized(.1f,.1f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build("eotp_core:aether_art"));
    public static final DeferredHolder<SoundEvent, SoundEvent> RUNE_TWIN_AUDIO =
            SOUNDS.register("void_rune_twin_blades", () -> SoundEvent.createVariableRangeEvent(RuneTwinSpell.ID));
    public static final DeferredHolder<EntityType<?>, EntityType<RuneTwinSequence>> RUNE_TWIN_SEQUENCE =
            ENTITIES.register("void_rune_twin_sequence", () -> EntityType.Builder.<RuneTwinSequence>of(RuneTwinSequence::new, MobCategory.MISC)
                    .sized(.1f, .1f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build("eotp_core:void_rune_twin_sequence"));
    public static final DeferredHolder<EntityType<?>, EntityType<FuriosoSequence>> SEQUENCE = ENTITIES.register("furioso_sequence",
            () -> EntityType.Builder.<FuriosoSequence>of(FuriosoSequence::new, MobCategory.MISC).sized(.1f, .1f)
                    .clientTrackingRange(8).updateInterval(1).noSave().noSummon().build("eotp_core:furioso_sequence"));
    public static final DeferredHolder<EntityType<?>,EntityType<dev.eotp.core.integration.holy.GemCutEntity>> GEM_CUT=ENTITIES.register("tourmaline_triple_cut",
            () -> EntityType.Builder.<dev.eotp.core.integration.holy.GemCutEntity>of(dev.eotp.core.integration.holy.GemCutEntity::new, MobCategory.MISC)
                    .sized(.1f,.1f).clientTrackingRange(6).updateInterval(1).noSave().noSummon().build("eotp_core:tourmaline_triple_cut"));
    public static final DeferredHolder<EntityType<?>,EntityType<dev.eotp.core.integration.holy.PinkFeatherFlight>> PINK_FEATHER=ENTITIES.register("pink_feather_missile",
            () -> EntityType.Builder.<dev.eotp.core.integration.holy.PinkFeatherFlight>of(dev.eotp.core.integration.holy.PinkFeatherFlight::new, MobCategory.MISC)
                    .sized(.1f,.1f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build("eotp_core:pink_feather_missile"));
    public static final DeferredHolder<EntityType<?>,EntityType<dev.eotp.core.integration.holy.SoulOrb>> SOUL_ORB =
            ENTITIES.register("trinity_soul", () -> EntityType.Builder.of(dev.eotp.core.integration.holy.SoulOrb::new, MobCategory.MISC)
                    .sized(.15f,.15f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build("eotp_core:trinity_soul"));
    public static final DeferredHolder<EntityType<?>,EntityType<dev.eotp.core.integration.holy.MaterialSlash>> MATERIAL_SLASH =
            ENTITIES.register("trinity_material", () -> EntityType.Builder.of(dev.eotp.core.integration.holy.MaterialSlash::new, MobCategory.MISC)
                    .sized(.1f,.1f).clientTrackingRange(8).updateInterval(1).noSave().noSummon().build("eotp_core:trinity_material"));
    public static final DeferredHolder<SoundEvent, SoundEvent> PERFORMANCE = SOUNDS.register("furioso_replica",
            () -> SoundEvent.createVariableRangeEvent(FuriosoSpell.ID));

    static final java.util.List<DeferredHolder<SoundEvent,SoundEvent>> STAGES =
            java.util.stream.IntStream.rangeClosed(1,9).mapToObj(stage -> {
                String path = "furioso/stage_" + stage;
                return SOUNDS.<SoundEvent>register(path, () -> SoundEvent.createVariableRangeEvent(EOTPCore.id(path)));
            }).toList();

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        SOUNDS.register(bus);
    }

    private FuriosoContent() {}
}
