package dev.eotp.core.dimension.ecology.nativeblocks;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.pathfinder.PathComputationType;

public class NeedlegrassBlock extends BasePlantBlock {
    public NeedlegrassBlock() {
        super(Properties.ofFullCopy(Blocks.FERN).mapColor(MapColor.COLOR_BLACK)
                .ignitedByLava()
                .offsetType(OffsetType.XZ)
        );
    }

    @Override
    @SuppressWarnings("deprecation")
    public void entityInside(BlockState state, Level world, BlockPos pos, Entity entity) {
        if (entity instanceof LivingEntity) {
            entity.hurt(world.damageSources().cactus(), 0.1F);
        }
    }

    @Override
    protected boolean isPathfindable(BlockState blockState, PathComputationType pathComputationType) {
        return false;
    }

    @Override protected boolean isTerrain(BlockState state) {
        return state.is(NetherBlocksHelper.block("betterend:betterend/basic/shadow_grass"));
    }
}
