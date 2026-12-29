package dev.eotp.core.botanical;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import velrondevs.botania.api.recipe.TerrestrialAgglomerationRecipe;
import velrondevs.botania.common.crafting.RecipeTerraPlate;

/**
 * Platform-aware variant of Botania's native terrestrial agglomeration recipe.
 * Adapted for 1.21.1 from the platform, replacement and colour options in quat1024/BotaniaTweaks.
 * Original 1.12 recipe and block entity sources are not required at runtime.
 */
public final class PlatformRecipe implements TerrestrialAgglomerationRecipe {
    public record Support(BlockState exact, Block block, TagKey<Block> tag) {
        private static Support tagged(String id) {
            return new Support(null, null, TagKey.create(Registries.BLOCK, ResourceLocation.parse(id)));
        }
        private static DataResult<Support> parse(String value) {
            boolean tagged = value.startsWith("#");
            ResourceLocation id = ResourceLocation.tryParse(tagged ? value.substring(1) : value);
            if (id == null) return DataResult.error(() -> "Invalid support " + value);
            if (tagged) return DataResult.success(tagged(id.toString()));
            return BuiltInRegistries.BLOCK.getOptional(id)
                    .map(b -> DataResult.success(new Support(null,b,null)))
                    .orElseGet(() -> DataResult.error(() -> "Unknown support " + id));
        }
        static final Codec<Support> CODEC = Codec.either(Codec.STRING.comapFlatMap(Support::parse,
                b -> b.tag != null ? "#" + b.tag.location() : BuiltInRegistries.BLOCK.getKey(b.block).toString()),
                BlockState.CODEC).xmap(e -> e.map(b -> b, s -> new Support(s,null,null)),
                b -> b.exact == null ? Either.left(b) : Either.right(b.exact));
        public boolean test(BlockState actual) {
            return tag != null ? actual.is(tag) : exact != null ? actual == exact : actual.is(block);
        }
        public ItemStack display() {
            if (tag != null) {
                for (var holder : BuiltInRegistries.BLOCK.getTagOrEmpty(tag)) {
                    var stack = holder.value().asItem().getDefaultInstance();
                    if (!stack.isEmpty()) return stack;
                }
                return ItemStack.EMPTY;
            }
            return (block != null ? block : exact.getBlock()).asItem().getDefaultInstance();
        }
    }
    public record Platform(Support center, Support edge, Support corner) {
        private static final Support STONE = Support.tagged("botania:terra_plate_base");
        private static final Support LAPIS = Support.tagged("c:storage_blocks/lapis");
        public static final Platform DEFAULT = new Platform(STONE, LAPIS, STONE);
        static final Codec<Platform> CODEC = RecordCodecBuilder.create(i -> i.group(
                Support.CODEC.optionalFieldOf("center",STONE).forGetter(Platform::center),
                Support.CODEC.optionalFieldOf("edge",LAPIS).forGetter(Platform::edge),
                Support.CODEC.optionalFieldOf("corner",STONE).forGetter(Platform::corner)
        ).apply(i,Platform::new));
        public Support at(int x, int z) {
            return x == 0 && z == 0 ? center : x == 0 || z == 0 ? edge : corner;
        }
    }
    public record Replacement(Optional<BlockState> center, Optional<BlockState> edge, Optional<BlockState> corner) {
        static final Replacement NONE = new Replacement(Optional.empty(), Optional.empty(), Optional.empty());
        static final Codec<BlockState> STATE = Codec.either(BuiltInRegistries.BLOCK.byNameCodec(), BlockState.CODEC)
                .xmap(e -> e.map(Block::defaultBlockState, s -> s), Either::right);
        static final Codec<Replacement> CODEC = RecordCodecBuilder.create(i -> i.group(
                STATE.optionalFieldOf("center").forGetter(Replacement::center),
                STATE.optionalFieldOf("edge").forGetter(Replacement::edge),
                STATE.optionalFieldOf("corner").forGetter(Replacement::corner)
        ).apply(i,Replacement::new));
        public Optional<BlockState> at(int x, int z) {
            return x == 0 && z == 0 ? center : x == 0 || z == 0 ? edge : corner;
        }
    }
    public record Rules(Platform platform, Replacement replace, int color1, int color2) {
        static final MapCodec<Rules> FIELDS = RecordCodecBuilder.mapCodec(i -> i.group(
                Platform.CODEC.optionalFieldOf("platform",Platform.DEFAULT).forGetter(Rules::platform),
                Replacement.CODEC.optionalFieldOf("replace",Replacement.NONE).forGetter(Rules::replace),
                Codec.intRange(0,0xffffff).optionalFieldOf("color1",0x0000ff).forGetter(Rules::color1),
                Codec.intRange(0,0xffffff).optionalFieldOf("color2",0x00ff00).forGetter(Rules::color2)
        ).apply(i,Rules::new));
    }
    private final RecipeTerraPlate nativeRecipe;
    private final Rules rules;
    public PlatformRecipe(int mana, List<Ingredient> ingredients, ItemStack result, Rules rules) {
        this(new RecipeTerraPlate(mana,NonNullList.of(Ingredient.EMPTY,ingredients.toArray(Ingredient[]::new)),result),rules);
    }
    private PlatformRecipe(RecipeTerraPlate nativeRecipe, Rules rules) {
        this.nativeRecipe = nativeRecipe;
        this.rules = rules;
    }
    public Rules rules() { return rules; }
    @Override public int getMana() { return nativeRecipe.getMana(); }
    @Override public NonNullList<Ingredient> getIngredients() { return nativeRecipe.getIngredients(); }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries) { return nativeRecipe.getResultItem(registries); }
    @Override public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) { return nativeRecipe.assemble(input, registries); }
    @Override public RecipeSerializer<?> getSerializer() { return BotanicalContent.PLATFORM_SERIALIZER.get(); }
    // A context-free lookup must never bypass the nine supports, including via a third party crafter.
    @Override public boolean matches(RecipeInput input, Level level) { return false; }
    public boolean matchesAt(RecipeInput input, Level level, BlockPos plate) {
        if (input.size() != getIngredients().size() || !nativeRecipe.matches(input,level)) return false;
        for (int x = -1; x <= 1; ++x) for (int z = -1; z <= 1; ++z) {
            BlockPos pos = plate.offset(x,-1,z);
            if (!level.hasChunkAt(pos) || !rules.platform.at(x,z).test(level.getBlockState(pos))) return false;
            if (rules.replace.at(x,z).isPresent() && level.getBlockEntity(pos) != null) return false;
        }
        return true;
    }
    public void finish(Level level, BlockPos plate) {
        if (level.isClientSide || rules.replace.equals(Replacement.NONE)) return;
        // Replace the perimeter before the centre, so a centre removed to air cannot interrupt the other eight.
        for (int ring = 2; ring >= 0; --ring)
            for (int x = -1; x <= 1; ++x) for (int z = -1; z <= 1; ++z) {
                if (Math.abs(x)+Math.abs(z) != ring) continue;
                var state = rules.replace.at(x,z);
                if (state.isEmpty()) continue;
                var position = plate.offset(x,-1,z);
                if (level.getBlockEntity(position) == null && rules.platform.at(x,z).test(level.getBlockState(position)))
                    level.setBlock(position, state.get(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
            }
    }

    public static final class Serializer implements RecipeSerializer<PlatformRecipe> {
        private static final MapCodec<PlatformRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Codec.intRange(1, Integer.MAX_VALUE).fieldOf("mana").forGetter(PlatformRecipe::getMana),
                Ingredient.CODEC_NONEMPTY.listOf(1,64).fieldOf("ingredients").forGetter(PlatformRecipe::getIngredients),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(r -> r.getResultItem(net.minecraft.core.RegistryAccess.EMPTY)),
                Rules.FIELDS.forGetter(PlatformRecipe::rules)
        ).apply(i,PlatformRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf,PlatformRecipe> STREAM = StreamCodec.composite(
                RecipeTerraPlate.Serializer.STREAM_CODEC, r -> r.nativeRecipe,
                ByteBufCodecs.fromCodecWithRegistries(Rules.FIELDS.codec()), PlatformRecipe::rules, PlatformRecipe::new);
        @Override public MapCodec<PlatformRecipe> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf,PlatformRecipe> streamCodec() { return STREAM; }
    }
}
