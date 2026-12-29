package dev.eotp.core.integration.stardust;

import java.util.*;
import java.util.function.IntSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Shared server and JEI recipe constants. All crystal changes commit as one batch. */
public final class CrystalCycle {
    public static final int RANGE=3, PERIOD=20, YIELD=100, SOURCE_ROLLS=20, SOURCE_PERCENT=100/SOURCE_ROLLS;
    public static final String FLUID="astralsorcery:liquid_starlight";
    public static final List<String> MATURE=List.of("eternal_starlight:red_starlight_crystal_cluster",
        "eternal_starlight:blue_starlight_crystal_cluster","eotp_core:crystal_cluster/black_sugar",
        "eotp_core:crystal_cluster/taro");
    public interface World {
        boolean roomFor(int n);
        boolean hasSource(BlockPos p);
        // Return null for unloaded or irrelevant positions, without requesting a chunk.
        String loadedMature(BlockPos p);
        // Recheck all four mature IDs + the source and commit together without drops.
        // If the commit fails, the caller must see neither a harvest nor a partial deposit.
        boolean commitBatch(List<BlockPos> roots,int amount);
        void consumeSourceIfUnchanged(BlockPos p);
    }
    public static final List<BlockPos> OFFSETS;
    static {
        List<BlockPos> a=new ArrayList<>();
        for (int x=-RANGE;x<=RANGE;x++) for (int y=-RANGE;y<=RANGE;y++) for (int z=-RANGE;z<=RANGE;z++) {
            if (x==0 && z==0 && (y==0 || y==-1)) continue;
            a.add(new BlockPos(x,y,z));
        }
        a.sort(Comparator.comparingInt(p->p.getX()*p.getX()+p.getY()*p.getY()+p.getZ()*p.getZ()));
        OFFSETS=List.copyOf(a);
    }
    public static boolean check(long elapsed,BlockPos at,World world,IntSupplier roll20){
        if(elapsed<PERIOD || elapsed%PERIOD!=0 || !world.roomFor(YIELD) || !world.hasSource(at.below()))return false;
        BlockPos[] slots=new BlockPos[MATURE.size()];int missing=slots.length;
        for(var delta:OFFSETS){
            var p=at.offset(delta); var id=world.loadedMature(p); if(id==null)continue;
            int k=MATURE.indexOf(id);if(k<0 || slots[k]!=null)continue;
            slots[k]=p;
            if(--missing==0)break;
        }
        if(missing!=0 || !world.commitBatch(List.of(slots),YIELD)) return false;
        if(roll20.getAsInt()==0)world.consumeSourceIfUnchanged(at.below());
        return true;
    }
    // Block events carry two unsigned bytes. Encode an ingredient index and a signed offset per event.
    static final int SOURCE_FLASH = 2;
    static int eventId(int i, int dy) { return ((i + 1) << 3) | (dy + RANGE); }
    static int eventParam(int dx, int dz) { return ((dx + RANGE) << 3) | (dz + RANGE); }
    static boolean validEvent(int id, int arg) {
        return id >= 8 && id < ((MATURE.size()+1) << 3) && arg >= 0
                && (id & 7) <= RANGE*2 && (arg >>> 3) <= RANGE*2 && (arg & 7) <= RANGE*2;
    }
    static BlockPos fromEvent(BlockPos origin, int id, int arg) {
        return origin.offset((arg >>> 3) - RANGE, (id & 7) - RANGE, (arg & 7) - RANGE);
    }

    static boolean commitAll(int count, java.util.function.IntPredicate apply,
                             java.util.function.IntConsumer restore, java.util.function.BooleanSupplier deposit) {
        int removed = 0;
        boolean committed = false;
        try {
            while (removed < count) {
                if (!apply.test(removed)) return false;
                removed++;
            }
            committed = deposit.getAsBoolean();
            return committed;
        } finally {
            if (!committed) while (removed > 0) restore.accept(--removed);
        }
    }

    public static Vec3 mote(Vec3 from,Vec3 to,int index,double age){
        double t=Math.max(0,Math.min(1,age/13)), f=t*t*(3-2*t);
        double peak=Math.sin(Math.PI*t);
        double sign=(index<2 ? 1:-1);
        var dir=to.subtract(from);
        var side=dir.cross(new Vec3(0,1,0)).normalize();
        if(side.lengthSqr()<1e-7)side=new Vec3(1,0,0);
        return from.add(dir.scale(f)).add(0,peak*(0.76+0.08*(index%2)),0)
              .add(side.scale(sign*peak*(0.27+0.18*Math.cos(Math.PI*t))));
    }
}
