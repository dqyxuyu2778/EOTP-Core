package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class TenaneaFlowersBlock extends BaseVineBlock {
    public static final Vec3i[] COLORS;

    public TenaneaFlowersBlock() {
        super(15);
    }

    public static int tint(BlockPos pos) {
            if (pos == null) {
                pos = BlockPos.ZERO;
            }
            long i = (hash(pos.getX(), pos.getZ()) & 63) + pos.getY();
            double delta = i * 0.1;
            int index = net.minecraft.util.Mth.floor(delta);
            int index2 = (index + 1) & 3;
            delta -= index;
            index &= 3;

            Vec3i color1 = COLORS[index];
            Vec3i color2 = COLORS[index2];

            int r = net.minecraft.util.Mth.floor(Mth.lerp(delta, color1.getX(), color2.getX()));
            int g = net.minecraft.util.Mth.floor(Mth.lerp(delta, color1.getY(), color2.getY()));
            int b = net.minecraft.util.Mth.floor(Mth.lerp(delta, color1.getZ(), color2.getZ()));
            float[] hsb = java.awt.Color.RGBtoHSB(r, g, b, new float[3]);

            return java.awt.Color.HSBtoRGB(hsb[0], Math.max(0.5F, hsb[1]), hsb[2]);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader world, BlockPos pos, BlockState state) {
        return false;
    }

    @OnlyIn(Dist.CLIENT)
    public void animateTick(BlockState state, Level world, BlockPos pos, RandomSource random) {
        super.animateTick(state, world, pos, random);
        if (random.nextInt(32) == 0) {
            double x = (double) pos.getX() + random.nextGaussian() + 0.5;
            double z = (double) pos.getZ() + random.nextGaussian() + 0.5;
            double y = (double) pos.getY() + random.nextDouble();
            world.addParticle(dev.eotp.core.dimension.end.IceStarBlocks.PETAL.get(), x, y, z, 0, 0, 0);
        }
    }

    private static int hash(int x,int z) {
        int h=x*374761393+z*668265263;
        h=(h^(h>>13))*1274126177;
        return h^(h>>16);
    }
    static {
        COLORS = new Vec3i[]{
                new Vec3i(250, 111, 222),
                new Vec3i(167, 89, 255),
                new Vec3i(120, 207, 239),
                new Vec3i(255, 87, 182)
        };
    }
}
