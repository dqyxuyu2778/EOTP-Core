package dev.eotp.moreplanets;

import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.registries.*;

/** First fauna/resource batch, adapted from the pinned MIT More Planets sources. */
public final class ExpansionContent {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, MorePlanets.MOD_ID);
    public static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, MorePlanets.MOD_ID);
    public static final DeferredHolder<net.minecraft.sounds.SoundEvent, net.minecraft.sounds.SoundEvent> INFECTED_ATTACK = SOUNDS.register("infected_mob_attack", () -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("moreplanets","infected_mob_attack")));
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MorePlanets.MOD_ID);
    public static final DeferredHolder<MobEffect, InfectionEffect> PURLONITE = EFFECTS.register("infected_purlonite", () -> new InfectionEffect(false));
    public static final DeferredHolder<MobEffect, InfectionEffect> SPORE = EFFECTS.register("infected_spore", () -> new InfectionEffect(true));
    public static final DeferredHolder<EntityType<?>, EntityType<PlanetMobs.ZeliusZombie>> ZOMBIE = mob("zelius_zombie", PlanetMobs.ZeliusZombie::new, .6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<PlanetMobs.ZeliusSkeleton>> SKELETON = mob("zelius_skeleton", PlanetMobs.ZeliusSkeleton::new, .6F, 1.99F);
    public static final DeferredHolder<EntityType<?>, EntityType<PlanetMobs.ZeliusCreeper>> CREEPER = mob("zelius_creeper", PlanetMobs.ZeliusCreeper::new, .6F, 1.7F);
    public static final DeferredHolder<EntityType<?>, EntityType<PlanetMobs.CheeseSlime>> SLIME = mob("cheese_slime", PlanetMobs.CheeseSlime::new, .52F, .52F);
    public static final DeferredHolder<EntityType<?>, EntityType<PlanetMobs.InfectedSpider>> SPIDER = mob("infected_cave_spider", PlanetMobs.InfectedSpider::new, .9F, .6F);
    public static final DeferredHolder<EntityType<?>, EntityType<PurloniteArrow>> ARROW_ENTITY = ENTITIES.register("infected_purlonite_arrow", () -> EntityType.Builder.<PurloniteArrow>of(PurloniteArrow::new, MobCategory.MISC).sized(.5F,.5F).clientTrackingRange(4).updateInterval(20).build("moreplanets:infected_purlonite_arrow"));
    public static final DeferredItem<Item> SHARD = MorePlanets.ITEMS.registerSimpleItem("infected_purlonite_shard");
    public static final DeferredItem<Item> SLIMEBALL = MorePlanets.ITEMS.registerSimpleItem("cheese_slimeball");
    public static final DeferredItem<Item> CURD = MorePlanets.ITEMS.register("cheese_milk_curd", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(.35F).build())) {
        @Override public int getUseDuration(ItemStack stack, LivingEntity entity) { return 8; }
    });
    public static final DeferredItem<Item> COMPRESSED_ILLENIUM = MorePlanets.ITEMS.registerSimpleItem("compressed_illenium");
    public static final DeferredItem<Item> COMPRESSED_DIREMSIUM = MorePlanets.ITEMS.registerSimpleItem("compressed_diremsium");
    public static final Tier ILLENIUM = new PlanetTier(1432, 8.5F, 4.5F, "compressed_illenium");
    public static final Tier DIREMSIUM = new PlanetTier(1532, 9F, 5F, "compressed_diremsium");
    public static final DeferredItem<ArrowItem> ARROW = MorePlanets.ITEMS.register("infected_purlonite_arrow", () -> new ArrowItem(new Item.Properties()) {
        @Override public net.minecraft.world.entity.projectile.AbstractArrow createArrow(net.minecraft.world.level.Level level, ItemStack stack, LivingEntity shooter, ItemStack weapon) { return new PurloniteArrow(level, shooter, stack, weapon); }
        @Override public net.minecraft.world.entity.projectile.Projectile asProjectile(net.minecraft.world.level.Level level, net.minecraft.core.Position pos, ItemStack stack, net.minecraft.core.Direction direction) { return new PurloniteArrow(level, pos, stack); }
    });
    public static final DeferredItem<BowItem> SPACE_BOW = MorePlanets.ITEMS.register("space_bow", () -> new BowItem(new Item.Properties().durability(511)) {
        @Override public int getEnchantmentValue() { return 4; }
        @Override public boolean isValidRepairItem(ItemStack bow, ItemStack material) { return material.is(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("stellaris", "desh_ingot"))); }
    });
    public static final DeferredBlock<SlimeBlock> SLIME_BLOCK = MorePlanets.BLOCKS.register("cheese_slime_block", () -> new SlimeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SLIME_BLOCK)) {
        @Override public boolean isStickyBlock(net.minecraft.world.level.block.state.BlockState state) { return true; }
        @Override public boolean canStickTo(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.block.state.BlockState other) { return !other.is(Blocks.HONEY_BLOCK); }
    });
    static {
        MorePlanets.ITEMS.registerSimpleBlockItem(SLIME_BLOCK);
        tools("illenium", ILLENIUM); tools("diremsium", DIREMSIUM);
        egg("zelius_zombie", ZOMBIE, 0x5A427F, 0xAA7BE8);
        egg("zelius_skeleton", SKELETON, 0xAD9CBB, 0xAA7BE8);
        egg("zelius_creeper", CREEPER, 0x635072, 0xAA7BE8);
        egg("cheese_slime", SLIME, 0xF5C94E, 0xB6871E);
        egg("infected_cave_spider", SPIDER, 0x783607, 0x00cc00);
    }
    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String id, EntityType.EntityFactory<T> factory, float width, float height) {
        return ENTITIES.register(id, () -> EntityType.Builder.of(factory, MobCategory.MONSTER).sized(width,height).clientTrackingRange(8).build("moreplanets:" + id));
    }
    private static void egg(String name, java.util.function.Supplier<? extends EntityType<? extends Mob>> type, int base, int spots) {
        MorePlanets.ITEMS.register(name + "_spawn_egg", () -> new DeferredSpawnEggItem(type, base, spots, new Item.Properties()));
    }
    private static void tools(String name, Tier tier) {
        MorePlanets.ITEMS.register(name+"_sword", () -> new SwordItem(tier,new Item.Properties().attributes(SwordItem.createAttributes(tier,3,-2.4F))));
        MorePlanets.ITEMS.register(name+"_pickaxe", () -> new PickaxeItem(tier,new Item.Properties().attributes(PickaxeItem.createAttributes(tier,1,-2.8F))));
        MorePlanets.ITEMS.register(name+"_shovel", () -> new ShovelItem(tier,new Item.Properties().attributes(ShovelItem.createAttributes(tier,1.5F,-3F))));
        MorePlanets.ITEMS.register(name+"_axe", () -> new AxeItem(tier,new Item.Properties().attributes(AxeItem.createAttributes(tier,0,-3F))));
        MorePlanets.ITEMS.register(name+"_hoe", () -> new HoeItem(tier,new Item.Properties().attributes(HoeItem.createAttributes(tier,-tier.getAttackDamageBonus(),0))));
    }
    public static void register(IEventBus bus) { ENTITIES.register(bus); EFFECTS.register(bus); SOUNDS.register(bus); bus.addListener(ExpansionContent::setup); bus.addListener(ExpansionContent::attributes); bus.addListener(ExpansionContent::spawns); NeoForge.EVENT_BUS.addListener(ExpansionContent::explosion); }
    private static void setup(net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent event) { event.enqueueWork(() -> DispenserBlock.registerProjectileBehavior(ARROW.get())); }
    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(ZOMBIE.get(), Zombie.createAttributes().add(Attributes.MAX_HEALTH,25).add(Attributes.ATTACK_DAMAGE,5).build());
        event.put(SKELETON.get(), AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH,25).build());
        event.put(CREEPER.get(), Creeper.createAttributes().add(Attributes.MAX_HEALTH,25).build());
        event.put(SLIME.get(), Mob.createMobAttributes().add(Attributes.ATTACK_DAMAGE).build());
        event.put(SPIDER.get(), Spider.createAttributes().add(Attributes.MAX_HEALTH,12).build());
    }
    private static void spawns(RegisterSpawnPlacementsEvent event) {
        var op=RegisterSpawnPlacementsEvent.Operation.REPLACE;
        event.register(ZOMBIE.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Monster::checkMonsterSpawnRules,op);
        event.register(SKELETON.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Monster::checkMonsterSpawnRules,op);
        event.register(CREEPER.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Monster::checkMonsterSpawnRules,op);
        event.register(SLIME.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(type,level,reason,pos,random)->level.getDifficulty()!=Difficulty.PEACEFUL&&Mob.checkMobSpawnRules(type,level,reason,pos,random),op);
        event.register(SPIDER.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,(type,level,reason,pos,random)->(MobSpawnType.isSpawner(reason)||!level.canSeeSky(pos))&&Monster.checkMonsterSpawnRules(type,level,reason,pos,random),op);
    }
    private static void explosion(ExplosionEvent.Detonate event) {
        if (!event.getLevel().isClientSide && event.getExplosion().getDirectSourceEntity() instanceof PlanetMobs.ZeliusCreeper creeper) {
            float radius = event.getExplosion().radius();
            for (LivingEntity target : event.getLevel().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(creeper.position(),creeper.position()).inflate(radius)))
                target.addEffect(new MobEffectInstance(PURLONITE,creeper.isPowered()?240:120,1));
        }
    }
    private record PlanetTier(int getUses, float getSpeed, float getAttackDamageBonus, String repair) implements Tier {
        public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_DIAMOND_TOOL; }
        public int getEnchantmentValue() { return 10; }
        public Ingredient getRepairIngredient() { return Ingredient.of(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(MorePlanets.MOD_ID,repair))); }
    }
}
