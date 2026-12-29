package dev.eotp.core.dimension.nether;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.item.context.UseOnContext;
import net.neoforged.neoforge.common.*;
public final class RubeusPillar extends RotatedPillarBlock {
    private final String stripped;
    public RubeusPillar(String stripped) {
        super(Properties.ofFullCopy(Blocks.CRIMSON_STEM));
        this.stripped=stripped;
        registerDefaultState(defaultBlockState().setValue(BlocksHelper.SHAPE,"bottom"));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BlocksHelper.SHAPE);
    }
    @Override public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        if(ability==ItemAbilities.AXE_STRIP && context.getItemInHand().canPerformAction(ability))
            return NetherBlocksHelper.block(stripped).defaultBlockState().setValue(AXIS,state.getValue(AXIS));
        return super.getToolModifiedState(state,context,ability,simulate);
    }
}
