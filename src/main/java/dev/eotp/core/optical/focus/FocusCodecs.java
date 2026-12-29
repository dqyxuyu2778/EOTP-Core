package dev.eotp.core.optical.focus;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.optical.LensTypes;
import io.netty.handler.codec.DecoderException;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.lpcamors.optical.recipes.FocusingRecipeParams;
import net.lpcamors.optical.recipes.FocusingRecipeParams.BeamTypeCondition;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Extends only Optical's focusing parameters. Create still encodes the native processing recipe. */
public final class FocusCodecs {
    private FocusCodecs() {}

    private static final StreamCodec<io.netty.buffer.ByteBuf, List<String>> IDS =
            ByteBufCodecs.stringUtf8(96).apply(ByteBufCodecs.list());

    static DataResult<List<String>> validate(List<String> ids, Predicate<String> known) {
        var seen = new HashSet<String>();
        for (String id : ids) {
            if (!known.test(id)) return DataResult.error(() -> "Unknown optical lens attribute: " + id);
            if (!seen.add(id)) return DataResult.error(() -> "Duplicate optical lens attribute: " + id);
        }
        return DataResult.success(List.copyOf(ids));
    }

    private static boolean known(String id) {
        return LensTypes.byAttribute(id) != null;
    }

    public static MapCodec<FocusingRecipeParams> json(MapCodec<FocusingRecipeParams> base) {
        var requirements = Codec.STRING.listOf().validate(ids -> validate(ids, FocusCodecs::known))
                .optionalFieldOf("attributes", List.of());
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                base.forGetter(Function.identity()),
                requirements.forGetter((FocusingRecipeParams params) -> FocusAttributes.of(params))
        ).apply(instance, FocusCodecs::attach));
    }

    private static FocusingRecipeParams attach(FocusingRecipeParams params, List<String> ids) {
        ((FocusAttributes) params).eotp$attributes(ids);
        return params;
    }

    public static StreamCodec<RegistryFriendlyByteBuf, FocusingRecipeParams> network(
            StreamCodec<RegistryFriendlyByteBuf, FocusingRecipeParams> base) {
        return StreamCodec.of((buf, params) -> {
            base.encode(buf, params);
            var ids = FocusAttributes.of(params);
            IDS.encode(buf, ids);
            // Optical 0.4.2's base stream codec omits the mode. Only opt-in recipes need the extra value.
            if (!ids.isEmpty()) buf.writeVarInt(params.condition.getId());
        }, buf -> {
            var params = base.decode(buf);
            var ids = IDS.decode(buf);
            if (!ids.isEmpty()) {
                int mode = buf.readVarInt();
                if (mode < 0 || mode >= BeamTypeCondition.values().length)
                    throw new DecoderException("Invalid focusing beam mode " + mode);
                params.condition = BeamTypeCondition.values()[mode];
                ids = validate(ids, FocusCodecs::known).getOrThrow(DecoderException::new);
            }
            return attach(params, ids);
        });
    }
}
