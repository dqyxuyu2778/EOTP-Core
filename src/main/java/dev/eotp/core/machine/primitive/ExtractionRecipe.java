package dev.eotp.core.machine.primitive;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public record ExtractionRecipe(Either<Block, Fluid> input, Either<ItemStack, FluidStack> output,
        int duration, double breakChance, boolean requiresSource) implements Recipe<ExtractionRecipe.Medium> {
    record Medium(BlockState state) implements RecipeInput {
        public int size() { return 0; }
        public ItemStack getItem(int index) { throw new IndexOutOfBoundsException(index); }
        @Override public boolean isEmpty() { return false; } // The ingredient is in the world.
    }
    private static final String ID = "primitive_extracting";
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EOTPCore.MOD_ID);
    static final Supplier<RecipeType<ExtractionRecipe>> TYPE = TYPES.register(ID, () -> new RecipeType<ExtractionRecipe>() {});
    private static final MapCodec<ExtractionRecipe> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
        Codec.xor(BuiltInRegistries.BLOCK.byNameCodec().fieldOf("block").codec(), BuiltInRegistries.FLUID.byNameCodec().fieldOf("fluid").codec()).fieldOf("input").forGetter(ExtractionRecipe::input),
        Codec.xor(ItemStack.STRICT_CODEC.fieldOf("item").codec(), FluidStack.CODEC.fieldOf("fluid").codec()).fieldOf("output").forGetter(ExtractionRecipe::output),
        Codec.intRange(1, Integer.MAX_VALUE).fieldOf("duration").forGetter(ExtractionRecipe::duration),
        Codec.doubleRange(0, 1).fieldOf("break_chance").forGetter(ExtractionRecipe::breakChance),
        Codec.BOOL.optionalFieldOf("requires_source", true).forGetter(ExtractionRecipe::requiresSource)
    ).apply(b, ExtractionRecipe::new));
    public ExtractionRecipe {
        if (input.map(b -> b.defaultBlockState().isAir(), f -> f.defaultFluidState().isEmpty()))
            throw new IllegalArgumentException("Air and empty fluid are not extractor media");
        if (output.map(ItemStack::isEmpty, s -> s.isEmpty() || s.getAmount() > PrimitiveExtractorEntity.CAPACITY))
            throw new IllegalArgumentException("Extractor output must fit in one batch");
        if (!Double.isFinite(breakChance)) throw new IllegalArgumentException("Non-finite break chance");
    }
    private static final Supplier<RecipeSerializer<ExtractionRecipe>> SERIALIZER = SERIALIZERS.register(ID, () -> new RecipeSerializer<ExtractionRecipe>() {
        public MapCodec<ExtractionRecipe> codec() { return CODEC; }
        public StreamCodec<RegistryFriendlyByteBuf,ExtractionRecipe> streamCodec() { return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()); }
    });
    static void register(IEventBus bus) { TYPES.register(bus); SERIALIZERS.register(bus); }
    public boolean matches(Medium medium, Level world) {
        var state = medium.state();
        return input.map(state::is, f -> !state.getFluidState().isEmpty() && f.isSame(state.getFluidState().getType()));
    }
    public ItemStack getResultItem(HolderLookup.Provider registries) { return output.left().orElse(ItemStack.EMPTY).copy(); }
    public ItemStack assemble(Medium medium, HolderLookup.Provider registries) { return getResultItem(registries); }
    public boolean canCraftInDimensions(int w, int h) { return false; }
    public boolean isSpecial() { return true; }
    public RecipeType<?> getType() { return TYPE.get(); }
    public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
