package dev.eotp.core.machine.infuser;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import java.lang.ref.WeakReference;
import java.util.Collection;
import java.util.List;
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
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Datapack-backed recipes. A conversion yields fluid, never a dummy item or a chemical registration. */
public final class InfusionRecipes {
    public static final String INFUSING = "metallurgic_infusing", CONVERTING = "infusion_conversion";
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EOTPCore.MOD_ID);
    public static final Supplier<RecipeType<Infusing>> INFUSE = TYPES.register(INFUSING, () -> RecipeType.simple(EOTPCore.id(INFUSING)));
    public static final Supplier<RecipeType<Conversion>> CONVERT = TYPES.register(CONVERTING, () -> RecipeType.simple(EOTPCore.id(CONVERTING)));

    static final MapCodec<Infusing> INFUSING_CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            SizedIngredient.FLAT_CODEC.fieldOf("input").forGetter(Infusing::input),
            SizedFluidIngredient.FLAT_CODEC.fieldOf("fluid").forGetter(Infusing::fluid),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(Infusing::output),
            Codec.intRange(1, 1_000_000).optionalFieldOf("duration", 200).forGetter(Infusing::duration),
            Codec.intRange(1, InfuserLogic.CAPACITY_FE).optionalFieldOf("energy_per_tick", 20).forGetter(Infusing::power)
    ).apply(b, Infusing::new));
    static final MapCodec<Conversion> CONVERSION_CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            SizedIngredient.FLAT_CODEC.fieldOf("input").forGetter(Conversion::input),
            FluidStack.CODEC.fieldOf("result").forGetter(Conversion::output)
    ).apply(b, Conversion::new));
    private static final Supplier<RecipeSerializer<Infusing>> INFUSE_SERIALIZER = serializer(INFUSING, INFUSING_CODEC);
    private static final Supplier<RecipeSerializer<Conversion>> CONVERT_SERIALIZER = serializer(CONVERTING, CONVERSION_CODEC);

    private static <R extends Recipe<?>> Supplier<RecipeSerializer<R>> serializer(String id, MapCodec<R> codec) {
        return SERIALIZERS.register(id, () -> codecSerializer(codec));
    }
    static <R extends Recipe<?>> RecipeSerializer<R> codecSerializer(MapCodec<R> codec) {
        return new RecipeSerializer<R>() {
            private final StreamCodec<RegistryFriendlyByteBuf, R> stream = ByteBufCodecs.fromCodecWithRegistries(codec.codec());
            @Override public MapCodec<R> codec() { return codec; }
            @Override public StreamCodec<RegistryFriendlyByteBuf, R> streamCodec() { return stream; }
        };
    }

    static void register(IEventBus bus) { TYPES.register(bus); SERIALIZERS.register(bus); }

    public record Input(ItemStack stack, FluidStack fluid) implements RecipeInput {
        @Override public int size() { return 1; }
        @Override public ItemStack getItem(int slot) {
            if (slot != 0) throw new IndexOutOfBoundsException(slot);
            return stack;
        }
    }

    public record Infusing(SizedIngredient input, SizedFluidIngredient fluid, ItemStack output, int duration, int power)
            implements Recipe<Input> {
        public Infusing {
            if (fluid.amount() < 1 || fluid.amount() > InfuserLogic.TANK_MB || input.count() < 1 || input.count() > 64
                    || output.isEmpty() || output.getCount() > output.getMaxStackSize() || duration < 1 || power < 1)
                throw new IllegalArgumentException("Infusion must fit a single batch");
        }
        @Override public boolean matches(Input in, Level level) { return input.test(in.stack) && fluid.test(in.fluid); }
        @Override public ItemStack getResultItem(HolderLookup.Provider access) { return output.copy(); }
        @Override public ItemStack assemble(Input in, HolderLookup.Provider access) { return output.copy(); }
        @Override public boolean canCraftInDimensions(int w, int h) { return false; }
        @Override public boolean isSpecial() { return true; }
        @Override public RecipeType<?> getType() { return INFUSE.get(); }
        @Override public RecipeSerializer<?> getSerializer() { return INFUSE_SERIALIZER.get(); }
    }

    public record Conversion(SizedIngredient input, FluidStack output) implements Recipe<SingleRecipeInput> {
        public Conversion {
            if (input.count() < 1 || input.count() > 64 || output.isEmpty() || output.getAmount() > InfuserLogic.TANK_MB)
                throw new IllegalArgumentException("Invalid infusion conversion");
        }
        @Override public boolean matches(SingleRecipeInput in, Level level) { return input.test(in.item()); }
        @Override public ItemStack getResultItem(HolderLookup.Provider access) { return ItemStack.EMPTY; }
        @Override public ItemStack assemble(SingleRecipeInput in, HolderLookup.Provider access) { return ItemStack.EMPTY; }
        @Override public boolean canCraftInDimensions(int w, int h) { return false; }
        @Override public boolean isSpecial() { return true; }
        @Override public RecipeType<?> getType() { return CONVERT.get(); }
        @Override public RecipeSerializer<?> getSerializer() { return CONVERT_SERIALIZER.get(); }
    }

    // Immutable recipe-manager snapshots are shared by all the infusers on the same logical side.
    private static volatile Index server, client;
    static Index of(Level level) {
        var manager = level.getRecipeManager();
        var source = manager.getRecipes();
        Index current = level.isClientSide ? client : server;
        if (current == null || !current.source.refersTo(source)) {
            current = new Index(new WeakReference<>(source), manager.getAllRecipesFor(INFUSE.get()), manager.getAllRecipesFor(CONVERT.get()));
            if (level.isClientSide) client = current;
            else server = current;
        }
        return current;
    }
    record Index(WeakReference<Collection<?>> source, List<RecipeHolder<Infusing>> infusions,
                 List<RecipeHolder<Conversion>> conversions) {
        boolean acceptsItem(ItemStack stack) {
            for (var entry : infusions) if (entry.value().input.ingredient().test(stack)) return true;
            return false;
        }
        boolean acceptsMaterial(ItemStack stack) {
            for (var entry : conversions) if (entry.value().input.ingredient().test(stack)) return true;
            return false;
        }
        boolean acceptsFluid(FluidStack stack) {
            for (var entry : infusions) if (entry.value().fluid.ingredient().test(stack)) return true;
            for (var entry : conversions) if (FluidStack.isSameFluidSameComponents(stack, entry.value().output)) return true;
            return false;
        }
    }
    private InfusionRecipes() {}
}
