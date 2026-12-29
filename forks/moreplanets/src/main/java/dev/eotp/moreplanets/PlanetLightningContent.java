package dev.eotp.moreplanets;
import net.minecraft.core.*;import net.minecraft.core.registries.*;import net.minecraft.resources.ResourceLocation;import net.minecraft.sounds.*;import net.minecraft.world.entity.*;import net.minecraft.world.entity.player.Player;import net.minecraft.world.effect.*;import net.minecraft.world.level.*;import net.minecraft.world.phys.AABB;import net.minecraft.util.Mth;import net.neoforged.bus.api.IEventBus;import net.neoforged.neoforge.registries.*;
/** Registry holders stay separate from LightningBolt class initialization. */
public final class PlanetLightningContent {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<PlanetLightning>> NIBIRU=type("nibiru_lightning_bolt"),DARK=type("dark_lightning_bolt"),BEAM=type("alien_beam");
 public static final DeferredHolder<SoundEvent,SoundEvent> THUNDER=ExpansionContent.SOUNDS.register("loud_thunder",()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("moreplanets","loud_thunder"))),BEAM_SOUND=ExpansionContent.SOUNDS.register("alien_beam",()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("moreplanets","alien_beam")));
 private static DeferredHolder<EntityType<?>,EntityType<PlanetLightning>> type(String id){return TYPES.register(id,()->EntityType.Builder.of(PlanetLightning::new,MobCategory.MISC).sized(1,1).fireImmune().clientTrackingRange(32).updateInterval(1).build("moreplanets:"+id));}
 public static void register(IEventBus bus){TYPES.register(bus);}
}
