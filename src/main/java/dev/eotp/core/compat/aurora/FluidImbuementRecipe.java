package dev.eotp.core.compat.aurora;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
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

/** Fluid-only chamber. Ordinary Source is drawn using the same Ars utility as the item chamber. */
public record FluidImbuementRecipe(FluidStack input, int source, int duration, FluidStack output)
        implements Recipe<FluidImbuementRecipe.Input> {
    public static final String ID = "fluid_imbuement";
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE,EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER,EOTPCore.MOD_ID);
    public static final Supplier<RecipeType<FluidImbuementRecipe>> TYPE =
            TYPES.register(ID, () -> new RecipeType<FluidImbuementRecipe>() {});
    static final MapCodec<FluidImbuementRecipe> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            FluidStack.CODEC.fieldOf("input").forGetter(FluidImbuementRecipe::input),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("source").forGetter(FluidImbuementRecipe::source),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("duration").forGetter(FluidImbuementRecipe::duration),
            FluidStack.CODEC.fieldOf("output").forGetter(FluidImbuementRecipe::output)
    ).apply(b,FluidImbuementRecipe::new));
    private static final Supplier<RecipeSerializer<FluidImbuementRecipe>> SERIALIZER =
            SERIALIZERS.register(ID, () -> new RecipeSerializer<FluidImbuementRecipe>() {
                public MapCodec<FluidImbuementRecipe> codec() { return CODEC; }
                public StreamCodec<RegistryFriendlyByteBuf, FluidImbuementRecipe> streamCodec() {
                    return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());
                }
            });

    static void register(IEventBus bus) { TYPES.register(bus); SERIALIZERS.register(bus); }

    public FluidImbuementRecipe {
        if (input.isEmpty() || output.isEmpty() || input.getAmount() > FluidImbuement.CAPACITY
                || output.getAmount() > FluidImbuement.CAPACITY || source < 1 || duration < 1)
            throw new IllegalArgumentException("Invalid fluid imbuement batch");
        input = input.copy();
        output = output.copy();
    }

    public record Input(FluidStack stack) implements RecipeInput {
        public int size() { return 0; }
        public ItemStack getItem(int index) { throw new IndexOutOfBoundsException(index); }
        public boolean isEmpty() { return stack.isEmpty(); }
    }
    boolean accepts(FluidStack fluid) { return FluidStack.isSameFluidSameComponents(fluid,input); }
    public boolean matches(Input in, Level level) { return accepts(in.stack()) && in.stack().getAmount() >= input.getAmount(); }
    public ItemStack getResultItem(HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    public ItemStack assemble(Input input, HolderLookup.Provider registries) { return ItemStack.EMPTY; }
    public boolean canCraftInDimensions(int w, int h) { return false; }
    public boolean isSpecial() { return true; }
    public RecipeType<?> getType() { return TYPE.get(); }
    public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
