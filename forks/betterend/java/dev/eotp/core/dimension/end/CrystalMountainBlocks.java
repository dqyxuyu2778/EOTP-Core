package dev.eotp.core.dimension.end;

import dev.eotp.core.dimension.ForkContent;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.*;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.phys.shapes.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import java.util.List;

public final class CrystalMountainBlocks {
    public static final DeferredBlock<Moss> MOSS=ForkContent.BLOCKS.register("betterend/crystal_moss",() -> new Moss());
    public static final DeferredBlock<Moss> END_MOSS=ForkContent.BLOCKS.register("betterend/end_moss",() -> new Moss());
    public static final DeferredBlock<BushBlock> GRASS=ForkContent.BLOCKS.register("betterend/crystal_grass",() ->
            new TallGrassBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS)) {
                @Override protected boolean mayPlaceOn(BlockState ground,BlockGetter level,BlockPos pos) { return ground.is(MOSS.get()); }
                @Override public boolean isValidBonemealTarget(LevelReader level,BlockPos pos,BlockState state) { return false; }
            });
    public static final DeferredBlock<GlowLichenBlock> COVER=ForkContent.BLOCKS.register("betterend/crystal_moss_cover",() ->
            new GlowLichenBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLOW_LICHEN).lightLevel(GlowLichenBlock.emission(7))));
    public static final DeferredBlock<TransparentBlock> CRYSTAL=ForkContent.BLOCKS.register("betterend/aurora_crystal",() ->
            new TransparentBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS).strength(1F).noOcclusion().lightLevel(s -> 15)) {
                @Override protected VoxelShape getVisualShape(BlockState s,BlockGetter level,BlockPos p,CollisionContext ctx) { return getCollisionShape(s, level, p, ctx); }
            });

    public static final class Moss extends Block {
        Moss() { this(MapColor.COLOR_CYAN); }
        Moss(MapColor color) { super(Properties.ofFullCopy(Blocks.END_STONE).mapColor(color).randomTicks()); }
        @Override protected void randomTick(BlockState state, ServerLevel level,BlockPos pos,RandomSource random) {
            if(random.nextInt(16)!=0) return;
            BlockPos above=pos.above();
            BlockState cover=level.getBlockState(above);
            if(cover.is(Blocks.SNOW) && cover.getValue(SnowLayerBlock.LAYERS)==1) return;
            if(cover.getFluidState().getAmount()==8 || LightEngine.getLightBlockInto(level,state,pos,cover,above,Direction.UP,cover.getLightBlock(level,above)) >= level.getMaxLightLevel())
                level.setBlockAndUpdate(pos,Blocks.END_STONE.defaultBlockState());
        }
    }

    public static boolean isEndStone(BlockState state) {
        return state.is(Blocks.END_STONE) || state.is(MOSS.get()) || state.is(END_MOSS.get()) || state.is(DryShrubland.RUTISCUS.get()) || EndMeadows.isIslandSoil(state);
    }
    private static final int[] COLORS={0xf74da1,0x78b8ff,0x78ffa8,0xf33aff};
    public static int tint(BlockPos pos) {
        if(pos==null) return 0xff000000|COLORS[0];
        long sum=(long)pos.getX()+pos.getY()+pos.getZ();
        int i=(int)Math.floorMod(Math.floorDiv(sum,10),4);
        return FastColor.ARGB32.lerp(Math.floorMod(sum,10)/10F,0xff000000|COLORS[i],0xff000000|COLORS[(i+1)&3]);
    }

    public static void register(IEventBus bus) {
        var blocks=List.<DeferredBlock<? extends Block>>of(MOSS,END_MOSS,GRASS,COVER,CRYSTAL);
        blocks.forEach(ForkContent.ITEMS::registerSimpleBlockItem);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e) -> {
            if(e.getTabKey()==CreativeModeTabs.NATURAL_BLOCKS) blocks.forEach(block -> e.accept(block.get()));
        });
    }
}
