package dev.eotp.moreplanets;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.registries.DeferredRegister;
/** Exact More Planets BlockDropableOre quantity formula, using native loot contexts. */
public final class OriginalCrystalBonus extends LootItemConditionalFunction {
 public static final MapCodec<OriginalCrystalBonus> CODEC=RecordCodecBuilder.mapCodec(i -> commonFields(i).apply(i,OriginalCrystalBonus::new));
 private static final DeferredRegister<LootItemFunctionType<?>> TYPES=OriginalOreBonus.TYPES;
 private static final java.util.function.Supplier<LootItemFunctionType<OriginalCrystalBonus>> TYPE=TYPES.register("original_crystal_bonus",() -> new LootItemFunctionType<>(CODEC));
 public static void register() {}
 private OriginalCrystalBonus(List<LootItemCondition> conditions){super(conditions);}
 @Override public LootItemFunctionType<OriginalCrystalBonus> getType(){return TYPE.get();}
 @Override public Set<LootContextParam<?>> getReferencedContextParams(){return Set.of(LootContextParams.TOOL);}
 @Override protected ItemStack run(ItemStack stack,LootContext context){
  ItemStack tool=context.getParamOrNull(LootContextParams.TOOL);
  var fortune=context.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.FORTUNE);
  int level=tool==null?0:EnchantmentHelper.getItemEnchantmentLevel(fortune,tool);
  var random=context.getRandom();
  int multiplier=level>0?Math.max(0,random.nextInt(level+1)-1)+1:1;
  stack.setCount((1+random.nextInt(2))*multiplier);
  return stack;
 }
}
