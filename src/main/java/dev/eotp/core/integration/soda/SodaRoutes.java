package dev.eotp.core.integration.soda;

import java.util.HashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/** Stable pairs, keyed by the bottom-west/north cell, not by player. From two dimensions
 * at the same X/Z each party gets a separate return aperture. */
final class SodaRoutes extends SavedData {
    record Address(ResourceKey<Level> dimension, BlockPos pos) {
        Address { pos=pos.immutable(); }
        boolean soda() { return dimension.equals(SodaRealm.KEY); }
    }
    private static final Factory<SodaRoutes> FACTORY = new Factory<>(SodaRoutes::new, SodaRoutes::load);
    private final Map<Address,Address> targets = new HashMap<>();
    static SodaRoutes of(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY,"eotp_core_soda_gates");
    }
    @Nullable Address target(Address endpoint) { return targets.get(endpoint); }
    void pair(Address a,Address b) {
        if (a.soda()==b.soda()) throw new IllegalArgumentException("Expected one soda endpoint");
        if (b.equals(targets.get(a)) && a.equals(targets.get(b))) return;
        remove(a); remove(b);
        targets.put(a,b); targets.put(b,a);
        setDirty();
    }
    private void remove(Address endpoint) {
        Address match=targets.remove(endpoint);
        if (match!=null) targets.remove(match,endpoint);
    }
    private static SodaRoutes load(CompoundTag root, HolderLookup.Provider registries) {
        var routes = new SodaRoutes();
        var list = root.getList("Gates", Tag.TAG_COMPOUND);
        for (int i=0; i<list.size(); i++) {
            var tag=list.getCompound(i);
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("OriginDimension"));
            if (id==null || id.equals(SodaRealm.KEY.location()) || !tag.contains("Origin",Tag.TAG_LONG)
                    || !tag.contains("Soda",Tag.TAG_LONG)) continue;
            routes.pair(new Address(ResourceKey.create(Registries.DIMENSION,id),BlockPos.of(tag.getLong("Origin"))),
                    new Address(SodaRealm.KEY,BlockPos.of(tag.getLong("Soda"))));
        }
        routes.setDirty(false);
        return routes;
    }
    @Override public CompoundTag save(CompoundTag root, HolderLookup.Provider registries) {
        var list=new ListTag();
        targets.forEach((a,b) -> {
            if (a.soda()) return;
            var tag=new CompoundTag();
            tag.putString("OriginDimension",a.dimension().location().toString());
            tag.putLong("Origin",a.pos().asLong());
            tag.putLong("Soda",b.pos().asLong());
            list.add(tag);
        });
        root.put("Gates",list);
        return root;
    }
}
