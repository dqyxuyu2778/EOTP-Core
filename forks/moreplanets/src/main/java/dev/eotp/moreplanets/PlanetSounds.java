package dev.eotp.moreplanets;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import net.neoforged.neoforge.registries.DeferredHolder;

/** More Planets MPSounds (MIT). Delay the sound lookups until after the registries bind. */
public final class PlanetSounds {
    private PlanetSounds() {}
    private static DeferredHolder<SoundEvent,SoundEvent> sound(String path) {
        return ExpansionContent.SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(MorePlanets.MOD_ID, path)));
    }
    public static final DeferredHolder<SoundEvent,SoundEvent> WORM_HURT = sound("infected_mob_hurt");
    public static final DeferredHolder<SoundEvent,SoundEvent> WORM_EXPLODE = sound("infected_mob_explode");
    public static final DeferredHolder<SoundEvent,SoundEvent> UNLOCK = sound("unlock_treasure_chest");
    public static final DeferredHolder<SoundEvent,SoundEvent> SMALL_JUMP = sound("slime_small_jump");
    public static final SoundType JELLY = new DeferredSoundType(1, 1,
            sound("slime_small_destroy"), () -> SoundEvents.SLIME_BLOCK_STEP, sound("slime_small_place"),
            () -> SoundEvents.SLIME_BLOCK_HIT, () -> SoundEvents.SLIME_BLOCK_FALL);
    public static final SoundType LILY = new DeferredSoundType(1, 1,
            () -> SoundEvents.GRASS_BREAK, () -> SoundEvents.GRASS_STEP, sound("lilypad_place"),
            () -> SoundEvents.GRASS_HIT, () -> SoundEvents.GRASS_FALL);
    public static final SoundType CORE = new DeferredSoundType(1, 1,
            PlanetProjectiles.DESTROY, () -> SoundEvents.SLIME_BLOCK_STEP, () -> SoundEvents.SLIME_BLOCK_PLACE,
            () -> SoundEvents.SLIME_BLOCK_HIT, () -> SoundEvents.SLIME_BLOCK_FALL);
    public static void bootstrap() { /* Register on ExpansionContent.SOUNDS before the first registry event. */ }
}
