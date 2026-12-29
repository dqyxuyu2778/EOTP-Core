package dev.eotp.core.compat.aurora;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The center is mandatory. Pedestal order does not matter, but a single pedestal may never pay twice. */
public record SourceEnchantingRecipe(Dose center, List<Dose> pedestals, int duration, Dose result)
        implements Recipe<SourceEnchantingRecipe.Input> {
    public static final String ID = "source_enchanting";
    public static final int CAPACITY = 10_000;
    public static final ResourceLocation ORDINARY = ResourceLocation.fromNamespaceAndPath("ars_nouveau","source");

    public record Dose(ResourceLocation id, int amount) {
        public static final MapCodec<Dose> FIELDS = RecordCodecBuilder.mapCodec(b -> b.group(
                ResourceLocation.CODEC.validate(id -> ORDINARY.equals(id) || SpecialSource.byId(id)!=null
                    ? DataResult.success(id) : DataResult.error(() -> "Unknown source " + id)).fieldOf("id").forGetter(Dose::id),
                Codec.intRange(1,CAPACITY).fieldOf("amount").forGetter(Dose::amount)
        ).apply(b,Dose::new));
        public Dose {
            if (amount < 1 || amount > CAPACITY || (!ORDINARY.equals(id) && SpecialSource.byId(id)==null))
                throw new IllegalArgumentException("Invalid source dose: " + id + " x " + amount);
        }
        public SpecialSource special() { return SpecialSource.byId(id); }
        boolean pays(Dose required) { return id.equals(required.id) && amount >= required.amount; }

        public static Dose of(SpecialSource type, int amount) {
            return amount == 0 ? null : new Dose(type == null ? ORDINARY : type.id,amount);
        }
    }
    public record Input(Dose center, List<Dose> pedestals) implements RecipeInput {
        public int size() { return 0; }
        public ItemStack getItem(int index) { throw new IndexOutOfBoundsException(index); }
        public boolean isEmpty() { return center==null || pedestals.isEmpty(); }
    }
    public SourceEnchantingRecipe {
        Objects.requireNonNull(center);
        Objects.requireNonNull(result);
        pedestals = List.copyOf(pedestals);
        if (pedestals.isEmpty() || pedestals.size()>8 || duration<1)
            throw new IllegalArgumentException("Expected 1–8 pedestals and positive duration");
    }

    /** For each cost use the smallest adequate vessel so a large duplicate stays available. */
    int[] assign(Input available) {
        if (available.center == null || !available.center.pays(center) || available.pedestals.size()!=pedestals.size()) return null;
        int n=pedestals.size(), used=0;
        int[] indices=new int[n];
        for (int i=0; i<n; i++) {
            int best=-1;
            for (int j=0; j<n; j++) {
                var src=available.pedestals.get(j);
                if ((used & (1<<j))==0 && src!=null && src.pays(pedestals.get(i)) &&
                        (best<0 || src.amount < available.pedestals.get(best).amount)) best=j;
            }
            if (best<0) return null;
            used |= 1<<best;
            indices[i]=best;
        }
        return indices;
    }
    public boolean matches(Input in, Level level) { return assign(in)!=null; }

    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE,EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER,EOTPCore.MOD_ID);
    public static final Supplier<RecipeType<SourceEnchantingRecipe>> TYPE = TYPES.register(ID, () -> new RecipeType<SourceEnchantingRecipe>() {});
    static final MapCodec<SourceEnchantingRecipe> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            Dose.FIELDS.codec().fieldOf("center").forGetter(SourceEnchantingRecipe::center),
            Dose.FIELDS.codec().listOf(1,8).fieldOf("pedestals").forGetter(SourceEnchantingRecipe::pedestals),
            Codec.intRange(1,Integer.MAX_VALUE).fieldOf("duration").forGetter(SourceEnchantingRecipe::duration),
            Dose.FIELDS.codec().fieldOf("result").forGetter(SourceEnchantingRecipe::result)
    ).apply(b,SourceEnchantingRecipe::new));
    private static final Supplier<RecipeSerializer<SourceEnchantingRecipe>> SERIALIZER =
            SERIALIZERS.register(ID, () -> new RecipeSerializer<SourceEnchantingRecipe>() {
                @Override public MapCodec<SourceEnchantingRecipe> codec() { return CODEC; }
                @Override public StreamCodec<RegistryFriendlyByteBuf,SourceEnchantingRecipe> streamCodec() {
                    return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());
                }
            });
    static void register(IEventBus bus) { TYPES.register(bus); SERIALIZERS.register(bus); }
    public ItemStack getResultItem(HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    public ItemStack assemble(Input input, HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    public boolean canCraftInDimensions(int w, int h) { return false; }
    public boolean isSpecial() { return true; }
    public RecipeType<?> getType() { return TYPE.get(); }
    public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
