package dev.eotp.core.machine.hybrid;

import dev.eotp.core.machine.processing.WorkCycle;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;

/** The saved bill is tied to a recipe snapshot and to the exact occupied pedestals at start. */
final class HybridJob {
    final ResourceLocation id;
    final List<BlockPos> stations;
    private final Tag snapshot;
    private final long[] remaining;
    private HybridRecipe checked;
    final NativeInfusion ordinary;
    private final WorkCycle delivery = new WorkCycle();

    private HybridJob(ResourceLocation id, List<BlockPos> stations, Tag snapshot, long[] remaining, int streamed) {
        this(id,stations,snapshot,remaining,streamed,null);
    }

    private HybridJob(ResourceLocation id, List<BlockPos> stations, Tag snapshot, long[] remaining, int streamed, NativeInfusion ordinary) {
        this.ordinary = ordinary;
        this.id = id;
        this.stations = List.copyOf(stations);
        this.snapshot = snapshot;
        this.remaining = remaining;
        delivery.restore(streamed);
    }

    static HybridJob ordinary(ResourceLocation id, List<BlockPos> stations, NativeInfusion work) {
        return new HybridJob(id,stations,new CompoundTag(),new long[0],0,Objects.requireNonNull(work));
    }

    private static Tag encode(HybridRecipe recipe, HolderLookup.Provider regs) {
        return HybridRecipe.CODEC.codec().encodeStart(regs.createSerializationContext(NbtOps.INSTANCE),recipe).getOrThrow();
    }

    static HybridJob start(ResourceLocation id, HybridRecipe recipe, List<BlockPos> stations, float multiplier,
                           HolderLookup.Provider regs) {
        long[] bill = recipe.costs().stream().mapToLong(cost -> cost.kind()==HybridCost.Kind.ASPECT
                ? (int)(cost.amount()*Math.max(0.5f,multiplier)) : cost.units(cost.amount())).toArray();
        var job = new HybridJob(id,stations,encode(recipe,regs),bill,0);
        job.checked = recipe;
        return job;
    }

    boolean matches(HybridRecipe recipe, HolderLookup.Provider regs) {
        if (ordinary!=null) return false;
        if (checked == recipe) return true;
        if (remaining.length != recipe.costs().size() || !snapshot.equals(encode(recipe,regs))) return false;
        for (int i=0;i<remaining.length;i++) {
            HybridCost cost = recipe.costs().get(i);
            if (remaining[i] < 0 || (cost.kind() != HybridCost.Kind.ASPECT && remaining[i]>cost.units(cost.amount()))) return false;
        }
        checked = recipe;
        return true;
    }

    int streamed() { return delivery.ticks(); }
    boolean hasNextStand() { return streamed() < stations.size(); }
    BlockPos nextStand() {
        if (!hasNextStand()) throw new IllegalStateException("All pedestals already delivered");
        var position = stations.get(streamed());
        delivery.advance(stations.size(), 1);
        return position;
    }
    int next() {
        for (int i=0;i<remaining.length;i++) if (remaining[i] > 0) return i;
        return -1;
    }

    long due(int index) { return remaining[index]; }
    void paid(int index, long units) {
        if (units<=0 || units>remaining[index]) throw new IllegalStateException("Invalid hybrid payment");
        remaining[index] -= units;
    }

    CompoundTag save(HolderLookup.Provider regs) {
        CompoundTag data = new CompoundTag();
        data.putString("Id",id.toString());
        if (ordinary!=null) data.put("Thaumaturge",ordinary.save(regs));
        else data.put("Recipe",snapshot.copy());
        data.putLongArray("Stations",stations.stream().mapToLong(BlockPos::asLong).toArray());
        data.putLongArray("Due",remaining.clone());
        data.putInt("Streamed",streamed());
        return data;
    }

    static HybridJob load(CompoundTag tag, BlockPos origin, HolderLookup.Provider regs) {
        var id = ResourceLocation.tryParse(tag.getString("Id"));
        long[] pos = tag.getLongArray("Stations");
        int streamed = tag.getInt("Streamed");
        boolean isNative = tag.contains("Thaumaturge",Tag.TAG_COMPOUND);
        if (id == null || isNative==tag.contains("Recipe",Tag.TAG_COMPOUND) || !tag.contains("Due",Tag.TAG_LONG_ARRAY)
                || pos.length>(isNative ? (17*17-1)*11 : 12) || streamed < 0 || streamed>pos.length
                || Arrays.stream(pos).distinct().count()!=pos.length) return null;
        var stations = Arrays.stream(pos).mapToObj(BlockPos::of).toList();
        if (!stations.stream().allMatch(p -> inRange(origin,p))) return null;
        if (isNative) {
            if (tag.getLongArray("Due").length!=0) return null;
            var work = NativeInfusion.load(tag.getCompound("Thaumaturge"),pos.length,regs);
            return work==null ? null : new HybridJob(id,stations,new CompoundTag(),new long[0],streamed,work);
        }
        return new HybridJob(id,stations,tag.get("Recipe").copy(),tag.getLongArray("Due").clone(),streamed);
    }

    // The native matrix scans dx,dz in [-8,8] and subtracts [-3,7] from its height.
    static boolean inRange(BlockPos origin, BlockPos pos) {
        int y = pos.getY()-origin.getY();
        int xz = Math.max(Math.abs(pos.getX()-origin.getX()),Math.abs(pos.getZ()-origin.getZ()));
        return xz>=1 && xz<=8 && y>=-7 && y<=3;
    }
}
