package dev.eotp.core.dimension.ecology.plants;
import dev.eotp.core.dimension.ecology.*;
import dev.eotp.core.dimension.ecology.trees.EndTreeHelper;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

public class CharniaFeature extends UnderwaterPlantFeature {
    @Override
    protected int getChance() {
        return 3;
    }
}
