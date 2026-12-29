package dev.eotp.core.integration.crystals;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredRegister;
import java.util.Optional;
import java.util.List;
import net.minecraft.util.StringRepresentable;
import java.util.function.Supplier;

/** A substitution when a new bud is placed. Existing buds and two-parent infusions keep their type. */
public record DepthGrowthRecipe(Block mother, Optional<ResourceLocation> dimension, int minY, int maxY,
                                Block cluster, double chance, Optional<Enchanting> enchanting,
                                Optional<Requirements> requirements) implements Recipe<DepthGrowthRecipe.Site> {
    public DepthGrowthRecipe(Block mother, Optional<ResourceLocation> dimension, int minY, int maxY,
                             Block cluster, double chance, Optional<Enchanting> enchanting) {
        this(mother, dimension, minY, maxY, cluster, chance, enchanting, Optional.empty());
    }

    public DepthGrowthRecipe {
        if (!(mother instanceof CrystalTypes.MotherBlock) || !(cluster instanceof CrystalTypes.Mature)
                || minY > maxY || !Double.isFinite(chance) || chance < 0 || chance > 1)
            throw new IllegalArgumentException("Invalid depth growth recipe");
    }
    public enum Stat implements StringRepresentable {
        QUANTA("quanta"), ARCANA("arcana");
        private final String name;
        Stat(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public record Enchanting(Stat stat, float minimum) {
        static final Codec<Enchanting> CODEC = RecordCodecBuilder.create(b -> b.group(
                StringRepresentable.fromEnum(Stat::values).fieldOf("stat").forGetter(Enchanting::stat),
                Codec.floatRange(0, 100).fieldOf("minimum").forGetter(Enchanting::minimum)
        ).apply(b, Enchanting::new));
        boolean met(Shelves values) {
            if (values == null) return false;
            if (values.industrial != null) return values.industrial.met(this);
            return (stat == Stat.QUANTA ? values.quanta : values.arcana) >= minimum;
        }
    }

    // Keep optional mod classes out of the always-loaded recipe and its stream codec.
    public interface Requirements {
        boolean met(Shelves shelves);
        List<Component> lines();
        default List<Component> compactLines() { return lines(); }
        default int size() { return lines().size(); }
    }

    public interface IndustrialReading {
        boolean met(Enchanting legacy);
    }

    public record Shelves(float quanta, float arcana, IndustrialReading industrial) {
        public Shelves(float quanta, float arcana) { this(quanta, arcana, null); }
    }

    /** Optional environment rules are installed during mod construction, before recipe decoding. */
    public interface IndustrialProvider {
        Codec<Requirements> codec();
        Shelves read(ServerLevel level, BlockPos pos);
    }

    private static volatile IndustrialProvider provider;

    public static synchronized void registerIndustrial(IndustrialProvider implementation) {
        if (provider != null && provider != implementation)
            throw new IllegalStateException("Duplicate crystal growth provider");
        provider = java.util.Objects.requireNonNull(implementation);
    }

    static Codec<Requirements> requirementsCodec(IndustrialProvider source) {
        if (source != null) return source.codec();
        // Never discard a constraint when its decoder is absent.
        return Codec.PASSTHROUGH.flatXmap(ignored -> DataResult.error(() -> "Crystal requirements need an industrial environment provider"),
                ignored -> DataResult.error(() -> "Crystal requirements need an industrial environment provider"));
    }

    public boolean hasHeightLimit() { return minY != Integer.MIN_VALUE || maxY != Integer.MAX_VALUE; }

    public record Site(Block block, int y, Shelves shelves) implements RecipeInput {
        public Site(Block block, int y) { this(block, y, null); }
        public int size() { return 1; }
        public ItemStack getItem(int i) {
            if (i != 0) throw new IndexOutOfBoundsException(i);
            return new ItemStack(block);
        }
        @Override public boolean isEmpty() { return false; }
    }
    private static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, EOTPCore.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, EOTPCore.MOD_ID);
    static final Supplier<RecipeType<DepthGrowthRecipe>> TYPE = TYPES.register("crystal_depth_growth", () -> new RecipeType<DepthGrowthRecipe>() {});
    private static final MapCodec<DepthGrowthRecipe> CODEC = codec(
            Codec.lazyInitialized(() -> requirementsCodec(provider)));

    static MapCodec<DepthGrowthRecipe> codec(Codec<Requirements> limits) {
        return RecordCodecBuilder.mapCodec(b -> b.group(
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("mother").forGetter(DepthGrowthRecipe::mother),
                ResourceLocation.CODEC.optionalFieldOf("dimension").forGetter(DepthGrowthRecipe::dimension),
                Codec.INT.optionalFieldOf("min_y", Integer.MIN_VALUE).forGetter(DepthGrowthRecipe::minY),
                Codec.INT.optionalFieldOf("max_y", Integer.MAX_VALUE).forGetter(DepthGrowthRecipe::maxY),
                BuiltInRegistries.BLOCK.byNameCodec().fieldOf("cluster").forGetter(DepthGrowthRecipe::cluster),
                Codec.doubleRange(0,1).fieldOf("chance").forGetter(DepthGrowthRecipe::chance),
                Enchanting.CODEC.optionalFieldOf("enchanting").forGetter(DepthGrowthRecipe::enchanting),
                limits.optionalFieldOf("requirements").forGetter(DepthGrowthRecipe::requirements)
        ).apply(b, DepthGrowthRecipe::new));
    }
    private static final Supplier<RecipeSerializer<DepthGrowthRecipe>> SERIALIZER =
            SERIALIZERS.register("crystal_depth_growth", () -> new RecipeSerializer<DepthGrowthRecipe>() {
        public MapCodec<DepthGrowthRecipe> codec() { return CODEC; }
        public StreamCodec<RegistryFriendlyByteBuf,DepthGrowthRecipe> streamCodec() { return ByteBufCodecs.fromCodecWithRegistries(CODEC.codec()); }
    });
    static void register(IEventBus bus) { TYPES.register(bus); SERIALIZERS.register(bus); }
    @Override public boolean matches(Site site, Level level) {
        return site.block == mother && site.y >= minY && site.y <= maxY
                && (dimension.isEmpty() || level.dimension().location().equals(dimension.get()))
                && (enchanting.isEmpty() || enchanting.get().met(site.shelves))
                && (requirements.isEmpty() || requirements.get().met(site.shelves));
    }

    static Block select(ServerLevel level, BlockPos pos, Block block, Block fallback, RandomSource random) {
        var rules = InfusionIndex.growth(level.getRecipeManager(), block);
        if (rules.isEmpty()) return fallback;
        Shelves values = null;
        for (var rule : rules) {
            if (rule.enchanting.isPresent() || rule.requirements.isPresent()) {
                // Read once and only for a fresh bud. Never retain world or shelf data across ticks.
                if (ModList.get().isLoaded("apothic_enchanting") && shelvesLoaded(level, pos)) {
                    var source = provider;
                    values = source != null ? source.read(level, pos) : ApothicShelves.read(level, pos);
                }
                break;
            }
        }
        return choose(rules, new Site(block, pos.getY(), values), level, fallback, random);
    }

    // One draw, disjoint intervals. Two eligible 10% rules leave exactly 80% ordinary buds.
    static Block choose(List<DepthGrowthRecipe> rules, Site site, Level level, Block fallback, RandomSource random) {
        double roll = -1;
        for (var recipe : rules) {
            if (!recipe.matches(site, level)) continue;
            if (roll < 0) roll = random.nextDouble();
            if (roll < recipe.chance) return recipe.cluster;
            roll -= recipe.chance;
        }
        return fallback;
    }

    static boolean shelvesLoaded(ServerLevel level, BlockPos pos) {
        return level.hasChunksAt(pos.offset(-2, 0, -2), pos.offset(2, 1, 2));
    }

    /** Keep optional Apothic classes out of the codec and the normal depth-only path. */
    private static final class ApothicShelves {
        static Shelves read(ServerLevel level, BlockPos pos) {
            var stats = dev.shadowsoffire.apothic_enchanting.table.EnchantmentTableStats.gatherStats(level, pos);
            return new Shelves(stats.quanta(), stats.arcana());
        }
    }
    public ItemStack getResultItem(HolderLookup.Provider registries) { return new ItemStack(cluster); }
    public ItemStack assemble(Site site, HolderLookup.Provider registries) { return getResultItem(registries); }
    public boolean canCraftInDimensions(int w,int h) { return false; }
    public boolean isSpecial() { return true; }
    public RecipeType<?> getType() { return TYPE.get(); }
    public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
