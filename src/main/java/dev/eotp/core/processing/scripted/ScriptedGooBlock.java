package dev.eotp.core.processing.scripted;
import com.direwolf20.justdirethings.common.blocks.gooblocks.GooBlock_Base;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
public final class ScriptedGooBlock extends GooBlock_Base {
    private final GooDefinition definition;
    public ScriptedGooBlock(GooDefinition d) { definition = d; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new ScriptedGooEntity(definition, pos, state); }
    @Override protected boolean validRevivalItem(ItemStack stack) { return stack.is(definition.revivalTag); }
}
