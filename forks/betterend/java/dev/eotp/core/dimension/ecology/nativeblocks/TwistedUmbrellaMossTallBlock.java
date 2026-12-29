package dev.eotp.core.dimension.ecology.nativeblocks;
import net.minecraft.world.level.block.*;
import dev.eotp.core.dimension.ecology.nether.NetherBlocksHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public class TwistedUmbrellaMossTallBlock extends BaseDoublePlantBlock {
    public TwistedUmbrellaMossTallBlock() {
        super(12);
    }

    @Override
    public void performBonemeal(ServerLevel world, RandomSource random, BlockPos pos, BlockState state) {
        ItemEntity item = new ItemEntity(
                world,
                pos.getX() + 0.5,
                pos.getY() + 0.5,
                pos.getZ() + 0.5,
                new ItemStack(NetherBlocksHelper.block("betterend:betterend/twisted_umbrella_moss"))
        );
        world.addFreshEntity(item);
    }

    @Override
    public boolean isTerrain(BlockState state) {
        return state.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.BLOCK, net.minecraft.resources.ResourceLocation.parse("betterend:betterend/survives_on/jungle_moss_or_mycelium")));
    }

}
