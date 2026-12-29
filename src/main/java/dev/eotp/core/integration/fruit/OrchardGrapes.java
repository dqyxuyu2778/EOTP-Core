package dev.eotp.core.integration.fruit;

import com.github.ysbbbbbb.kaleidoscopetavern.block.plant.GrapeCropBlock;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/** Wild bunches use Tavern's six stages, shearing and ripe drops. Trellises and other grapes are untouched. */
final class OrchardGrapes extends GrapeCropBlock {
    static void register() { EOTPCore.BLOCKS.register("orchard_grapes", OrchardGrapes::new); }
    @Override public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.above()).is(BlockTags.LEAVES);
    }
}
