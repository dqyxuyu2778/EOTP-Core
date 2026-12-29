package dev.eotp.moreplanets;

import net.minecraft.core.particles.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.*;
import net.minecraft.util.Mth;
import net.minecraft.world.Difficulty;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;
import net.neoforged.neoforge.registries.*;

/** Native slime AI/physics with original More Planets flavor, timing, particles and drops. */
public final class FronosFauna {
    private FronosFauna() {}
    public static final String[] FLAVORS = {"grape","raspberry","strawberry","berry","lime","orange","green","lemon"};
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE,MorePlanets.MOD_ID);
    public static final DeferredHolder<EntityType<?>,EntityType<JellySlime>> JELLY = ENTITIES.register("jelly_slime", () -> EntityType.Builder.of(JellySlime::new,MobCategory.MONSTER).sized(.51000005F,.51000005F).clientTrackingRange(10).build("moreplanets:jelly_slime"));
    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        MorePlanets.ITEMS.register("jelly_slime_spawn_egg", () -> new DeferredSpawnEggItem(JELLY,0xF4456D,0xC73859,new Item.Properties()));
        bus.addListener(FronosFauna::attributes);
        bus.addListener(FronosFauna::spawns);
        NeoForge.EVENT_BUS.addListener(FronosFauna::split);
    }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(JELLY.get(), Mob.createMobAttributes().add(Attributes.ATTACK_DAMAGE).build());
    }
    private static void spawns(RegisterSpawnPlacementsEvent event) {
        event.register(JELLY.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type,level,reason,pos,random) -> level.getDifficulty()!=Difficulty.PEACEFUL && Mob.checkMobSpawnRules(type,level,reason,pos,random),RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
    private static void split(MobSplitEvent event) {
        if (event.getParent() instanceof JellySlime parent) for (Mob child : event.getChildren()) {
            if (child instanceof JellySlime jelly) jelly.setFlavor(parent.flavor());
        }
    }
    public static final class JellySlime extends Slime {
  @Override protected net.minecraft.sounds.SoundEvent getJumpSound() {
   return isTiny() ? dev.eotp.moreplanets.PlanetSounds.SMALL_JUMP.get() : super.getJumpSound();
  }
        private static final EntityDataAccessor<Integer> FLAVOR = SynchedEntityData.defineId(JellySlime.class,EntityDataSerializers.INT);
        public JellySlime(EntityType<? extends Slime> type, Level level) { super(type,level); setFlavor(random.nextInt(FLAVORS.length)); }
        @Override protected void defineSynchedData(SynchedEntityData.Builder builder) { super.defineSynchedData(builder);builder.define(FLAVOR,0); }
        public int flavor() { return entityData.get(FLAVOR); }
        public void setFlavor(int value) { entityData.set(FLAVOR,Mth.clamp(value,0,FLAVORS.length-1)); }
        public String flavorName() { return FLAVORS[flavor()]; }
        @Override public void addAdditionalSaveData(CompoundTag tag) { super.addAdditionalSaveData(tag);tag.putInt("SlimeType",flavor()); }
        @Override public void readAdditionalSaveData(CompoundTag tag) { super.readAdditionalSaveData(tag);setFlavor(tag.getInt("SlimeType")); }
        @Override protected int getJumpDelay() { return random.nextInt(50)+50; }
        @Override protected void decreaseSquish() { targetSquish *= .95F; }
        @Override public boolean isWithinMeleeAttackRange(LivingEntity other) { double range=.25D*getSize();return distanceToSqr(other)<range*range; }
        @Override public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) { return level.getDifficulty()!=Difficulty.PEACEFUL; }
        @Override public SpawnGroupData finalizeSpawn(ServerLevelAccessor level,DifficultyInstance difficulty,MobSpawnType reason,SpawnGroupData group) {
            var result=super.finalizeSpawn(level,difficulty,reason,group);
            int exponent=random.nextInt(2);
            if(random.nextFloat()<.5F*difficulty.getSpecialMultiplier())exponent++;
            setSize(1<<exponent,true);
            return result;
        }
        @Override protected ParticleOptions getParticleType() {
            return new ItemParticleOption(ParticleTypes.ITEM,new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("moreplanets",flavorName()+"_jelly"))));
        }
        @Override protected ResourceKey<LootTable> getDefaultLootTable() {
            return isTiny()?ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("moreplanets","entities/jelly_slime/"+flavorName())):BuiltInLootTables.EMPTY;
        }
    }
}
