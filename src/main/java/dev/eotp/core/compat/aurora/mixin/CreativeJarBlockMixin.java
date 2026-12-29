package dev.eotp.core.compat.aurora.mixin;

import com.hollingsworth.arsnouveau.common.block.CreativeSourceJar;
import com.hollingsworth.arsnouveau.common.block.SourceJar;
import dev.eotp.core.compat.aurora.AuroraLink;
import dev.eotp.core.compat.aurora.CreativeSourceJars;
import dev.eotp.core.compat.aurora.SpecialSource;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;

/** Fix the type before the tile creates its storage. Preserve Ars waterlogging and loot conditions. */
@Mixin(value = CreativeSourceJar.class, remap = false)
abstract class CreativeJarBlockMixin extends SourceJar {
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);
        var kind = SpecialSource.in(context.getItemInHand());
        return state == null || kind == null ? state : state.setValue(AuroraLink.AURORA, kind.jarState).setValue(fill, 11);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        var kind = CreativeSourceJars.kind(state);
        return kind == null ? super.getCloneItemStack(level, pos, state) : CreativeSourceJars.stack(kind);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        var kind = CreativeSourceJars.kind(state);
        if (kind != null) {
            for (var stack : drops) {
                if (stack.is(asItem())) CreativeSourceJars.fill(stack, kind);
            }
        }
        return drops;
    }
}
