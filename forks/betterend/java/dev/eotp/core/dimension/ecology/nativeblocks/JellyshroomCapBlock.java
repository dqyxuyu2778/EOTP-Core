package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.BlocksHelper;

import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlimeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;

import net.minecraft.world.level.block.state.BlockBehaviour;

import com.google.common.collect.Lists;

import java.util.List;

public class JellyshroomCapBlock extends SlimeBlock {
    public static final IntegerProperty COLOR = BlocksHelper.COLOR;
    private static final dev.eotp.core.dimension.eden.OpenSimplexNoise NOISE = new dev.eotp.core.dimension.eden.OpenSimplexNoise(0);
    private final Vec3i colorStart;
    private final Vec3i colorEnd;
    private final int coloritem;

    public JellyshroomCapBlock(int r1, int g1, int b1, int r2, int g2, int b2) {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.SLIME_BLOCK));
        colorStart = new Vec3i(r1, g1, b1);
        colorEnd = new Vec3i(r2, g2, b2);
        coloritem = net.minecraft.util.FastColor.ARGB32.color(255, (r1 + r2) >> 1, (g1 + g2) >> 1, (b1 + b2) >> 1);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        double px = ctx.getClickedPos().getX() * 0.1;
        double py = ctx.getClickedPos().getY() * 0.1;
        double pz = ctx.getClickedPos().getZ() * 0.1;
        return this.defaultBlockState().setValue(COLOR, net.minecraft.util.Mth.floor(NOISE.eval(px, py, pz) * 3.5 + 4));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(COLOR);
    }

    @Override
    @SuppressWarnings("deprecation")
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        return Lists.newArrayList(new ItemStack(this));
    }

    public int tint(BlockState state) {
        float d=state.getValue(COLOR)/7F;
        return net.minecraft.util.FastColor.ARGB32.color(255,
            (int)Mth.lerp(d,colorStart.getX(),colorEnd.getX()),(int)Mth.lerp(d,colorStart.getY(),colorEnd.getY()),(int)Mth.lerp(d,colorStart.getZ(),colorEnd.getZ()));
    }
    public int itemTint() {return coloritem;}
}
