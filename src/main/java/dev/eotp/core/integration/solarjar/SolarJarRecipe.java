package dev.eotp.core.integration.solarjar;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;
import dev.eotp.core.EOTPCore;

public record SolarJarRecipe(Block input, Block result, int duration) implements Recipe<SingleRecipeInput> {
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EOTPCore.MOD_ID);
    public static final Supplier<RecipeType<SolarJarRecipe>> TYPE = TYPES.register("solar_jar_conversion", () -> new RecipeType<>() {});
    private static final MapCodec<SolarJarRecipe> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("input").forGetter(SolarJarRecipe::input),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("result").forGetter(SolarJarRecipe::result),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("duration").forGetter(SolarJarRecipe::duration)
    ).apply(b, SolarJarRecipe::new));
    private static final Supplier<RecipeSerializer<SolarJarRecipe>> SERIALIZER = SERIALIZERS.register("solar_jar_conversion", () -> new RecipeSerializer<SolarJarRecipe>() {
        public MapCodec<SolarJarRecipe> codec() { return CODEC; }
        public StreamCodec<RegistryFriendlyByteBuf, SolarJarRecipe> streamCodec() { return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()); }
    });

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        bus.addListener(SolarJarBehavior::setup);
    }

    public boolean matches(SingleRecipeInput in, Level level) { return in.item().is(input.asItem()); }
    public ItemStack getResultItem(HolderLookup.Provider registries) { return new ItemStack(result); }
    public ItemStack assemble(SingleRecipeInput in, HolderLookup.Provider registries) { return getResultItem(registries); }
    public boolean canCraftInDimensions(int w, int h) { return false; }
    public boolean isSpecial() { return true; }
    public RecipeType<?> getType() { return TYPE.get(); }
    public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
