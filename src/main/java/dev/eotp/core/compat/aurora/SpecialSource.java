package dev.eotp.core.compat.aurora;

import dev.eotp.core.EOTPCore;
import java.util.*;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Canonical, immutable type identity. Startup extensions follow the eight legacy wire IDs. */
public final class SpecialSource {
    public static final SpecialSource AURORIAN = new SpecialSource("aurorian", 1, 0x68d5c3, () -> AuroraLink.AMOUNT.get(), () -> EOTPCore.AURORIAN_TRANSFER.get());
    public static final SpecialSource STEAM = new SpecialSource("steam", 2, 0xb0cccf, () -> AuroraLink.STEAM_AMOUNT.get(), () -> EOTPCore.STEAM_TRANSFER.get());
    public static final SpecialSource DRAGON = new SpecialSource("dragon_breath", 3, 0xbf3d55, () -> AuroraLink.DRAGON_AMOUNT.get(), () -> EOTPCore.DRAGON_SOURCE_TRANSFER.get());
    public static final SpecialSource BUBBLE = new SpecialSource("bubble", 4, 0xf892d2, () -> AuroraLink.BUBBLE_AMOUNT.get(), () -> EOTPCore.BUBBLE_SOURCE_TRANSFER.get());
    public static final SpecialSource FERMENTATION = new SpecialSource("fermentation", 5, 0xda6339, () -> AuroraLink.FERMENTATION_AMOUNT.get(), () -> EOTPCore.FERMENTATION_SOURCE_TRANSFER.get());
    public static final SpecialSource CELEBRATION = new SpecialSource("celebration", 6, 0xff6349, () -> AuroraLink.CELEBRATION_AMOUNT.get(), () -> EOTPCore.CELEBRATION_SOURCE_TRANSFER.get());
    public static final SpecialSource RADIATION = new SpecialSource("radiation", 7, 0x609e3c, () -> AuroraLink.RADIATION_AMOUNT.get(), () -> EOTPCore.RADIATION_SOURCE_TRANSFER.get());
    public static final SpecialSource CREEPONIA = new SpecialSource("creeponia", 8, 0x327627, () -> AuroraLink.CREEPONIA_AMOUNT.get(), () -> EOTPCore.CREEPONIA_SOURCE_TRANSFER.get());
    static final List<SpecialSource> BUILTINS = List.of(AURORIAN,STEAM,DRAGON,BUBBLE,FERMENTATION,CELEBRATION,RADIATION,CREEPONIA);

    public final ResourceLocation id;
    public final int jarState;
    private final String translation, saved, legacy;
    private final int rgb;
    private final SourceDefinition definition;
    private final ResourceLocation texture, icon;
    private final Supplier<DataComponentType<Long>> component;
    private final Supplier<SimpleParticleType> particle;

    private SpecialSource(String name, int index, int tint, Supplier<DataComponentType<Long>> amount, Supplier<SimpleParticleType> transfer) {
        id = ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID,name + "_source");
        legacy = name;
        definition = null;
        jarState = index;
        translation = "eotp_core." + id.getPath();
        saved = "eotp_" + id.getPath();
        rgb = tint;
        texture = id.withPrefix("block/");
        icon = id.withPrefix("item/");
        component = amount;
        particle = transfer;
    }
    SpecialSource(SourceDefinition d, int state, Supplier<DataComponentType<Long>> amount, Supplier<SimpleParticleType> transfer) {
        id = d.id();
        legacy = null;
        definition = d;
        jarState = state;
        translation = "source." + id.getNamespace() + "." + id.getPath();
        saved = "eotp_source/" + id;
        rgb = d.color();
        texture = d.texture() == null ? ResourceLocation.fromNamespaceAndPath(EOTPCore.MOD_ID,"block/" + assetPath()) : d.texture();
        icon = d.icon() == null ? texture : d.icon();
        component = amount;
        particle = transfer;
    }
    public static List<SpecialSource> all() { return SpecialSources.catalog().types(); }
    public static SpecialSource[] values() { return all().toArray(SpecialSource[]::new); }
    /** Old script names remain readable. Custom names are their unique, qualified IDs. */
    public String name() {
        if (this == DRAGON) return "DRAGON";
        return custom() ? id.toString() : legacy.toUpperCase(java.util.Locale.ROOT);
    }
    public static SpecialSource valueOf(String name) {
        for (var type : all()) if (type.name().equals(name)) return type;
        throw new IllegalArgumentException("Unknown special source " + name);
    }
    public static SpecialSource byState(int state) {
        var types = all();
        return state > 0 && state <= types.size() ? types.get(state - 1) : null;
    }
    public static SpecialSource byId(ResourceLocation id) { return id == null ? null : SpecialSources.catalog().byId().get(id); }
    public static int maxJarState() { return all().size(); }
    public static int typeCountIncludingOrdinary() { return maxJarState() + 1; }
    public static SpecialSource in(net.minecraft.world.item.ItemStack stack) {
        for (var kind : all()) if (stack.getOrDefault(kind.amountComponent(), 0L) > 0) return kind;
        return null;
    }

    public void showTransfer(Level level, BlockPos from, BlockPos to) {
        if (!(level instanceof ServerLevel server) || from.equals(to)) return;
        // Zero count transmits an exact destination vector to the client particle factory.
        server.sendParticles(transfer(), from.getX()+.5,from.getY()+.5,from.getZ()+.5,0,
                to.getX()-from.getX(),to.getY()-from.getY(),to.getZ()-from.getZ(),1);
    }
    public DataComponentType<Long> amountComponent() { return component.get(); }
    public SimpleParticleType transfer() { return particle.get(); }
    public String translationKey() { return translation; }
    public String saveKey() { return saved; }
    public String legacyName() { return legacy; }
    public int color() { return rgb; }
    public ResourceLocation texture() { return texture; }
    public ResourceLocation icon() { return icon; }
    public String assetPath() { return "special_source/" + id.getNamespace() + "/" + id.getPath(); }
    public boolean custom() { return definition != null; }
    public SourceDefinition definition() { return definition; }
    @Override public String toString() { return id.toString(); }
}
