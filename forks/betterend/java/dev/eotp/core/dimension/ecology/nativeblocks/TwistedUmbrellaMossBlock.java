package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

public class TwistedUmbrellaMossBlock extends BasePlantBlock {
    public TwistedUmbrellaMossBlock() {
        super(Properties.ofFullCopy(Blocks.FERN).offsetType(OffsetType.NONE).mapColor(MapColor.COLOR_BLUE).lightLevel((state) -> 12));
    }

    @OnlyIn(Dist.CLIENT)
    public boolean hasEmissiveLighting(BlockGetter world, BlockPos pos) {
        return true;
    }

    @OnlyIn(Dist.CLIENT)
    public float getAmbientOcclusionLightLevel(BlockGetter world, BlockPos pos) {
        return 1F;
    }

    @Override
    public boolean isBonemealSuccess(Level world, RandomSource random, BlockPos pos, BlockState state) {
        return world.isEmptyBlock(pos.above());
    }

    @Override
    public void performBonemeal(ServerLevel world, RandomSource random, BlockPos pos, BlockState state) {
        int rot = world.random.nextInt(4);
        BlockState bs = NetherBlocksHelper.block("betterend:betterend/twisted_umbrella_moss_tall").defaultBlockState()
                                                            .setValue(BaseDoublePlantBlock.ROTATION, rot);
        BlocksHelper.setWithoutUpdate(world, pos, bs);
        BlocksHelper.setWithoutUpdate(world, pos.above(), bs.setValue(BaseDoublePlantBlock.TOP, true));
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return state.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.ResourceLocation.parse("betterend:betterend/survives_on/jungle_moss_or_mycelium")));
    }
}
