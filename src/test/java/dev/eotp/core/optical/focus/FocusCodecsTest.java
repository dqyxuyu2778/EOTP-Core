package dev.eotp.core.optical.focus;

import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.optical.LensCatalog;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.Map;
import net.lpcamors.optical.recipes.FocusingRecipeParams;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FocusCodecsTest {
    @BeforeAll static void bootstrap() {
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static com.mojang.serialization.DynamicOps<com.google.gson.JsonElement> registryOps() {
        return RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY)
                .createSerializationContext(JsonOps.INSTANCE);
    }

    // The Gradle test worker does not apply Mixins. Use the same bridge that the Mixin adds to Optical.
    static class Params extends FocusingRecipeParams implements FocusAttributes {
        private List<String> fields = List.of();
        @Override public void eotp$attributes(List<String> ids) { fields = List.copyOf(ids); }
        @Override public List<String> eotp$attributes() { return fields; }
        static MapCodec<FocusingRecipeParams> baseCodec() {
            return RecordCodecBuilder.mapCodec(i -> i.group(
                    FocusingRecipeParams.<Params>codec(Params::new).forGetter(p -> (Params) p),
                    Codec.intRange(0, 4).optionalFieldOf("mode", 0).forGetter(p -> p.condition.getId())
            ).apply(i, (value, mode) -> value.condition(BeamTypeCondition.values()[mode])));
        }
        static StreamCodec<RegistryFriendlyByteBuf, FocusingRecipeParams> baseStream() {
            return FocusingRecipeParams.<Params>streamCodec(Params::new).map(p -> p, p -> (Params) p);
        }
    }

    @Test void registryValidationAndImmutability() {
        var known = Set.of(LensCatalog.ARCANA, LensCatalog.TRICOLOR, "pack:custom");
        var ids = new ArrayList<>(List.of("pack:custom", LensCatalog.ARCANA, LensCatalog.TRICOLOR));
        var result = FocusCodecs.validate(ids, known::contains).getOrThrow();
        ids.clear();
        assertEquals(3, result.size());
        assertThrows(UnsupportedOperationException.class, result::clear);
        assertTrue(FocusCodecs.validate(List.of("pack:unknown"), known::contains).error().isPresent());
        assertTrue(FocusCodecs.validate(List.of(LensCatalog.ARCANA, LensCatalog.ARCANA), known::contains).error().isPresent());
    }

    @Test void absentOrEmptyAttributesKeepNativeShape() {
        var codec = FocusCodecs.json(Params.baseCodec()).codec();
        for (String field : List.of("", ",\"attributes\":[]")) {
            var obj = JsonParser.parseString("{\"ingredients\":[{\"item\":\"minecraft:quartz\"}],\"mode\":2,\"results\":[{\"id\":\"minecraft:glass\"}]" + field + "}");
            var value = codec.parse(registryOps(), obj).getOrThrow();
            assertTrue(FocusAttributes.of(value).isEmpty());
            assertFalse(codec.encodeStart(registryOps(), value).getOrThrow().getAsJsonObject().has("attributes"));
        }
    }

    @Test void invalidAttributesNeverBecomeAnUnrestrictedRecipe() {
        var codec = FocusCodecs.json(Params.baseCodec()).codec();
        for (String field : List.of("\"pack:missing\"", "[\"pack:missing\"]", "{}", "[1]")) {
            var obj = JsonParser.parseString("{\"ingredients\":[],\"results\":[],\"attributes\":" + field + "}");
            assertTrue(codec.parse(registryOps(), obj).error().isPresent(), field);
        }
    }

    @Test void emptyNetworkExtensionLeavesNextRecordAligned() {
        var codec = FocusCodecs.network(Params.baseStream());
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            codec.encode(buf, new Params());
            buf.writeInt(81643);
            assertTrue(FocusAttributes.of(codec.decode(buf)).isEmpty());
            assertEquals(81643, buf.readInt());
            assertFalse(buf.isReadable());
        } finally { buf.release(); }
    }
}
