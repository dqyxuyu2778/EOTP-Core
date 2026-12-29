package dev.eotp.moreplanets;
import net.minecraft.core.registries.Registries;import net.minecraft.world.entity.*;import net.minecraft.world.entity.vehicle.MinecartChest;import net.minecraft.world.item.*;import net.minecraft.world.level.*;import net.minecraft.world.damagesource.DamageSource;import net.neoforged.bus.api.IEventBus;import net.neoforged.neoforge.registries.DeferredRegister;
/** Native minecart chest inventory/loot; original planetary display block is also the chest drop. */
public final class SpaceChestMinecart extends MinecartChest {
 private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(Registries.ENTITY_TYPE,"moreplanets");public static final java.util.function.Supplier<EntityType<SpaceChestMinecart>> TYPE=TYPES.register("space_minecart_chest",()->EntityType.Builder.<SpaceChestMinecart>of(SpaceChestMinecart::new,MobCategory.MISC).sized(.98F,.7F).clientTrackingRange(8).build("moreplanets:space_minecart_chest"));
 public SpaceChestMinecart(EntityType<? extends SpaceChestMinecart> type,Level l){super(type,l);}public SpaceChestMinecart(Level l,double x,double y,double z){this(TYPE.get(),l);setPos(x,y,z);}
 public static void register(IEventBus bus){TYPES.register(bus);}
 @Override protected Item getDropItem(){return Items.MINECART;}
 @Override public void destroy(DamageSource source){super.destroy(source);if(level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS))spawnAtLocation(getDisplayBlockState().getBlock());}
}
