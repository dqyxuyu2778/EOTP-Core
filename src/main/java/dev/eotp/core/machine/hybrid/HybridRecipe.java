package dev.eotp.core.machine.hybrid;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import java.util.*;
import java.util.function.BiPredicate;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.DeferredRegister;

/** One catalyst in the central core and one physical station per entry, in any order. */
public record HybridRecipe(Ingredient catalyst, List<Ingredient> items, List<FluidStack> fluids,
                           List<HybridCost> costs, Optional<ItemStack> output, Optional<FluidStack> fluidOutput,
                           int instability) implements Recipe<HybridRecipe.Input> {
    public static final String ID = "hybrid_infusion";
    public static final int CAPACITY = 16_000;
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EOTPCore.MOD_ID);
    public static final Supplier<RecipeType<HybridRecipe>> TYPE = TYPES.register(ID, () -> new RecipeType<HybridRecipe>() {});
    public static final MapCodec<HybridRecipe> CODEC = RecordCodecBuilder.<HybridRecipe>mapCodec(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("catalyst").forGetter(HybridRecipe::catalyst),
            Ingredient.CODEC_NONEMPTY.listOf(0,12).optionalFieldOf("items",List.of()).forGetter(HybridRecipe::items),
            FluidStack.CODEC.listOf(0,12).optionalFieldOf("fluids",List.of()).forGetter(HybridRecipe::fluids),
            HybridCost.CODEC.listOf(0,64).optionalFieldOf("costs",List.of()).forGetter(HybridRecipe::costs),
            ItemStack.STRICT_CODEC.optionalFieldOf("result").forGetter(HybridRecipe::output),
            FluidStack.CODEC.optionalFieldOf("fluid_result").forGetter(HybridRecipe::fluidOutput),
            Codec.intRange(0,100).optionalFieldOf("instability",0).forGetter(HybridRecipe::instability)
    ).apply(i,HybridRecipe::new)).validate(HybridRecipe::check);

    private static final Supplier<RecipeSerializer<HybridRecipe>> SERIALIZER =
            SERIALIZERS.register(ID, () -> new RecipeSerializer<HybridRecipe>() {
                public MapCodec<HybridRecipe> codec() { return CODEC; }
                public StreamCodec<RegistryFriendlyByteBuf,HybridRecipe> streamCodec() {
                    return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());
                }
            });

    static void register(IEventBus bus) { TYPES.register(bus); SERIALIZERS.register(bus); }

    private DataResult<HybridRecipe> check() {
        if (output.isEmpty() && fluidOutput.isEmpty()) return DataResult.error(() -> "Hybrid infusion needs an output");
        if (items.size()+fluids.size() > 12) return DataResult.error(() -> "At most 12 outer pedestals");
        if (fluids.stream().anyMatch(s -> s.isEmpty() || s.getAmount() > CAPACITY)
                || fluidOutput.filter(s -> s.isEmpty() || s.getAmount() > CAPACITY).isPresent())
            return DataResult.error(() -> "Each fluid stack must fit its pedestal");
        Set<String> seen = new HashSet<>();
        for (var cost : costs) {
            if (!seen.add(cost.kind()+"/"+cost.id())) return DataResult.error(() -> "Duplicate resource " + cost.kind() + " " + cost.id());
        }
        return DataResult.success(this);
    }

    public record Input(ItemStack catalyst, List<ItemStack> items, List<FluidStack> fluids) implements RecipeInput {
        public ItemStack getItem(int index) { return index == 0 ? catalyst : items.get(index-1); }
        public int size() { return 1 + items.size(); }
    }

    /** Maps each occupied fluid pedestal to the amount it must lose on completion. */
    public int[] plan(Input input) {
        if (!catalyst.test(input.catalyst()) || items.size()!=input.items().size() || fluids.size()!=input.fluids().size()) return null;
        if (assign(items,input.items(),Ingredient::test)==null) return null;
        int[] needs = assign(fluids,input.fluids(),(required,available) ->
                available.getAmount() >= required.getAmount() && FluidStack.isSameFluidSameComponents(available,required));
        if (needs == null) return null;
        for (int i = 0; i < needs.length; i++) needs[i] = fluids.get(needs[i]).getAmount();
        return needs;
    }

    // A tag can overlap a specific ingredient; a large tank can satisfy more than one
    // volume requirement. Rematch earlier assignments instead of greedily stealing a slot.
    static <A,B> int[] assign(List<A> needs,List<B> inputs,BiPredicate<A,B> accepts) {
        if (needs.size()!=inputs.size()) return null;
        int[] matched = new int[needs.size()];
        Arrays.fill(matched,-1);
        for (int i=0;i<needs.size();i++) {
            if (!augment(i,needs,inputs,accepts,matched,new boolean[matched.length])) return null;
        }
        return matched;
    }

    private static <A,B> boolean augment(int i,List<A> needs,List<B> inputs,BiPredicate<A,B> accepts,int[] matched,boolean[] used) {
        for (int j=0;j<inputs.size();j++) {
            if (used[j] || !accepts.test(needs.get(i),inputs.get(j))) continue;
            used[j] = true;
            if (matched[j]<0 || augment(matched[j],needs,inputs,accepts,matched,used)) {
                matched[j]=i;
                return true;
            }
        }
        return false;
    }

    @Override public boolean matches(Input input, Level level) { return plan(input)!=null; }
    @Override public ItemStack assemble(Input input, HolderLookup.Provider lookup) { return getResultItem(lookup).copy(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider lookup) { return output.orElse(ItemStack.EMPTY); }
    @Override public boolean canCraftInDimensions(int width,int height) { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeType<?> getType() { return TYPE.get(); }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
