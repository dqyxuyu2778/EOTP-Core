package dev.eotp.core.integration.crystals;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** In-place change of a mother block. This never participates in random bud selection. */
public record RadiationRecipe(Block mother, Block result, double minimum, int duration)
        implements Recipe<RadiationRecipe.Site> {
    public RadiationRecipe {
        if (!(mother instanceof RadiationMother) || !(result instanceof CrystalTypes.MotherBlock)
                || mother == result || !Double.isFinite(minimum) || minimum <= 0 || duration < 1) {
            throw new IllegalArgumentException("Expected an irradiable mother, a different mother, positive Rad/t and ticks");
        }
    }

    public record Site(Block block, double radiation) implements RecipeInput {
        @Override public int size() { return 1; }
        @Override public ItemStack getItem(int i) {
            if (i != 0) throw new IndexOutOfBoundsException(i);
            return new ItemStack(block);
        }
        @Override public boolean isEmpty() { return false; }
    }

    private static final String ID = "crystal_irradiation";
    private static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, EOTPCore.MOD_ID);
    static final Supplier<RecipeType<RadiationRecipe>> TYPE =
            TYPES.register(ID, () -> new RecipeType<RadiationRecipe>() {});
    static final MapCodec<RadiationRecipe> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("mother").forGetter(RadiationRecipe::mother),
            BuiltInRegistries.BLOCK.byNameCodec().fieldOf("result").forGetter(RadiationRecipe::result),
            Codec.DOUBLE.fieldOf("minimum_rad_per_tick").forGetter(RadiationRecipe::minimum),
            Codec.INT.fieldOf("duration").forGetter(RadiationRecipe::duration)
    ).apply(b, RadiationRecipe::new));
    static final StreamCodec<RegistryFriendlyByteBuf,RadiationRecipe> STREAM =
            ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());
    private static final Supplier<RecipeSerializer<RadiationRecipe>> SERIALIZER =
            SERIALIZERS.register(ID, () -> new RecipeSerializer<RadiationRecipe>() {
                @Override public MapCodec<RadiationRecipe> codec() { return CODEC; }
                @Override public StreamCodec<RegistryFriendlyByteBuf,RadiationRecipe> streamCodec() { return STREAM; }
            });
    static void register(IEventBus bus) {
        TYPES.register(bus);
        SERIALIZERS.register(bus);
        RadiationMother.register(bus);
    }

    @Override public boolean matches(Site input, Level level) {
        return input.block == mother && Double.isFinite(input.radiation) && input.radiation >= minimum;
    }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return new ItemStack(result); }
    @Override public ItemStack assemble(Site input, HolderLookup.Provider registries) { return getResultItem(registries); }
    @Override public boolean canCraftInDimensions(int w, int h) { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public RecipeType<?> getType() { return TYPE.get(); }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
