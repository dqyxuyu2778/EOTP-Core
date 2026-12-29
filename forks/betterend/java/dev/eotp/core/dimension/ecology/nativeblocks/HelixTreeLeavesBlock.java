package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.MapColor;

public class HelixTreeLeavesBlock extends Block {
    public static final IntegerProperty COLOR = BlocksHelper.COLOR;
    private static final dev.eotp.core.dimension.eden.OpenSimplexNoise NOISE = new dev.eotp.core.dimension.eden.OpenSimplexNoise(0);

    public HelixTreeLeavesBlock() {
        super(Properties.ofFullCopy(Blocks.OAK_LEAVES).mapColor(MapColor.COLOR_ORANGE).sound(SoundType.WART_BLOCK));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(COLOR);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        double px = ctx.getClickedPos().getX() * 0.1;
        double py = ctx.getClickedPos().getY() * 0.1;
        double pz = ctx.getClickedPos().getZ() * 0.1;
        return this.defaultBlockState().setValue(COLOR, net.minecraft.util.Mth.floor(NOISE.eval(px, py, pz) * 3.5 + 4));
    }

    public static int getGreen(int color) {
        float delta = color / 7F;
        return (int) Mth.lerp(delta, 80, 158);
    }

}
