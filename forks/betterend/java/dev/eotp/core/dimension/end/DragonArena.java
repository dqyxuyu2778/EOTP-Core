package dev.eotp.core.dimension.end;

import java.util.function.IntSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.neoforged.fml.ModList;

public final class DragonArena extends SavedData {
    private static final Factory<DragonArena> FACTORY = new Factory<>(DragonArena::new,
            (tag,lookups) -> new DragonArena(tag.copy()));
    private final CompoundTag heights;
    private DragonArena() { this(new CompoundTag()); }
    private DragonArena(CompoundTag heights) { this.heights = heights; }
    public static boolean enabled(ServerLevelAccessor world) {
        return world.getLevel().dimension().equals(Level.END) && !ModList.get().isLoaded("betterend")
                && world.getLevel().getServer().getResourceManager().getResource(
                        ResourceLocation.parse("betterend:structure/betterend/portal/end_portal_inactive.nbt")).isPresent();
    }
    public static DragonArena data(ServerLevel level) {
        var storage=level.getDataStorage();
        synchronized (storage) { return storage.computeIfAbsent(FACTORY, "eotp_betterend_dragon_arena"); }
    }
    private synchronized int remember(String key, IntSupplier initial) {
        if (!heights.contains(key)) {
            heights.putInt(key,initial.getAsInt());
            setDirty();
        }
        return heights.getInt(key);
    }
    public static int spikeGround(ServerLevelAccessor world,int x,int z) {
        return data(world.getLevel()).remember("pillar_"+x+"_"+z,
                () -> world.getChunk(x>>4,z>>4).getHeight(Heightmap.Types.WORLD_SURFACE,x&15,z&15));
    }
    public static BlockPos podium(ServerLevelAccessor world) {
        return new BlockPos(0,data(world.getLevel()).remember("podium", () -> world.getHeight(Heightmap.Types.WORLD_SURFACE,0,0)),0);
    }
    public static StructureTemplate template(ServerLevelAccessor world,String path) {
        return world.getLevel().getStructureManager().get(ResourceLocation.parse("betterend:betterend/"+path)).orElseThrow();
    }
    @Override public synchronized CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        return tag.merge(heights);
    }
}
