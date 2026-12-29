package dev.eotp.core.compat.artifice;
import dev.eotp.core.EOTPCore;
import io.redspace.irons_artifice.data.*;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.*;
import io.redspace.irons_artifice.menu.GunContainer;
import io.redspace.irons_artifice.client.particle.ColorTransitionParticleOption;
import net.minecraft.core.component.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;
import java.util.*;
public final class WeaponAccessories {
 public static final Map<AccessoryKind,ComponentType<Boolean>> flags=new EnumMap<>(AccessoryKind.class);
 public static final Map<AccessoryKind,DeferredItem<AccessoryItem>> ITEMS=new EnumMap<>(AccessoryKind.class);
 private static final DeferredRegister<DataComponentType<?>> DATA=DeferredRegister.create(Registries.DATA_COMPONENT_TYPE,EOTPCore.MOD_ID);
 public static final DeferredHolder<DataComponentType<?>,DataComponentType<Integer>> POTION_SECONDS=DATA.register("potion_bullet_seconds",()->DataComponentType.<Integer>builder().persistent(com.mojang.serialization.Codec.intRange(0,16384)).networkSynchronized(net.minecraft.network.codec.ByteBufCodecs.VAR_INT).build());
 public static final ResourceKey<Enchantment> FULLY_MODIFIED=ResourceKey.create(Registries.ENCHANTMENT,EOTPCore.id("fully_modified"));
 public static void register(IEventBus bus){for(var kind:AccessoryKind.values()){flags.put(kind,new ComponentType<>(EOTPCore.id(kind.id()),()->false));ITEMS.put(kind,EOTPCore.ITEMS.register(kind.id(),()->new AccessoryItem(kind)));}DATA.register(bus);}
 public static boolean has(ShotProfile p,AccessoryKind k){return p.peek(flags.get(k));}
 public static void addTrail(ShotComponentMap map,int rgb){map.getOrCreate(ShotComponents.PARTICLE_TRAIL).add(ColorTransitionParticleOption.bulletTrail(rgb,rgb));}
 public static int capacity(int base,ItemStack stack){int add=0;for(ItemStack s:stack.getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).nonEmptyItems())if(s.getItem() instanceof AccessoryItem a){if(a.kind.singleShot())return 1;add+=a.kind.extraCapacity();}return Math.max(1,base+add);}
 public static int capacity(ItemStack stack){return stack.getItem() instanceof GunItem g?CapacityContext.with(stack,g::magazineCapacity):0;}
 public static int extraSlots(ItemStack stack){return Math.clamp(stack.getEnchantments().entrySet().stream().filter(e->e.getKey().is(FULLY_MODIFIED)).mapToInt(e->e.getIntValue()).max().orElse(0),0,10);}
 public static void normalize(ItemStack gun){if(!(gun.getItem() instanceof GunItem))return;int cap=capacity(gun);var m=GunItem.getMagazine(gun);if(m.count()>cap)GunItem.setMagazine(gun,m.with(cap));}
 private static final Map<net.minecraft.world.item.Item,Boolean> NATIVE_TRAILS=new IdentityHashMap<>();
 private static final Map<String,Integer> NATIVE_COLORS=loadColors();
 private static Map<String,Integer> loadColors(){try(var in=WeaponAccessories.class.getResourceAsStream("/assets/eotp_core/artifice_modifier_colors.json")){var json=com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(java.util.Objects.requireNonNull(in),java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();var colors=new HashMap<String,Integer>();json.entrySet().forEach(e->colors.put(e.getKey(),e.getValue().getAsInt()));return Map.copyOf(colors);}catch(java.io.IOException e){throw new IllegalStateException(e);}}
 private static void nativeTrail(ShotProfile profile,ItemStack stack){
  if(!(stack.getItem() instanceof io.redspace.irons_artifice.modifier.ModifierItem modifier))return;
  String id=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();Integer color=NATIVE_COLORS.get(id);if(color==null)return;
  boolean own;synchronized(NATIVE_TRAILS){own=NATIVE_TRAILS.computeIfAbsent(stack.getItem(),item->{var probe=new ShotComponentMap();modifier.getModifier().apply(probe);return probe.has(ShotComponents.PARTICLE_TRAIL);});}
  if(!own)addTrail(profile.components(),color);
 }
 public static ShotProfile finishCompose(ShotProfile profile){
  for(var s:profile.itemStack().getOrDefault(DataComponents.CONTAINER,ItemContainerContents.EMPTY).nonEmptyItems()){
   nativeTrail(profile,s);
   if(PotionBullet.is(s))PotionBullet.compose(profile,s);
   if(s.getItem() instanceof EnergyMagazineItem)addTrail(profile.components(),0x40ddff);
  }
  if(profile.peek(ArtificeContent.ECHO))addTrail(profile.components(),0xbc68ee);
  return profile;
 }
 public static void perBullet(io.redspace.irons_artifice.entity.Bullet bullet,int index){
  var p=bullet.getProfile();if(has(p,AccessoryKind.COLOUR_CANNON)){
   int[] colors={0xff3030,0xff9300,0xffed00,0x39dc42,0x28e5df,0x376fff,0xad40ef};
   var trail=new ParticleStack();trail.add(ColorTransitionParticleOption.bulletTrail(colors[index%7],colors[index%7]));
   for(var a:p.peek(ShotComponents.PARTICLE_TRAIL).getAccents())trail.addAccent(a);
   p.components().set(ShotComponents.PARTICLE_TRAIL,trail);
  }
 }
}
