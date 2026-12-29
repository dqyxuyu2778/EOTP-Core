package dev.eotp.core.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Data-driven, type-specific fusion ingredients. The main material always consumes one item. */
public record FusionRecipe(Ingredient catalyst, List<Port> injectors, ItemStack result, long energy)
        implements Recipe<FusionRecipe.Input> {
    public static final ResourceLocation ID = id("fusion");
    public static final ResourceLocation AURORA = id("aurora");
    public static final ResourceLocation QUEEN = id("queen");

    /** Physical injectors may support additional input types. Other types remain exact matches. */
    public static boolean supports(ResourceLocation installed, ResourceLocation required) {
        return FusionTypes.supports(installed, required);
    }

    public static final RecipeType<FusionRecipe> TYPE = new RecipeType<>() {
        @Override public String toString() { return ID.toString(); }
    };
    public FusionRecipe {
        injectors = List.copyOf(injectors);
        if (result.isEmpty() || injectors.isEmpty() || energy < 0 || injectors.size() > FusionLayout.MATERIAL_LIMIT)
            throw new IllegalArgumentException("Invalid fusion recipe");
        result = result.copy();
    }
    public static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("eotp_core", path); }
    public record Port(ResourceLocation injector, Ingredient item, boolean consume) {
        public static final Codec<Port> CODEC = RecordCodecBuilder.create(i -> i.group(
                ResourceLocation.CODEC.validate(key -> FusionTypes.known(key)
                        ? com.mojang.serialization.DataResult.success(key)
                        : com.mojang.serialization.DataResult.error(() -> "Unknown fusion injector type: " + key))
                        .fieldOf("injector").forGetter(Port::injector),
                Ingredient.CODEC_NONEMPTY.fieldOf("item").forGetter(Port::item),
                Codec.BOOL.optionalFieldOf("consume", true).forGetter(Port::consume)
        ).apply(i, Port::new));
        public boolean accepts(LoadedPort port) { return supports(port.injector(), injector) && item.test(port.stack()); }
    }
    public record LoadedPort(ResourceLocation injector, ItemStack stack) {}
    public record Input(ItemStack catalyst, List<LoadedPort> occupied) implements RecipeInput {
        public Input { occupied = occupied.stream().filter(p -> !p.stack().isEmpty()).toList(); }
        @Override public ItemStack getItem(int slot) { return slot == 0 ? catalyst : occupied.get(slot - 1).stack(); }
        @Override public int size() { return occupied.size() + 1; }
    }
    public int[] assignment(Input input) {
        if (!catalyst.test(input.catalyst())) return null;
        return FusionMatching.assignment(injectors.size(), input.occupied().size(),
            (a,b) -> injectors.get(a).accepts(input.occupied().get(b)));
    }
    @Override public boolean matches(Input input, Level level) { return assignment(input) != null; }
    @Override public boolean canCraftInDimensions(int x, int y) { return false; }
    @Override public boolean isSpecial() { return true; }
    @Override public ItemStack assemble(Input input, HolderLookup.Provider registries) { return result.copy(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return result.copy(); }
    @Override public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        list.add(catalyst);
        injectors.forEach(p -> list.add(p.item()));
        return list;
    }
    @Override public RecipeType<FusionRecipe> getType() { return TYPE; }
    @Override public RecipeSerializer<FusionRecipe> getSerializer() { return SERIALIZER; }
    public static final MapCodec<FusionRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Ingredient.CODEC_NONEMPTY.fieldOf("catalyst").forGetter(FusionRecipe::catalyst),
        Port.CODEC.listOf(1, FusionLayout.MATERIAL_LIMIT).fieldOf("injectors").forGetter(FusionRecipe::injectors),
        ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FusionRecipe::result),
        Codec.LONG.validate(v -> v >= 0 ? com.mojang.serialization.DataResult.success(v) : com.mojang.serialization.DataResult.error(() -> "Negative FE")).fieldOf("energy").forGetter(FusionRecipe::energy)
    ).apply(i, FusionRecipe::new));
    public static final RecipeSerializer<FusionRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final StreamCodec<RegistryFriendlyByteBuf, FusionRecipe> network = ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());
        @Override public MapCodec<FusionRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf, FusionRecipe> streamCodec() { return network; }
    };
    /** Hook from the existing Core mod constructor at integration, exactly once. */
    public static void register(IEventBus modBus) {
        var types = DeferredRegister.create(Registries.RECIPE_TYPE, ID.getNamespace());
        var serializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ID.getNamespace());
        types.register(ID.getPath(), () -> TYPE);
        serializers.register(ID.getPath(), () -> SERIALIZER);
        types.register(modBus);
        serializers.register(modBus);
    }
}
