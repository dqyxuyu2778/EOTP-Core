package dev.eotp.core.integration.soda;

import dev.eotp.core.integration.soda.SodaRealm.Region;
import dev.eotp.core.integration.wood.PlantedCanopy;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import static dev.eotp.core.integration.soda.SodaRealm.Region.*;

/**
 * One decoration pass per chunk after vanilla surface building. Every attempt samples its
 * actual biome, including boundary chunks. No tickers, chunk tickets or cross-chunk searches.
 */
public final class SodaLandscapeFeature extends Feature<NoneFeatureConfiguration> {
    public SodaLandscapeFeature() { super(NoneFeatureConfiguration.CODEC); }
    private static final Direction[] HORIZONTAL={Direction.NORTH,Direction.SOUTH,Direction.WEST,Direction.EAST};

    private static BlockState block(String name) {
        var id=ResourceLocation.fromNamespaceAndPath("kubejs",name);
        return BuiltInRegistries.BLOCK.getOptional(id)
                .orElseThrow(()->new IllegalStateException("Missing soda material "+id)).defaultBlockState();
    }
    private static BlockState foliage(Region r) {
        return SodaRealm.flora(r,"leaves").defaultBlockState().setValue(LeavesBlock.PERSISTENT,true)
                .setValue(LeavesBlock.DISTANCE,1);
    }
    private record Palette(Region region, BlockState surface, BlockState deep, BlockState accent, BlockState light, BlockState core,
                           BlockState log, BlockState leaves, BlockState grass, BlockState flower, BlockState vine) {
        static Palette load(Region r) {
            return new Palette(r,block(r.ground),block(r.id+"_deep"),block(r.id+"_tone"),block(r.id+"_shine"),
                    r==ARCTIC ? block("arctic_frozen_core") : block(r.id+"_tone"),
                    SodaRealm.flora(r,"log").defaultBlockState(),foliage(r),
                    SodaRealm.flora(r,"grass").defaultBlockState(),SodaRealm.flora(r,"bloom").defaultBlockState(),
                    r==DEW?SodaRealm.flora(r,"vine").defaultBlockState():null);
        }
    }
    // Resolve KubeJS blocks after registries freeze, not when the feature type is registered.
    private static final class Palettes {
        static final Map<ResourceLocation,Palette> SODA;
        static final BlockState SODA_WATER=block("carbonated_water");
        static {
            Map<ResourceLocation,Palette> m=new HashMap<>();
            for (var r:Region.values()) m.put(ResourceLocation.fromNamespaceAndPath("eotp_core","soda/"+r.id),Palette.load(r));
            SODA=Map.copyOf(m);
        }
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        return new Land(ctx.level(),ctx.origin(),ctx.random()).decorate();
    }
    record Planted(Region region) implements FeatureConfiguration {
        static final Codec<Planted> CODEC = Codec.STRING.comapFlatMap(id -> {
            for (Region r : Region.values()) if (r.id.equals(id)) return DataResult.success(new Planted(r));
            return DataResult.error(() -> "Unknown soda tree " + id);
        }, (Planted p) -> p.region.id).fieldOf("region").codec();
    }

    static final class PlantedTree extends Feature<Planted> {
        PlantedTree() { super(Planted.CODEC); }
        @Override public boolean place(FeaturePlaceContext<Planted> ctx) {
            Region r = ctx.config().region();
            BlockState log = SodaRealm.flora(r, "log").defaultBlockState();
            BlockState leaves = foliage(r);
            var light = r == CREAM ? BuiltInRegistries.BLOCK.getOptional(
                    ResourceLocation.fromNamespaceAndPath("kubejs", "cream_shine")).map(Block::defaultBlockState).orElse(leaves) : leaves;
            var vine = r == DEW ? SodaRealm.flora(r, "vine").defaultBlockState() : leaves;
            // Growth must not initialize the surface / beverage palette in a world without KubeJS.
            var palette = new Palette(r, log, log, log, light, log, log, leaves, leaves, leaves, vine);
            var land = new Land(ctx.level(), ctx.origin(), ctx.random());
            land.planted = new PlantedCanopy(ctx.level(), ctx.origin());
            land.tree(ctx.origin(), palette);
            if (!land.planted.plant()) return false;
            for (var p : land.vines) if (ctx.level().getBlockState(p).isAir() && vine.canSurvive(ctx.level(), p))
                ctx.level().setBlock(p, vine, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            return true;
        }
    }

    private static final class Land {
        private PlantedCanopy planted;
        private final java.util.List<BlockPos> vines = new java.util.ArrayList<>();
        private final WorldGenLevel world;
        private final RandomSource rng;
        private final int x0,z0;
        private int changes;
        private Land(WorldGenLevel world,BlockPos origin,RandomSource rng) {
            this.world=world;this.rng=rng;
            this.x0=origin.getX()&~15;this.z0=origin.getZ()&~15;
        }
        private Palette at(BlockPos pos) {
            var key=world.getBiome(pos).unwrapKey();
            return key.isEmpty()?null:Palettes.SODA.get(key.get().location());
        }
        private BlockPos top(int x,int z) {
            return new BlockPos(x,world.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x,z),z);
        }
        private BlockPos pick() {return top(x0+rng.nextInt(16),z0+rng.nextInt(16));}
        private boolean inside(BlockPos p) {
            return p.getX()>=x0-16 && p.getX()<x0+32 && p.getZ()>=z0-16 && p.getZ()<z0+32
                    && p.getY()>=world.getMinBuildHeight() && p.getY()<world.getMaxBuildHeight();
        }
        private boolean empty(BlockPos p) {return inside(p) && (planted == null ? world.getBlockState(p).isAir() : planted.empty(p));}
        private boolean ground(BlockPos p) {return inside(p) && world.getBlockState(p).is(SodaRealm.GROUND);}
        private boolean water(BlockPos p) {return inside(p) && world.getBlockState(p).is(Palettes.SODA_WATER.getBlock());}
        private void set(BlockPos p,BlockState s) {
            if (planted != null) {
                if (planted.empty(p)) planted.add(p, s);
                return;
            }
            if (inside(p) && world.setBlock(p,s,Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE)) changes++;
        }
        private void fill(BlockPos p,BlockState s) {if (empty(p)) set(p,s);}
        private boolean chance(double p) {return rng.nextDouble()<p;}

        boolean decorate() {
            // Large silhouettes first, independent of the later tree or grass rolls.
            for(int i=0;i<3;i++) {
                var pos=pick(); var a=at(pos);
                if (a==null) continue;
                boolean land=ground(pos.below());
                switch (a.region) {
                    case SPRITE -> grotto(pos,a);
                    case RAMUNE -> {
                        if (chance(.15) && (land || water(pos.below())) && pos.getY()<71) marble(pos,a);
                    }
                    case ARCTIC -> {
                        if (chance(.36) && (land || water(pos.below()))) glacier(pos,a);
                    }
                    case DEW -> { if (land && chance(.32)) fall(pos,a); }
                    case JIANLI -> { if (i==0 && land && chance(.20)) arch(pos,a); }
                    case COLA -> {
                        if (land && pos.getY()<=67 && chance(.29)) boulder(pos,a.accent,1+rng.nextInt(2));
                    }
                    case CREAM -> { if (land && chance(.07)) boulder(pos,a.light,1); }
                    default -> {}
                }
            }
            for (int i=0;i<4;i++) {
                var pos=pick();var a=at(pos);
                if (a==null || !ground(pos.below())) continue;
                double rate=switch(a.region) {
                    case COLA -> .39;
                    case RAMUNE -> .21;
                    case CREAM -> .32;
                    case JIANLI -> .21;
                    case ARCTIC -> .035;
                    case SPRITE -> .20;
                    case FANTA -> pos.getY()<=70?.40:.075;
                    case DEW -> .49;
                    case KVASS -> .17;
                };
                if (chance(rate)) tree(pos,a);
            }
            // Patch centres are sparse. Malt ears form contiguous fields instead of a grid.
            for(int i=0;i<6;i++) {
                BlockPos p=pick();var a=at(p);
                if (a==null) continue;
                int rolls = switch (a.region) {
                    case KVASS -> 21;
                    case DEW,COLA,CREAM -> 6;
                    case RAMUNE,SPRITE -> 5;
                    case FANTA -> p.getY()<71 ? 4:2;
                    default -> 2;
                };
                int r=a.region==KVASS?4:3;
                for (int j=0;j<rolls;j++) {
                    int x=p.getX()+rng.nextInt(2*r+1)-r,z=p.getZ()+rng.nextInt(2*r+1)-r;
                    var b=top(x,z);
                    if (!ground(b.below()) || !empty(b) || at(b)!=a) continue;
                    fill(b,chance(a.region==KVASS?.72:.25)?a.flower:a.grass);
                }
            }
            return changes>0;
        }

        private void boulder(BlockPos pos,BlockState material,int r) {
            if (!ground(pos.below())) return;
            for(int i=-r;i<=r;i++) for(int j=-r;j<=r;j++) for(int h=-r;h<=r;h++)
                if (i*i+j*j+h*h<=r*r) fill(pos.offset(i,h,j),material);
        }
        private void marble(BlockPos base,Palette a) {
            int radius=2+rng.nextInt(4);
            if (water(base.below())) {
                var bottom=base.below();
                while (water(bottom) && bottom.getY()>base.getY()-6) bottom=bottom.below();
                if (!ground(bottom)) return;
                base=bottom.above();
            }
            var c=base.above(radius-1);
            for(int dx=-radius;dx<=radius;dx++) for(int dz=-radius;dz<=radius;dz++) for(int dy=-radius;dy<=radius;dy++){
                if (dx*dx+dy*dy+dz*dz>radius*radius+.4) continue;
                var p=c.offset(dx,dy,dz);
                if (!empty(p) && !water(p)) continue;
                boolean glint=(dx+radius*.4)*(dx+radius*.4)+(dy-radius*.48)*(dy-radius*.48)<radius*radius*.12 && dz<0;
                BlockState state=glint?a.light:dy<-.55*radius?a.deep:dy<-.22*radius || dx>radius*.62?a.accent:a.surface;
                set(p,state);
            }
        }

        private void glacier(BlockPos base,Palette a) {
            int height=7+rng.nextInt(18);
            int radius=height>18?4:height>11?3:2;
            for (int x=-radius;x<=radius;x++) for(int z=-radius;z<=radius;z++) {
                double r=Math.sqrt(x*x+z*z)/radius;
                if (r>1) continue;
                int h=(int)(height*(1-r*.68)+rng.nextInt(3));
                BlockPos p=base.offset(x,0,z);
                for(int j=-6;j<h;j++) {
                    var q=p.above(j);
                    if (!empty(q) && !water(q)) continue;
                    boolean seam=(j+x+2*z+65)%12==0 || (Math.abs(x+z)==0 && j<height*.68);
                    set(q,j>=h-2?a.light:seam && j>0?a.core:r>.72?a.accent:a.surface);
                }
            }
        }

        private void needle(BlockPos base,Palette a,boolean down,int length) {
            var dir=down?Direction.DOWN:Direction.UP;
            BlockPos p=base;
            for (int i=0;i<length && empty(p);i++,p=p.relative(dir)) {
                set(p,i>=length-2 || i%4!=1 ? a.light:a.accent);
                if (i<length/3 && length>6) for(var d:HORIZONTAL) fill(p.relative(d),i==0?a.accent:a.light);
            }
        }
        private void grotto(BlockPos pos,Palette a) {
            // Search from the open chamber at river level; both the downward and the
            // upward growths require real stone support.
            int x=pos.getX(),z=pos.getZ();
            for (int k=0;k<4;k++) {
                var p=new BlockPos(x+rng.nextInt(9)-4,65,z+rng.nextInt(9)-4);
                if (!empty(p) || at(p)!=a) continue;
                var ceil=p;
                while (ceil.getY()<99 && empty(ceil)) ceil=ceil.above();
                if (ground(ceil) && ceil.getY()>=72)
                    needle(ceil.below(),a,true,Math.min(ceil.getY()-65,3+rng.nextInt(10)));
                var foot=p;
                while (foot.getY()>59 && (empty(foot)||water(foot))) foot=foot.below();
                if (ground(foot) && chance(.68)) {
                    if (empty(foot.above())) needle(foot.above(),a,false,2+rng.nextInt(6));
                    else if (water(foot.above())) {
                        for (int i=1;i<=6 && water(foot.above(i));i++) set(foot.above(i),a.accent);
                        var tip=foot.above();while (tip.getY()<65 && ground(tip)) tip=tip.above();
                        if (empty(tip)) needle(tip,a,false,2+rng.nextInt(3));
                    }
                }
            }
        }

        private void fall(BlockPos p,Palette a) {
            // Water runs from a carved lip to a lower bank. Only the spring is a bucketable source.
            for (Direction d:HORIZONTAL) {
                var old=top(p.getX()-d.getStepX()*4,p.getZ()-d.getStepZ()*4);
                for (int t=-3;t<=5;t++) {
                    var edge=p.relative(d,t);
                    var next=top(edge.getX(),edge.getZ());
                    if (old.getY()-next.getY()>=4 && old.getY()-next.getY()<26
                            && ground(old.below()) && at(old)==a && at(next)==a) {
                        var source=old.below();
                        var mouth=source.relative(d);
                        if(!empty(mouth) || !ground(source.below()) || !ground(source.relative(d.getOpposite()))) return;
                        for(var dir:new Direction[]{d.getClockWise(),d.getCounterClockWise()})
                            if (!ground(source.relative(dir))) return;
                        var water=Palettes.SODA_WATER;
                        if (!water.hasProperty(net.minecraft.world.level.block.LiquidBlock.LEVEL)) return;
                        var flowing=water.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL,8);
                        set(source,water);set(mouth,water.setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL,1));
                        for (var q=mouth.below();q.getY()>=next.getY() && empty(q);q=q.below()) set(q,flowing);
                        world.scheduleTick(source,water.getFluidState().getType(),5);
                        var end=world.getFluidState(next);
                        if(!end.isEmpty()) world.scheduleTick(next,end.getType(),5);
                        return;
                    }
                    old=next;
                }
            }
        }
        private void arch(BlockPos p,Palette a) {
            Direction along=HORIZONTAL[rng.nextInt(4)];
            Direction side=along.getClockWise();
            int span=5+rng.nextInt(4);
            var west=p.relative(along,-span);
            var east=p.relative(along,span);
            var footA=top(west.getX(),west.getZ());
            var footB=top(east.getX(),east.getZ());
            if (!ground(footA.below()) || !ground(footB.below()) || at(footA)!=a || at(footB)!=a
                    || Math.abs(footA.getY()-footB.getY())>8) return;
            int arch=Math.max(footA.getY(),footB.getY())+7+rng.nextInt(6);
            if (p.getY()>=arch-4) return;
            for(int i=-span;i<=span;i++) {
                double q=(double)i/span;
                int y=arch-(int)(2.9*q*q);
                int bottom=(int)(arch-2-6*(1.-Math.sqrt(1.-q*q)));
                if (Math.abs(i)>=span-1) bottom=Math.min(footA.getY(),footB.getY())-2;
                for(int j=bottom;j<=y;j++) for(int d=-1;d<=1;d++) {
                    var pos=p.relative(along,i).relative(side,d).atY(j);
                    fill(pos,j==arch-2?a.light:j==y?a.surface:j%5==0?a.accent:a.deep);
                }
            }
        }
        private void crown(BlockPos center,int width,int height,Palette a) {
            for(int x=-width;x<=width;x++) for(int z=-width;z<=width;z++) for(int y=-height;y<=height;y++) {
                double dist=(double)(x*x+z*z)/((width+.34)*(width+.34))+y*y/((height+.28)*(height+.28));
                if(dist<.87+rng.nextDouble()*.31) fill(center.offset(x,y,z),a.leaves);
            }
        }
        private void tree(BlockPos p,Palette a) {
            int height=switch (a.region) {
                case FANTA,DEW -> 5+rng.nextInt(4);
                case COLA,CREAM -> 5+rng.nextInt(3);
                case JIANLI -> 2+rng.nextInt(4);
                default -> 3+rng.nextInt(3);
            };
            for (int i=0;i<=height+2;i++) if (!empty(p.above(i))) return;
            for(int x=-1;x<=1;x++) for (int z=-1;z<=1;z++) if (!empty(p.offset(x,height,z))) return;
            for (int i=0;i<height;i++) set(p.above(i),a.log);
            var top=p.above(height);
            switch (a.region) {
                case JIANLI -> {
                    var d=HORIZONTAL[rng.nextInt(4)];
                    fill(top,a.leaves);
                    var branch = a.log.setValue(RotatedPillarBlock.AXIS, d.getAxis());
                    for(int i=1;i<=2;i++) fill(top.below(2).relative(d,i),branch);
                    fill(top.below().relative(d,2),a.leaves);
                }
                case FANTA -> {
                    fill(top,a.log);
                    for(var dir:HORIZONTAL) {
                        var bend=dir.getClockWise();
                        for (int j=1;j<=4;j++) {
                            var root=top.relative(dir,j).above(j==4?-1:1);
                            if (j==3) root=root.below();
                            fill(root,a.leaves);
                            // Keep the two steps of the hanging frond face-connected to the trunk.
                            if (j==2) fill(root.below(),a.leaves);
                            if (j==4) fill(root.above(),a.leaves);
                            if (j>1 && j<4) {
                                fill(root.relative(bend),a.leaves);
                                fill(root.relative(bend,-1),a.leaves);
                            }
                        }
                        fill(top.relative(dir),a.leaves);
                    }
                    crown(top.above(),1,1,a);
                }
                case CREAM -> {
                    // Swirled cone with a pale vanilla band and a curled tip.
                    int k=rng.nextInt(4);
                    for(int i=0;i<7;i++) {
                        int r=3-i/2;
                        BlockPos ring=top.above(i-2).relative(HORIZONTAL[(k+i/2)&3]);
                        fill(top.above(i-2),a.log);
                        for(int x=-r;x<=r;x++) for(int z=-r;z<=r;z++)
                            if (x*x+z*z<=r*r+1) fill(ring.offset(x,0,z),i==1 || i==4 || i==6?a.light:a.leaves);
                    }
                }
                case DEW,COLA -> {
                    for(var d:HORIZONTAL){
                        var branch = a.log.setValue(RotatedPillarBlock.AXIS, d.getAxis());
                        fill(top.relative(d).below(1),branch);
                        fill(top.relative(d,2).below(),branch);
                    }
                    for(var d:HORIZONTAL) {
                        var center=top.relative(d,2).above(rng.nextInt(3)-1);
                        crown(center,2,1,a);
                        if(a.region==COLA)crown(center.above(),2,1,a);
                        if(a.region==DEW) {
                            var start=center.relative(d,2);
                            for(int i=1;i<6;i++) {
                                var q=start.below(i);
                                if (!empty(q))continue;
                                if (planted != null) {
                                    vines.add(q);
                                    if (chance(.24)) break;
                                    continue;
                                }
                                if (!a.vine.canSurvive(world,q))break;
                                set(q,a.vine); if(chance(.24))break;
                            }
                        }
                    }
                    crown(top.above(),3,2,a);
                }
                default -> {
                    crown(top, a.region==KVASS?3:2,2,a);
                    if(a.region==SPRITE) crown(top.above(),2,1,a);
                }
            }
        }
    }
}
