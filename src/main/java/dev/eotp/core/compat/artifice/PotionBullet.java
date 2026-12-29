package dev.eotp.core.compat.artifice;
import appeng.api.stacks.AEKey;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.inventory.AbstractContainerMenu;
import appeng.api.config.*;
import appeng.api.networking.IGrid;
import appeng.api.networking.security.IActionSource;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.gun.ShotProfile;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.effect.MobEffectInstance;
import java.util.*;
public final class PotionBullet {
 public static final int CAPACITY=16384, HIT_TICKS=100;
 public static final ComponentType<List<MobEffectInstance>> EFFECTS=new ComponentType<>(dev.eotp.core.EOTPCore.id("potion_bullet_payload"),List::of);
 public static boolean is(ItemStack s){return s.getItem() instanceof AccessoryItem a&&a.kind==AccessoryKind.POTION_BULLET;}
 public static int seconds(ItemStack s){return Math.clamp(s.getOrDefault(WeaponAccessories.POTION_SECONDS,0),0,CAPACITY);}
 public static boolean full(ItemStack s){return seconds(s)==CAPACITY;}
 public static List<MobEffectInstance> effects(ItemStack s){return s.getOrDefault(DataComponents.POTION_CONTENTS,PotionContents.EMPTY).customEffects();}
 public static void tooltip(ItemStack s,List<Component> out){out.add(Component.translatable("tooltip.eotp_core.potion_fill",seconds(s),CAPACITY));for(var e:effects(s))out.add(Component.translatable("potion.withAmplifier",e.getEffect().value().getDisplayName(),Component.literal(Integer.toString(e.getAmplifier()+1))));}
 public static boolean fill(AbstractContainerMenu menu,AEKey key,IGrid grid,IActionSource source,Holder<MobEffect> effect,int amplifier){
  ItemStack carried=menu.getCarried();if(!is(carried)||carried.getCount()!=1||full(carried)||effect.value().isInstantenous())return false;
  var existing=effects(carried);if(!existing.isEmpty()&&(!existing.getFirst().getEffect().equals(effect)||existing.getFirst().getAmplifier()!=amplifier))return false;
  var storage=grid.getStorageService().getInventory();var power=grid.getEnergyService();
  long amount=Math.min(CAPACITY-seconds(carried),storage.extract(key,CAPACITY-seconds(carried),Actionable.SIMULATE,source));
  double perSecond=1D/Math.max(1,key.getAmountPerOperation());
  amount=Math.min(amount,(long)Math.floor((power.extractAEPower(amount*perSecond,Actionable.SIMULATE,PowerMultiplier.CONFIG)+1e-7)/perSecond));
  if(amount<=0)return false;
  long taken=storage.extract(key,amount,Actionable.MODULATE,source);if(taken<=0)return false;
  double paid=power.extractAEPower(taken*perSecond,Actionable.MODULATE,PowerMultiplier.CONFIG);
  if(paid+1e-7<taken*perSecond){storage.insert(key,taken,Actionable.MODULATE,source);return false;}
  carried.set(WeaponAccessories.POTION_SECONDS,seconds(carried)+(int)taken);
  carried.set(DataComponents.POTION_CONTENTS,new PotionContents(Optional.empty(),Optional.empty(),List.of(new MobEffectInstance(effect,HIT_TICKS,amplifier))));
  menu.broadcastChanges();return true;
 }
 public static void compose(ShotProfile profile,ItemStack accessory){if(!full(accessory))return;var all=new ArrayList<>(profile.peek(EFFECTS));for(var e:effects(accessory))all.add(new MobEffectInstance(e));profile.components().set(EFFECTS,List.copyOf(all));for(var e:effects(accessory))WeaponAccessories.addTrail(profile.components(),e.getEffect().value().getColor());}
}
