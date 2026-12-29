package dev.eotp.core.integration.fruit;

import com.mojang.serialization.MapCodec;
import dev.eotp.core.EOTPCore;
import java.util.List;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

/** The fruit, stem and leaf are a single baked mesh, with a normal BlockItem for JEI and picking. */
@EventBusSubscriber(modid = EOTPCore.MOD_ID)
public final class GiantAppleBlock extends Block {
    private static final MapCodec<GiantAppleBlock> CODEC = simpleCodec(GiantAppleBlock::new);
    private static final VoxelShape SHAPE = Shapes.or(box(2,0,2.5,13,10,13.5), box(7,9,7.5,8,16,8.5),
            box(8,10,5.5,14,12,10.5));
    static final List<String> KINDS = List.of("giant_red", "giant_green", "giant_golden");
    GiantAppleBlock(Properties properties) { super(properties); }
    @Override protected MapCodec<GiantAppleBlock> codec() { return CODEC; }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    // 193 saved a fruit as 35 inlay cells. Look only for its unique stem in old fruit-realm
    // sections. Queue the conversion as a normal block tick, never load neighbours in ChunkEvent.
    @SubscribeEvent
    public static void loaded(ChunkEvent.Load event) {
        if (event.isNewChunk() || !(event.getLevel() instanceof ServerLevel level)
                || !FruitRealm.FRUIT.equals(level.dimension()) || !(event.getChunk() instanceof LevelChunk chunk)) return;
        var sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            var section = sections[i];
            if (section.hasOnlyAir() || !section.maybeHas(s -> tile(s) == 33)) continue;
            int bottom = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int y=0; y<16; y++) for (int z=0; z<16; z++) for (int x=0; x<16; x++) {
                if (tile(section.getBlockState(x,y,z)) == 33)
                    level.scheduleTick(chunk.getPos().getBlockAt(x, bottom+y, z), FruitWilds.inlay(), 12);
            }
        }
    }

    private static int tile(BlockState s) {
        return s.is(FruitWilds.inlay()) ? s.getValue(FruitWilds.Inlay.TILE) : -1;
    }

    // Relative to the top stem. Each row of TILE_IDS is the same geometry in a different colour.
    private static final int[] OFFSETS = {1,2,5,6,9,10,21,22,23,24,25,26,27,29,30,31,41,42,43,44,45,46,47,49,50,51,54,58,61,62,65,66,69,70,74};
    private static final int[][] TILE_IDS = {
        {0,1,2,3,4,5,6,7,14,13,8,9,12,10,11,15,16,17,18,19,20,21,22,23,24,25,32,33,26,27,28,29,30,31,34},
        {35,36,37,38,39,40,41,42,49,48,43,44,47,45,46,50,51,52,53,54,55,56,57,58,59,60,32,33,61,62,63,64,65,66,34},
        {67,68,69,70,71,72,73,74,81,80,75,76,79,77,78,82,83,84,85,86,87,88,89,90,91,92,32,33,93,94,95,96,97,98,34}
    };
    static void foldLegacy(ServerLevel level, BlockPos stem) {
        if (!FruitRealm.FRUIT.equals(level.dimension())
                || !level.hasChunksAt(stem.offset(-2,-4,-2), stem.offset(1,0,1))) return;
        BlockPos[] found = new BlockPos[OFFSETS.length];
        int kind = findIntactFruit(level::getBlockState, stem, found);
        if (kind < 0) return;
        // Check all 35 cells before the first world edit. No drops or force-loading.
        for (var p : found) if (!p.equals(stem)) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.setBlock(stem, FruitWilds.part("apple", KINDS.get(kind)).defaultBlockState(), Block.UPDATE_ALL);
    }

    // Only apple_old used these tiles. Its fixed inlay orientation is unrotated.
    static int findIntactFruit(Function<BlockPos, BlockState> state, BlockPos stem, BlockPos[] found) {
        int first = tile(state.apply(stem.offset(-2,-4,-1)));
        int kind = switch (first) {case 0 -> 0; case 35 -> 1; case 67 -> 2; default -> -1;};
        if (kind < 0) return -1;
        for (int i=0; i<OFFSETS.length; i++) {
            int d = OFFSETS[i];
            found[i] = stem.offset(d/20-2, (d%20)/4-4, d%4-2);
            if (tile(state.apply(found[i])) != TILE_IDS[kind][i]) return -1;
        }
        return kind;
    }
}
