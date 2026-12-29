package dev.eotp.core.compat.aurora;

import appeng.api.stacks.AEKey;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.compat.aurora.ae.SourceKeyFactory;
import gripe._90.arseng.me.key.SourceKey;
import net.minecraft.resources.ResourceLocation;

public final class AuroraKeys {
    public static final ResourceLocation ID = SpecialSource.AURORIAN.id;
    public static final SourceKey AURORA = SourceKeyFactory.eotp$newKey();
    public static final SourceKey STEAM = SourceKeyFactory.eotp$newKey();
    public static final SourceKey DRAGON = SourceKeyFactory.eotp$newKey();
    public static final SourceKey BUBBLE = SourceKeyFactory.eotp$newKey();
    public static final SourceKey FERMENTATION = SourceKeyFactory.eotp$newKey();
    public static final SourceKey CELEBRATION = SourceKeyFactory.eotp$newKey();
    public static final SourceKey RADIATION = SourceKeyFactory.eotp$newKey();
    public static final SourceKey CREEPONIA = SourceKeyFactory.eotp$newKey();
    private static final class Extensions {
        static final java.util.IdentityHashMap<SpecialSource,SourceKey> KEYS = new java.util.IdentityHashMap<>();
        static final java.util.IdentityHashMap<SourceKey,SpecialSource> TYPES = new java.util.IdentityHashMap<>();
        static {
            for (var type:SpecialSource.all()) if (type.custom()) {
                SourceKey key = SourceKeyFactory.eotp$newKey();
                KEYS.put(type,key);
                TYPES.put(key,type);
            }
        }
    }
    public static final String SOURCE_TAG = "eotp_source";
    private static final Codec<ResourceLocation> CUSTOM = ResourceLocation.CODEC.validate(id -> {
        var source=SpecialSource.byId(id);
        return source!=null && source.custom() ? com.mojang.serialization.DataResult.success(id)
                : com.mojang.serialization.DataResult.error(()->"Unknown custom source key " + id);
    });
    private static java.util.Optional<ResourceLocation> customId(SourceKey k) {
        var type = kind(k);
        return type != null && type.custom() ? java.util.Optional.of(type.id) : java.util.Optional.empty();
    }
    public static final MapCodec<SourceKey> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        Codec.BOOL.optionalFieldOf("aurorian", false).forGetter((SourceKey k) -> k == AURORA),
        Codec.BOOL.optionalFieldOf("steam", false).forGetter((SourceKey k) -> k == STEAM),
        Codec.BOOL.optionalFieldOf("dragon_breath", false).forGetter((SourceKey k) -> k == DRAGON),
        Codec.BOOL.optionalFieldOf("bubble", false).forGetter((SourceKey k) -> k == BUBBLE),
        Codec.BOOL.optionalFieldOf("fermentation", false).forGetter((SourceKey k) -> k == FERMENTATION),
        Codec.BOOL.optionalFieldOf("celebration", false).forGetter((SourceKey k) -> k == CELEBRATION),
        Codec.BOOL.optionalFieldOf("radiation", false).forGetter((SourceKey k) -> k == RADIATION),
        Codec.BOOL.optionalFieldOf("creeponia", false).forGetter((SourceKey k) -> k == CREEPONIA),
        CUSTOM.optionalFieldOf(SOURCE_TAG).forGetter(AuroraKeys::customId)
    ).apply(i, (aurora, steam, dragon, bubble, fermentation, celebration, radiation, creeponia, custom) -> custom.isPresent() ? key(SpecialSource.byId(custom.get())) : creeponia ? CREEPONIA : radiation ? RADIATION : celebration ? CELEBRATION : fermentation ? FERMENTATION : bubble ? BUBBLE : dragon ? DRAGON : steam ? STEAM : aurora ? AURORA : SourceKey.KEY));

    public static SpecialSource kind(AEKey key) {
        if (key == FERMENTATION) return SpecialSource.FERMENTATION;
        if (key == CELEBRATION) return SpecialSource.CELEBRATION;
        if (key == RADIATION) return SpecialSource.RADIATION;
        if (key == CREEPONIA) return SpecialSource.CREEPONIA;
        if (key == BUBBLE) return SpecialSource.BUBBLE;
        if (key == DRAGON) return SpecialSource.DRAGON;
        if (key == STEAM) return SpecialSource.STEAM;
        if (key == AURORA) return SpecialSource.AURORIAN;
        if (key == SourceKey.KEY || !(key instanceof SourceKey) || !SpecialSources.frozen()) return null;
        return Extensions.TYPES.get(key);
    }
    public static SourceKey key(SpecialSource kind) {
        if (kind == SpecialSource.FERMENTATION) return FERMENTATION;
        if (kind == SpecialSource.CELEBRATION) return CELEBRATION;
        if (kind == SpecialSource.RADIATION) return RADIATION;
        if (kind == SpecialSource.CREEPONIA) return CREEPONIA;
        if (kind == SpecialSource.BUBBLE) return BUBBLE;
        if (kind == SpecialSource.DRAGON) return DRAGON;
        if (kind == SpecialSource.STEAM) return STEAM;
        if (kind == SpecialSource.AURORIAN) return AURORA;
        if (kind == null) return SourceKey.KEY;
        if (!SpecialSources.frozen()) throw new IllegalStateException("Custom source keys not registered yet");
        return java.util.Objects.requireNonNull(Extensions.KEYS.get(kind), "Unregistered source key");
    }
    public static SourceKey byId(ResourceLocation id) {
        var kind = SpecialSource.byId(id);
        if (kind != null) return key(kind);
        return SourceKey.KEY.getId().equals(id) ? SourceKey.KEY : null;
    }
    private AuroraKeys() {}
}
