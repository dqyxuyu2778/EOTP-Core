package dev.eotp.moreplanets;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.*;
public final class DionaEncounters {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");
 private static final DeferredRegister<ParticleType<?>> PARTICLES=DeferredRegister.create(Registries.PARTICLE_TYPE,"moreplanets");
 public static final DeferredHolder<EntityType<?>,EntityType<AlienMiner>> MINER=TYPES.register("alien_miner",()->EntityType.Builder.of(AlienMiner::new,MobCategory.MONSTER).sized(.5F,1.65F).eyeHeight(1.3F).fireImmune().build("moreplanets:alien_miner"));
 public static final DeferredHolder<ParticleType<?>,SimpleParticleType> SPARK=PARTICLES.register("alien_miner_spark",()->new SimpleParticleType(false));
 public static final Map<String,DeferredHolder<SoundEvent,SoundEvent>> SOUNDS=new LinkedHashMap<>();
 static{for(String name:List.of("ambient","hurt","death","charged","attack","shock"))SOUNDS.put(name,ExpansionContent.SOUNDS.register("alien_miner_"+name,()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("moreplanets","alien_miner_"+name))));}
 public static void register(IEventBus bus){TYPES.register(bus);PARTICLES.register(bus);bus.addListener(DionaEncounters::attributes);bus.addListener(DionaEncounters::placements);MorePlanets.ITEMS.register("alien_miner_spawn_egg",()->new DeferredSpawnEggItem(MINER,0x4b4b4b,0xb0c1e3,new Item.Properties()));MorePlanets.block("alien_miner_blood",Blood::new);}
 private static void attributes(EntityAttributeCreationEvent event){event.put(MINER.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,32).add(Attributes.ATTACK_DAMAGE,8).add(Attributes.MOVEMENT_SPEED,.23000000417232513).add(Attributes.FOLLOW_RANGE,16).build());}
 private static void placements(RegisterSpawnPlacementsEvent event){event.register(MINER.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(t,l,r,p,random)->l.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL&&Mob.checkMobSpawnRules(t,l,r,p,random),RegisterSpawnPlacementsEvent.Operation.REPLACE);}
 private static final class Blood extends Block{
  Blood(){super(BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.25F).randomTicks());}
  @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,net.minecraft.util.RandomSource random){if(random.nextInt(200)==0)level.setBlockAndUpdate(pos,MorePlanets.CONTENT.get("diona_surface_rock").get().defaultBlockState());}
 }
}
