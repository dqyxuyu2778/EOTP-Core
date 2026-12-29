package dev.eotp.core.integration.revelation;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import dev.eotp.core.EOTPCore;
import dev.latvian.mods.kubejs.block.custom.BasicKubeBlock;
import dev.latvian.mods.kubejs.block.entity.KubeBlockEntity;
import dev.latvian.mods.kubejs.registry.BuilderTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** One typed KubeJS builder. Existing ID, collision shapes, six-sided inventory and attachment NBT stay intact. */
public final class RitualAltarBlock extends BasicKubeBlock.WithEntity implements BlockUIMenuType.BlockUI {
    public static void register(BuilderTypeRegistry registry) {
        registry.of(Registries.BLOCK, types ->
                types.add(EOTPCore.id("ritual_altar"), AltarBuilder.class, AltarBuilder::new));
    }
    public static final class AltarBuilder extends BasicKubeBlock.Builder {
        public AltarBuilder(ResourceLocation id) { super(id); }
        @Override public Block createObject() { return new RitualAltarBlock(this); }
    }
    private RitualAltarBlock(AltarBuilder builder) { super(builder); }
    @Override public boolean stillValid(BlockUIMenuType.BlockUIHolder holder) {
        var level=holder.player.level();
        return level.isLoaded(holder.pos) && level.getBlockState(holder.pos).is(this)
                && holder.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(holder.pos)) <= 64;
    }
    @Override public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
        return AltarUI.open(holder);
    }
    @Override public void onBlockStateChange(LevelReader level, BlockPos pos, BlockState oldState, BlockState newState) {
        super.onBlockStateChange(level, pos, oldState, newState);
        if (level.isClientSide()) AltarLights.placed(level, pos);
    }
    @Override public void onRemove(BlockState state, Level level, BlockPos pos,
                                      BlockState replacement, boolean moving) {
        // KubeJS drops the physical inventory itself. Only the overflow belongs to us.
        if (!state.is(replacement.getBlock()) && level instanceof ServerLevel server
                && server.getBlockEntity(pos) instanceof KubeBlockEntity altar) {
            var stack = RitualOutput.takeRemainder(RevelationAltar.completed(altar), server.registryAccess(), false);
            if (!stack.isEmpty()) popResource(server, pos, stack);
        }
        super.onRemove(state, level, pos, replacement, moving);
    }
    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos,
                                             Block block, BlockPos from, boolean moved) {
        super.neighborChanged(state, level, pos, block, from, moved);
        if (level instanceof ServerLevel server && server.hasNeighborSignal(pos))
            RevelationAltar.signal(server, pos);
    }
    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof KubeBlockEntity be
                ? be.data.getInt(RevelationAltar.COMPARATOR) : 0;
    }
}
