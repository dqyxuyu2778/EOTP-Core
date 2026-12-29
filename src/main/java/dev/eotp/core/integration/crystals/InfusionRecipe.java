package dev.eotp.core.integration.crystals;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.function.Supplier;

public record InfusionRecipe(Block first, Block second, Block cluster, double chance) implements Recipe<InfusionRecipe.Pair> {
    public InfusionRecipe {
        if (!(first instanceof CrystalTypes.MotherBlock) || !(second instanceof CrystalTypes.MotherBlock)
                || !(cluster instanceof CrystalTypes.Mature) || !Double.isFinite(chance) || chance < 0 || chance > 1)
            throw new IllegalArgumentException("Expected two crystal mothers, a directional cluster and a probability from 0 to 1");
    }

    record Pair(Block left, Block right) implements RecipeInput {
        public int size() { return 2; }
        public ItemStack getItem(int i) {
            return new ItemStack(switch(i) { case 0 -> left; case 1 -> right; default -> throw new IndexOutOfBoundsException(i); });
        }
    }

    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EOTPCore.MOD_ID);
    static final Supplier<RecipeType<InfusionRecipe>> TYPE = TYPES.register("crystal_infusion", () -> new RecipeType<InfusionRecipe>() {});
    private static final MapCodec<InfusionRecipe> CODEC = RecordCodecBuilder.mapCodec(b -> b.group(
        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("first").forGetter(InfusionRecipe::first),
        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("second").forGetter(InfusionRecipe::second),
        BuiltInRegistries.BLOCK.byNameCodec().fieldOf("cluster").forGetter(InfusionRecipe::cluster),
        Codec.doubleRange(0,1).fieldOf("chance").forGetter(InfusionRecipe::chance)
    ).apply(b, InfusionRecipe::new));
    private static final Supplier<RecipeSerializer<InfusionRecipe>> SERIALIZER = SERIALIZERS.register("crystal_infusion", () -> new RecipeSerializer<InfusionRecipe>() {
        public MapCodec<InfusionRecipe> codec() { return CODEC; }
        public StreamCodec<RegistryFriendlyByteBuf,InfusionRecipe> streamCodec() { return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()); }
    });
    static void register(IEventBus bus) { TYPES.register(bus); SERIALIZERS.register(bus); }

    public boolean matches(Pair input, Level level) {
        return first==input.left && second==input.right || first==input.right && second==input.left;
    }
    static Block select(ServerLevel level, BlockPos origin, BlockPos target, Block mother, Block fallback, RandomSource random) {
        var routes = InfusionIndex.routes(level.getRecipeManager(), mother);
        if (routes.isEmpty()) return fallback;
        return InfusionIndex.choose(routes, origin, target, fallback, random, pos -> {
            var state = CrystalTypes.loadedState(level, origin, pos);
            return state == null ? null : state.getBlock();
        });
    }
    public ItemStack getResultItem(HolderLookup.Provider registries) { return new ItemStack(cluster); }
    public ItemStack assemble(Pair input, HolderLookup.Provider registries) { return getResultItem(registries); }
    public boolean canCraftInDimensions(int w,int h) { return false; }
    public boolean isSpecial() { return true; }
    public RecipeType<?> getType() { return TYPE.get(); }
    public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
