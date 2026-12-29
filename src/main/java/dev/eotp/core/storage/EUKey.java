package dev.eotp.core.storage;

import appeng.api.stacks.AEKey;
import appeng.api.stacks.AEKeyType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/** SI and MI use the same cell format but have independent, non-convertible balances. */
public final class EUKey extends AEKey {
    public static final EUKey SI = new EUKey("mio_icif", "si", 0);
    public static final EUKey MI = new EUKey("modern_industrialization", "mi", 1);
    /** Existing integrations that refer to INSTANCE always mean SI. */
    public static final EUKey INSTANCE = SI;
    public static final List<EUKey> VALUES = List.of(SI, MI);

    // Old eotp_core:eu data had no payload. Only an absent source means legacy SI.
    private static final String SOURCE = "source";
    public static final MapCodec<EUKey> CODEC = Codec.STRING
            .comapFlatMap(EUKey::parse, key -> key.source)
            .optionalFieldOf(SOURCE, SI);

    private final ResourceLocation id;
    private final String source;
    private final int wireId;

    private EUKey(String namespace, String source, int wireId) {
        this.id = ResourceLocation.fromNamespaceAndPath(namespace, "eu");
        this.source = source;
        this.wireId = wireId;
    }

    private static DataResult<EUKey> parse(String source) {
        return switch (source) {
            case "si" -> DataResult.success(SI);
            case "mi" -> DataResult.success(MI);
            default -> DataResult.error(() -> "Unknown EU source: " + source);
        };
    }

    static EUKey readFromPacket(RegistryFriendlyByteBuf buf) {
        return switch (buf.readUnsignedByte()) {
            case 0 -> SI;
            case 1 -> MI;
            default -> throw new DecoderException("Unknown EOTP EU key");
        };
    }

    @Override public AEKeyType getType() { return EUKeyType.INSTANCE; }
    @Override public EUKey dropSecondary() { return this; }
    @Override public ResourceLocation getPrimaryKey() { return id; }
    @Override public ResourceLocation getId() { return id; }
    @Override public boolean hasComponents() { return false; }

    @Override
    protected Component computeDisplayName() {
        return Component.translatable("eotp_core.type." + source + "_eu");
    }

    @Override
    public CompoundTag toTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (this != SI) tag.putString(SOURCE, source);
        return tag;
    }

    @Override public void writeToPacket(RegistryFriendlyByteBuf buf) { buf.writeByte(wireId); }
    @Override public void addDrops(long amount, List<ItemStack> drops, Level level, BlockPos pos) {}
    @Override public boolean equals(Object other) { return this == other; }
    @Override public int hashCode() { return id.hashCode(); }
}
