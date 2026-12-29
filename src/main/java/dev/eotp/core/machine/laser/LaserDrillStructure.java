package dev.eotp.core.machine.laser;

import com.google.gson.Gson;
import com.hollingsworth.arsnouveau.common.block.tile.MobJarTile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class LaserDrillStructure {
    public record Part(BlockPos offset, Block block) {}
    private record Layout(List<List<String>> layers, Map<String,String> palette) {}
    public static final TagKey<Block> GLASS = TagKey.create(Registries.BLOCK,ResourceLocation.parse("c:glass_blocks"));
    private record Shape(List<Part> parts, BlockPos target, BlockPos lens, BlockPos tank, List<BlockPos> clearance) {}
    private static final class Blueprint {
        static final Shape SHAPE=load();
    }
    private static Shape load() {
        try(var in=new InputStreamReader(Objects.requireNonNull(LaserDrillStructure.class.getResourceAsStream(
                "/data/eotp_core/multiblocks/fluid_laser_drill.json")),StandardCharsets.UTF_8)) {
            Layout design=new Gson().fromJson(in,Layout.class);
            List<Part> parts=new ArrayList<>();
            BlockPos target=null,lens=null,tank=null;
            List<BlockPos> clearance=new ArrayList<>();
            for(int y=0;y<design.layers.size();y++) {
                var rows=design.layers.get(y);
                for(int z=0;z<rows.size();z++) for(int x=0;x<rows.get(z).length();x++) {
                    char key=rows.get(z).charAt(x);
                    var pos=new BlockPos(x-2,y,z);
                    switch(key) {
                        case '.' -> {}
                        case 'T' -> target=pos;
                        case 'L' -> {
                            if(!("#"+GLASS.location()).equals(design.palette.get("L")))throw new IllegalArgumentException("Invalid laser drill lens palette");
                            lens=pos;
                            parts.add(new Part(pos,Blocks.GLASS));
                        }
                        case 'A' -> clearance.add(pos);
                        default -> {
                            var id=ResourceLocation.parse(design.palette.get(String.valueOf(key)));
                            var block=BuiltInRegistries.BLOCK.getOptional(id).orElseThrow(()->new IllegalStateException("Missing laser drill part "+id));
                            if(key=='R')tank=pos;
                            parts.add(new Part(pos,block));
                        }
                    }
                }
            }
            return new Shape(List.copyOf(parts),Objects.requireNonNull(target),Objects.requireNonNull(lens),Objects.requireNonNull(tank),List.copyOf(clearance));
        } catch(java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
    }
    public static List<Part> parts(){return Blueprint.SHAPE.parts();}
    public static boolean isLensOffset(BlockPos offset) { return Blueprint.SHAPE.lens.equals(offset); }

    static BlockPos worldPos(BlockPos wall, BlockPos offset, int turn) {
        int x=offset.getX()+2, z=offset.getZ(), y=offset.getY()-1;
        return switch (turn) {
            case 1 -> wall.offset(4-z,y,x);
            case 2 -> wall.offset(4-x,y,4-z);
            case 3 -> wall.offset(z,y,4-x);
            default -> wall.offset(x,y,z);
        };
    }
    static BlockPos target(BlockPos wall) { return worldPos(wall,Blueprint.SHAPE.target,0); }
    static BlockPos lensPos(BlockPos wall) { return worldPos(wall,Blueprint.SHAPE.lens,0); }
    static BlockPos tankPos(BlockPos wall,int turn) {
        return worldPos(wall,Blueprint.SHAPE.tank,turn);
    }
    static net.minecraft.world.level.block.state.BlockState lensState(Level level,BlockPos anchor) {
        var pos=lensPos(anchor);
        if(level.getBlockEntity(pos) instanceof DrillPart.Member member && member.belongsTo(anchor) && member.original!=null)
            return member.original;
        return level.getBlockState(pos);
    }
    static boolean retained(Part part, BlockPos where, BlockPos anchor) {
        return where.equals(anchor);
    }
    static boolean formed(Level level, BlockPos wall, int turn, boolean linked) {
        if (!level.hasChunksAt(wall,wall.offset(4,0,4))) return false;
        for (var part : parts()) {
            var pos = worldPos(wall,part.offset,turn);
            if (linked && !retained(part,pos,wall)) {
                if (!(level.getBlockEntity(pos) instanceof DrillPart.Member member) || !member.belongsTo(wall)
                        || member.original==null || (isLensOffset(part.offset) ? !member.original.is(GLASS) : !member.original.is(part.block))) return false;
            } else {
                var state=level.getBlockState(pos);
                if (isLensOffset(part.offset) ? !state.is(GLASS) : !state.is(part.block)) return false;
            }
        }
        for (var air : Blueprint.SHAPE.clearance)
            if (!level.isEmptyBlock(worldPos(wall,air,turn))) return false;
        var seat=target(wall);
        return level.isEmptyBlock(seat) || level.getBlockEntity(seat) instanceof MobJarTile;
    }

    static DrillEntity owner(Level level, BlockPos pillar) {
        for (int y = 0; y < 5; y++) {
            for (int x = 0; x <= 4; x += 4) {
                for (int z = 0; z <= 4; z += 4) {
                    var candidate = pillar.offset(-x, -y, -z);
                    if (level.hasChunkAt(candidate) && level.getBlockEntity(candidate) instanceof DrillEntity drill
                            && drill.opticsFormed) return drill;
                }
            }
        }
        return null;
    }

    static final net.minecraft.resources.ResourceKey<Block> CASING = net.minecraft.resources.ResourceKey.create(
            Registries.BLOCK, ResourceLocation.parse("kubejs:steeleaf_machine_casing"));

    static boolean possibleOwner(Level level, BlockPos p) {
        return level.getBlockState(p.below()).is(CASING)
                && level.hasChunkAt(p.east(4)) && level.hasChunkAt(p.south(4))
                && level.hasChunkAt(p.offset(4, 0, 4))
                && level.getBlockState(p.east(4)).is(FluidLaserDrill.PILLAR.get())
                && level.getBlockState(p.south(4)).is(FluidLaserDrill.PILLAR.get());
    }
    record Target(Entity entity,boolean jar) {}
    static Target findTarget(Level level,BlockPos seat) {
        if(level.getBlockEntity(seat) instanceof MobJarTile jar) {
            Entity e=jar.getEntity();
            return e==null?null:new Target(e,true);
        }
        var center=Vec3.atBottomCenterOf(seat);
        Mob nearest = null;
        double distance = Double.POSITIVE_INFINITY;
        for (var mob : level.getEntitiesOfClass(Mob.class, new AABB(seat).expandTowards(0,1,0), Mob::isAlive)) {
            double d = mob.distanceToSqr(center);
            int order = Double.compare(d, distance);
            if (nearest == null || order < 0 || order == 0 && mob.getId() < nearest.getId()) {
                nearest = mob;
                distance = d;
            }
        }
        return nearest == null ? null : new Target(nearest, false);
    }
}
