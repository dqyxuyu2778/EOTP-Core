package dev.eotp.core.dimension.fauna;
import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.event.*;
import net.neoforged.neoforge.event.entity.*;
import net.neoforged.neoforge.event.entity.living.MobSplitEvent;
import net.neoforged.neoforge.registries.*;
public final class Fauna {
    static final ForkContent.RegistryGroup<EntityType<?>> TYPES=ForkContent.create(Registries.ENTITY_TYPE);
    static final ForkContent.RegistryGroup<SoundEvent> SOUNDS=ForkContent.create(Registries.SOUND_EVENT);
    public static final IntegerProperty FULLNESS=IntegerProperty.create("fullness",0,3);
    public static final DeferredBlock<SilkMothNestBlock> NEST=ForkContent.BLOCKS.register("betterend/silk_moth_nest",SilkMothNestBlock::new);
    public static final DeferredBlock<SilkMothHiveBlock> HIVE=ForkContent.BLOCKS.register("betterend/silk_moth_hive",SilkMothHiveBlock::new);
    static { ForkContent.ITEMS.registerSimpleBlockItem(NEST); ForkContent.ITEMS.registerSimpleBlockItem(HIVE); }
    public static final DeferredHolder<EntityType<?>,EntityType<DragonflyEntity>> DRAGONFLY=TYPES.register("betterend/dragonfly",()->EntityType.Builder.of(DragonflyEntity::new,MobCategory.AMBIENT).sized(0.6F,0.5F).build("betterend:betterend/dragonfly"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_DRAGONFLY=ForkContent.ITEMS.register("betterend/spawn_egg_dragonfly",()->new DeferredSpawnEggItem(DRAGONFLY,0x202ab0,0x73e1f9,new Item.Properties()));
    public static final DeferredHolder<EntityType<?>,EntityType<EndSlimeEntity>> END_SLIME=TYPES.register("betterend/end_slime",()->EntityType.Builder.of(EndSlimeEntity::new,MobCategory.MONSTER).sized(0.5F,0.5F).build("betterend:betterend/end_slime"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_END_SLIME=ForkContent.ITEMS.register("betterend/spawn_egg_end_slime",()->new DeferredSpawnEggItem(END_SLIME,0x1c1c1c,0x630b63,new Item.Properties()));
    public static final DeferredHolder<EntityType<?>,EntityType<EndFishEntity>> END_FISH=TYPES.register("betterend/end_fish",()->EntityType.Builder.of(EndFishEntity::new,MobCategory.WATER_AMBIENT).sized(0.5F,0.5F).build("betterend:betterend/end_fish"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_END_FISH=ForkContent.ITEMS.register("betterend/spawn_egg_end_fish",()->new DeferredSpawnEggItem(END_FISH,0x03324c,0x78ceff,new Item.Properties()));
    public static final DeferredItem<MobBucketItem> BUCKET_END_FISH=ForkContent.ITEMS.register("betterend/bucket_end_fish",()->new MobBucketItem(END_FISH.get(),Fluids.WATER,SoundEvents.BUCKET_EMPTY_FISH,new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<EntityType<?>,EntityType<ShadowWalkerEntity>> SHADOW_WALKER=TYPES.register("betterend/shadow_walker",()->EntityType.Builder.of(ShadowWalkerEntity::new,MobCategory.MONSTER).sized(0.6F,1.95F).build("betterend:betterend/shadow_walker"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_SHADOW_WALKER=ForkContent.ITEMS.register("betterend/spawn_egg_shadow_walker",()->new DeferredSpawnEggItem(SHADOW_WALKER,0x1e1e1e,0x050505,new Item.Properties()));
    public static final DeferredHolder<EntityType<?>,EntityType<CubozoaEntity>> CUBOZOA=TYPES.register("betterend/cubozoa",()->EntityType.Builder.of(CubozoaEntity::new,MobCategory.WATER_AMBIENT).sized(0.6F,1F).build("betterend:betterend/cubozoa"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_CUBOZOA=ForkContent.ITEMS.register("betterend/spawn_egg_cubozoa",()->new DeferredSpawnEggItem(CUBOZOA,0x974db5,0x5db0ee,new Item.Properties()));
    public static final DeferredItem<MobBucketItem> BUCKET_CUBOZOA=ForkContent.ITEMS.register("betterend/bucket_cubozoa",()->new MobBucketItem(CUBOZOA.get(),Fluids.WATER,SoundEvents.BUCKET_EMPTY_FISH,new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<EntityType<?>,EntityType<SilkMothEntity>> SILK_MOTH=TYPES.register("betterend/silk_moth",()->EntityType.Builder.of(SilkMothEntity::new,MobCategory.AMBIENT).sized(0.6F,0.6F).build("betterend:betterend/silk_moth"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_SILK_MOTH=ForkContent.ITEMS.register("betterend/spawn_egg_silk_moth",()->new DeferredSpawnEggItem(SILK_MOTH,0xc68acc,0xf2dcec,new Item.Properties()));
    public static final DeferredHolder<EntityType<?>,EntityType<EntityHydrogenJellyfish>> HYDROGEN_JELLYFISH=TYPES.register("betternether/hydrogen_jellyfish",()->EntityType.Builder.of(EntityHydrogenJellyfish::new,MobCategory.AMBIENT).sized(2F,5F).fireImmune().build("betternether:betternether/hydrogen_jellyfish"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_HYDROGEN_JELLYFISH=ForkContent.ITEMS.register("betternether/spawn_egg_hydrogen_jellyfish",()->new DeferredSpawnEggItem(HYDROGEN_JELLYFISH,0xfda418,0x581504,new Item.Properties()));
    public static final DeferredHolder<EntityType<?>,EntityType<EntityNaga>> NAGA=TYPES.register("betternether/naga",()->EntityType.Builder.of(EntityNaga::new,MobCategory.MONSTER).sized(0.625F,2.75F).fireImmune().build("betternether:betternether/naga"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_NAGA=ForkContent.ITEMS.register("betternether/spawn_egg_naga",()->new DeferredSpawnEggItem(NAGA,0x0c0c0c,0xd25a1a,new Item.Properties()));
    public static final DeferredHolder<EntityType<?>,EntityType<EntityNagaProjectile>> NAGA_PROJECTILE=TYPES.register("betternether/naga_projectile",()->EntityType.Builder.of(EntityNagaProjectile::new,MobCategory.MISC).sized(1F,1F).noSummon().build("betternether:betternether/naga_projectile"));
    public static final DeferredHolder<EntityType<?>,EntityType<EntityFlyingPig>> FLYING_PIG=TYPES.register("betternether/flying_pig",()->EntityType.Builder.of(EntityFlyingPig::new,MobCategory.AMBIENT).sized(1F,1.25F).fireImmune().build("betternether:betternether/flying_pig"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_FLYING_PIG=ForkContent.ITEMS.register("betternether/spawn_egg_flying_pig",()->new DeferredSpawnEggItem(FLYING_PIG,0xf18c5d,0xb03a2f,new Item.Properties()));
    public static final DeferredHolder<EntityType<?>,EntityType<EntityJungleSkeleton>> JUNGLE_SKELETON=TYPES.register("betternether/jungle_skeleton",()->EntityType.Builder.of(EntityJungleSkeleton::new,MobCategory.MONSTER).sized(0.6F,1.99F).fireImmune().build("betternether:betternether/jungle_skeleton"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_JUNGLE_SKELETON=ForkContent.ITEMS.register("betternether/spawn_egg_jungle_skeleton",()->new DeferredSpawnEggItem(JUNGLE_SKELETON,0x86a295,0x066f4f,new Item.Properties()));
    public static final DeferredHolder<EntityType<?>,EntityType<EntitySkull>> SKULL=TYPES.register("betternether/skull",()->EntityType.Builder.of(EntitySkull::new,MobCategory.MONSTER).sized(0.625F,0.625F).eyeHeight(0.3125F).fireImmune().build("betternether:betternether/skull"));
    static final DeferredItem<DeferredSpawnEggItem> EGG_SKULL=ForkContent.ITEMS.register("betternether/spawn_egg_skull",()->new DeferredSpawnEggItem(SKULL,0x181313,0xff1c12,new Item.Properties()));
    static final DeferredHolder<SoundEvent,SoundEvent> ENTITY_DRAGONFLY=SOUNDS.register("betterend/entity.dragonfly",()->SoundEvent.createVariableRangeEvent(ForkContent.id("betterend/entity.dragonfly")));
    static final DeferredHolder<SoundEvent,SoundEvent> ENTITY_SHADOW_WALKER=SOUNDS.register("betterend/entity.shadow_walker",()->SoundEvent.createVariableRangeEvent(ForkContent.id("betterend/entity.shadow_walker")));
    static final DeferredHolder<SoundEvent,SoundEvent> ENTITY_SHADOW_WALKER_DAMAGE=SOUNDS.register("betterend/entity.shadow_walker_damage",()->SoundEvent.createVariableRangeEvent(ForkContent.id("betterend/entity.shadow_walker_damage")));
    static final DeferredHolder<SoundEvent,SoundEvent> ENTITY_SHADOW_WALKER_DEATH=SOUNDS.register("betterend/entity.shadow_walker_death",()->SoundEvent.createVariableRangeEvent(ForkContent.id("betterend/entity.shadow_walker_death")));
    static final DeferredHolder<SoundEvent,SoundEvent> MOB_JELLYFISH=SOUNDS.register("betternether/mob.jellyfish",()->SoundEvent.createVariableRangeEvent(ForkContent.id("betternether/mob.jellyfish")));
    static final DeferredHolder<SoundEvent,SoundEvent> MOB_NAGA_IDLE=SOUNDS.register("betternether/mob.naga_idle",()->SoundEvent.createVariableRangeEvent(ForkContent.id("betternether/mob.naga_idle")));
    static final DeferredHolder<SoundEvent,SoundEvent> MOB_NAGA_ATTACK=SOUNDS.register("betternether/mob.naga_attack",()->SoundEvent.createVariableRangeEvent(ForkContent.id("betternether/mob.naga_attack")));
    static final DeferredHolder<SoundEvent,SoundEvent> MOB_SKULL_FLIGHT=SOUNDS.register("betternether/mob.skull_flight",()->SoundEvent.createVariableRangeEvent(ForkContent.id("betternether/mob.skull_flight")));
    static boolean bit(byte value,int index){return (value & (1<<index))!=0;}
    static byte bit(byte value,int index,boolean set){return (byte)(set ? value|(1<<index) : value&~(1<<index));}
    static ResourceKey<Biome> biome(String name){return ResourceKey.create(Registries.BIOME,ForkContent.id("betterend/"+name));}
    static Item item(String id){return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));}
    static void setWithUpdate(LevelAccessor world,BlockPos pos,BlockState state){world.setBlock(pos,state,3);}
    static void setWithUpdate(LevelAccessor world,BlockPos pos,Block block){setWithUpdate(world,pos,block.defaultBlockState());}
    private static <T extends Mob> void spawn(RegisterSpawnPlacementsEvent e, EntityType<T> type,SpawnPlacementType placement, Types map,int count,int range,SpawnPlacements.SpawnPredicate<T> rule){
        e.register(type,placement,map,(t,w,reason,pos,random)->rule.test(t,w,reason,pos,random) &&
            w.getLevel().getEntities(type,new AABB(pos).inflate(range),m->m.isAlive()).size()<count,RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
    private static boolean floorNearby(ServerLevelAccessor w,BlockPos p, int max, boolean lavaAllowed){
        for(int i=1;i<=max+1;i++){
            var below=p.below(i);
            if(w.getFluidState(below).is(FluidTags.LAVA))return lavaAllowed;
            if(!w.isEmptyBlock(below))return true;
        }
        return false;
    }
    static void placements(RegisterSpawnPlacementsEvent e){
        var ground=SpawnPlacementTypes.ON_GROUND;var air=SpawnPlacementTypes.NO_RESTRICTIONS;var water=SpawnPlacementTypes.IN_WATER;
        var motion=Types.MOTION_BLOCKING;var open=Types.MOTION_BLOCKING_NO_LEAVES;
        spawn(e,DRAGONFLY.get(),air,motion,4,32,(t,w,s,p,r)->floorNearby(w,p,2,true));
        spawn(e,SILK_MOTH.get(),air,motion,4,32,(t,w,s,p,r)->floorNearby(w,p,2,true));
        spawn(e,END_SLIME.get(),ground,open,6,32,(t,w,s,p,r)->w.getDifficulty()!=Difficulty.PEACEFUL && EndSlimeEntity.canSpawn(t,w,s,p,r));
        spawn(e,SHADOW_WALKER.get(),ground,motion,8,64,Monster::checkMonsterSpawnRules);
        spawn(e,END_FISH.get(),water,open,16,16,(t,w,s,p,r)->w.getFluidState(p).is(FluidTags.WATER));
        spawn(e,CUBOZOA.get(),water,open,16,16,(t,w,s,p,r)->w.getFluidState(p).is(FluidTags.WATER));
        spawn(e,HYDROGEN_JELLYFISH.get(),air,motion,24,64,(t,w,s,p,r)->p.getY()<w.getLevel().getLogicalHeight()+w.getMinBuildHeight());
        spawn(e,NAGA.get(),ground,open,32,64,(t,w,s,p,r)->w.getDifficulty()!=Difficulty.PEACEFUL && w.getMaxLocalRawBrightness(p)<=8);
        spawn(e,FLYING_PIG.get(),air,motion,16,64,(t,w,s,p,r)->p.getY()<w.getLevel().getLogicalHeight()+w.getMinBuildHeight() && floorNearby(w,p,7,false));
        spawn(e,JUNGLE_SKELETON.get(),ground,open,16,64,(t,w,s,p,r)->w.getDifficulty()!=Difficulty.PEACEFUL);
        spawn(e,SKULL.get(),air,motion,16,64,Monster::checkMonsterSpawnRules);
    }
    public static void register(IEventBus bus){
        TYPES.register(bus);SOUNDS.register(bus);
        bus.addListener(Fauna::placements);
        bus.addListener((EntityAttributeCreationEvent e)->{
        e.put(DRAGONFLY.get(),DragonflyEntity.createMobAttributes().build());
        e.put(END_SLIME.get(),EndSlimeEntity.createMobAttributes().build());
        e.put(END_FISH.get(),EndFishEntity.createMobAttributes().build());
        e.put(SHADOW_WALKER.get(),ShadowWalkerEntity.createMobAttributes().build());
        e.put(CUBOZOA.get(),CubozoaEntity.createMobAttributes().build());
        e.put(SILK_MOTH.get(),SilkMothEntity.createMobAttributes().build());
        e.put(HYDROGEN_JELLYFISH.get(),EntityHydrogenJellyfish.createMobAttributes().build());
        e.put(NAGA.get(),EntityNaga.createMobAttributes().build());
        e.put(NAGA_PROJECTILE.get(),EntityNagaProjectile.createMobAttributes().build());
        e.put(FLYING_PIG.get(),EntityFlyingPig.createMobAttributes().build());
        e.put(JUNGLE_SKELETON.get(),EntityJungleSkeleton.createMonsterAttributes().build());
        e.put(SKULL.get(),EntitySkull.createMobAttributes().build());
        });
        bus.addListener((BuildCreativeModeTabContentsEvent e)->{
            if(e.getTabKey()!=CreativeModeTabs.SPAWN_EGGS)return;
            e.accept(EGG_DRAGONFLY.get());
            e.accept(EGG_END_SLIME.get());
            e.accept(EGG_END_FISH.get());
            e.accept(EGG_SHADOW_WALKER.get());
            e.accept(EGG_CUBOZOA.get());
            e.accept(EGG_SILK_MOTH.get());
            e.accept(EGG_HYDROGEN_JELLYFISH.get());
            e.accept(EGG_NAGA.get());
            e.accept(EGG_FLYING_PIG.get());
            e.accept(EGG_JUNGLE_SKELETON.get());
            e.accept(EGG_SKULL.get());
        });
        NeoForge.EVENT_BUS.addListener((MobSplitEvent e)->{
            if(e.getParent() instanceof EndSlimeEntity parent)
                for(var child:e.getChildren())if(child instanceof EndSlimeEntity slime)slime.setSlimeType(parent.getSlimeType());
        });
    }
}
