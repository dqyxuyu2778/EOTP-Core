package dev.eotp.core.dimension.eden.blocks;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
public final class BalloonMushroomBlock extends Block {
    public BalloonMushroomBlock() {
        super(Properties.ofFullCopy(Blocks.MUSHROOM_STEM).mapColor(net.minecraft.world.level.material.MapColor.COLOR_PURPLE));
        registerDefaultState(defaultBlockState().setValue(EdenBlockProperties.NATURAL,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {builder.add(EdenBlockProperties.NATURAL);}
}
