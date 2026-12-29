package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

public class MossyGlowshroomCapBlock extends Block {
    public static final BooleanProperty TRANSITION = BlocksHelper.TRANSITION;

    public MossyGlowshroomCapBlock() {
        super(Properties.ofFullCopy(Blocks.OAK_WOOD).sound(SoundType.WOOD));
        this.registerDefaultState(this.stateDefinition.any().setValue(TRANSITION, false));
    }

    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState()
                   .setValue(
                           TRANSITION,
                           ctx.getLevel().getBlockState(ctx.getClickedPos().below()).is(net.minecraft.tags.BlockTags.create(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/mossy_glowshroom_logs")))
                   );
    }

    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(TRANSITION);
    }
}
