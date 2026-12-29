package dev.eotp.core.dimension.nether;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class NetherGroundGrass extends dev.eotp.core.dimension.ecology.nativeblocks.BasePlantBlock {
    private static final VoxelShape SHAPE = box(4, 0, 4, 14, 12, 14);

    private final boolean soilOrLogs;
    public NetherGroundGrass(boolean soilOrLogs) {
        super(Properties.ofFullCopy(Blocks.FERN).mapColor(MapColor.TERRACOTTA_GRAY));
        this.soilOrLogs = soilOrLogs;
    }

    @OnlyIn(Dist.CLIENT)
    public float getShadeBrightness(BlockState state, BlockGetter view, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        Vec3 vec3d = state.getOffset(view, pos);
        return SHAPE.move(vec3d.x, vec3d.y, vec3d.z);
    }

    @Override
    public BlockState updateShape(
            BlockState state,
            Direction facing,
            BlockState neighborState,
            LevelAccessor world,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        if (!canSurvive(state, world, pos))
            return Blocks.AIR.defaultBlockState();
        else
            return state;
    }

    private static final net.minecraft.tags.TagKey<Block> SOIL = NetherSeedlings.tag("ecology/wover/surfaces/soil_or_logs");
    private static final net.minecraft.tags.TagKey<Block> NYLIUM = NetherSeedlings.tag("betternether/nether_nylium");
    @Override protected boolean isTerrain(BlockState state) {
        return soilOrLogs ? state.is(SOIL) : state.is(NetherSeedlings.RACK) || state.is(NYLIUM) || state.is(NetherSeedlings.SCULK);
    }
}
