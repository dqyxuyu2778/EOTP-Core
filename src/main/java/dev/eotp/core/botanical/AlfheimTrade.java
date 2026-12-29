package dev.eotp.core.botanical;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.botanical.PlatformRecipe.Support;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import velrondevs.botania.common.crafting.ElvenTradeRecipe;

/** Revived's item matching and results, isolated from the ordinary livingwood trade list. */
public final class AlfheimTrade extends ElvenTradeRecipe {
    public static final ResourceLocation SWIRL = ResourceLocation.parse("botania:block/alfheim_portal_swirl");

    public record Frame(Support plain, Support glimmering) {
        static final Codec<Frame> CODEC = RecordCodecBuilder.create(i -> i.group(
                Support.CODEC.fieldOf("plain").forGetter(Frame::plain),
                Support.CODEC.optionalFieldOf("glimmering").forGetter(f -> Optional.of(f.glimmering()))
        ).apply(i, (plain, lit) -> new Frame(plain, lit.orElse(plain))));
        public Support support(boolean lit) { return lit ? glimmering : plain; }
    }

    /** Positions are offsets from the core in local (across, up, normal) coordinates. */
    public record Gate(Frame frame, int opening, int count, List<BlockPos> positions, ResourceLocation swirl, int color) {
        static final Codec<Gate> CODEC = RecordCodecBuilder.<Gate>create(i -> i.group(
                Frame.CODEC.fieldOf("frame").forGetter(Gate::frame),
                Codec.intRange(0, Integer.MAX_VALUE).optionalFieldOf("opening_mana", 200000).forGetter(Gate::opening),
                Codec.intRange(1, 64).optionalFieldOf("pylons", 2).forGetter(Gate::count),
                BlockPos.CODEC.listOf(0,64).optionalFieldOf("pylon_offsets", List.of()).forGetter(Gate::positions),
                ResourceLocation.CODEC.optionalFieldOf("swirl", SWIRL).forGetter(Gate::swirl),
                Codec.intRange(0,0xffffff).optionalFieldOf("color", 0x4ed26a).forGetter(Gate::color)
        ).apply(i, Gate::new)).validate(g -> {
            if (g.positions.isEmpty()) return DataResult.success(g);
            if (g.positions.size() != g.count || g.positions.stream().distinct().count() != g.count)
                return DataResult.error(() -> "Supply one distinct pylon offset for each required pylon");
            for (BlockPos p : g.positions) if (!p.closerThan(BlockPos.ZERO, 65) || p.equals(BlockPos.ZERO))
                return DataResult.error(() -> "Invalid pylon position " + p);
            return DataResult.success(g);
        });
    }

    public record Change(Optional<BlockState> plain, Optional<BlockState> glimmering) {
        static final Codec<Change> CODEC = RecordCodecBuilder.<Change>create(i -> i.group(
                PlatformRecipe.Replacement.STATE.optionalFieldOf("plain").forGetter(Change::plain),
                PlatformRecipe.Replacement.STATE.optionalFieldOf("glimmering").forGetter(Change::glimmering)
        ).apply(i, Change::new)).validate(c -> {
            if (c.plain.isEmpty() && c.glimmering.isEmpty()) return DataResult.error(() -> "Empty frame replacement");
            if (c.plain.filter(BlockState::hasBlockEntity).isPresent() || c.glimmering.filter(BlockState::hasBlockEntity).isPresent())
                return DataResult.error(() -> "Frame replacements must not create block entities");
            return DataResult.success(c);
        });
        public Optional<BlockState> at(boolean lit) { return lit ? glimmering : plain; }
    }

    private final Gate gate;
    private final Optional<Change> change;
    private final int mana;
    public AlfheimTrade(List<Ingredient> inputs, List<ItemStack> outputs, Gate gate, int mana, Optional<Change> change) {
        super(outputs.toArray(ItemStack[]::new), inputs.toArray(Ingredient[]::new));
        this.gate = gate;
        this.change = change;
        this.mana = mana;
    }
    public Gate gate() { return gate; }
    public int mana() { return mana; }
    public Optional<Change> change() { return change; }
    @Override public RecipeType<?> getType() { return BotanicalContent.ALFHEIM_TYPE.get(); }
    @Override public RecipeSerializer<?> getSerializer() { return BotanicalContent.ALFHEIM_SERIALIZER.get(); }

    public static final class Serializer implements RecipeSerializer<AlfheimTrade> {
        static final MapCodec<AlfheimTrade> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.listOf(1, 6).fieldOf("ingredients").forGetter(AlfheimTrade::getIngredients),
                ItemStack.STRICT_CODEC.listOf(1, 4).fieldOf("output").forGetter(AlfheimTrade::getOutputs),
                Gate.CODEC.fieldOf("gate").forGetter(AlfheimTrade::gate),
                Codec.intRange(0, Integer.MAX_VALUE).fieldOf("mana").forGetter(AlfheimTrade::mana),
                Change.CODEC.optionalFieldOf("replace").forGetter(AlfheimTrade::change)
        ).apply(i, AlfheimTrade::new));
        private static final StreamCodec<RegistryFriendlyByteBuf,AlfheimTrade> STREAM =
                ByteBufCodecs.fromCodecWithRegistries(CODEC.codec());
        @Override public MapCodec<AlfheimTrade> codec() { return CODEC; }
        @Override public StreamCodec<RegistryFriendlyByteBuf,AlfheimTrade> streamCodec() { return STREAM; }
    }
}

