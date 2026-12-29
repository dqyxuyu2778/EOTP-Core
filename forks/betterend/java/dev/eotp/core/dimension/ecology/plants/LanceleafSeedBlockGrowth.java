package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import dev.eotp.core.dimension.ecology.BlocksHelper;
import dev.eotp.core.dimension.eden.MHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
final class LanceleafSeedBlockGrowth {
    public void growAdult(WorldGenLevel world, RandomSource random, BlockPos pos) {
        int height = MHelper.randRange(4, 6, random);
        int h = BlocksHelper.upRay(world, pos, height + 2);
        if (h < height + 1) {
            return;
        }
        int rotation = random.nextInt(4);
        MutableBlockPos mut = new MutableBlockPos().set(pos);
        BlockState plant = net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/lanceleaf")).defaultBlockState().setValue(PlantStates.ROTATION, rotation);
        BlocksHelper.setWithoutUpdate(world, mut, plant.setValue(PlantStates.PENTA, "bottom"));
        BlocksHelper.setWithoutUpdate(
                world,
                mut.move(Direction.UP),
                plant.setValue(PlantStates.PENTA, "pre_bottom")
        );
        for (int i = 2; i < height - 2; i++) {
            BlocksHelper.setWithoutUpdate(
                    world,
                    mut.move(Direction.UP),
                    plant.setValue(PlantStates.PENTA, "middle")
            );
        }
        BlocksHelper.setWithoutUpdate(
                world,
                mut.move(Direction.UP),
                plant.setValue(PlantStates.PENTA, "pre_top")
        );
        BlocksHelper.setWithoutUpdate(
                world,
                mut.move(Direction.UP),
                plant.setValue(PlantStates.PENTA, "top")
        );
    }
}
