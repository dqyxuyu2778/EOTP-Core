package dev.eotp.core.compat.largejar;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

public final class JarPartBlock extends Block implements EntityBlock {
    static final IntegerProperty INDEX = IntegerProperty.create("part",0,35);
    JarPartBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(INDEX,LargeJar.CENTER));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) { builder.add(INDEX); }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(INDEX)==LargeJar.CENTER ? new JarController(pos,state) : new JarPart(pos,state);
    }
    @Override protected List<ItemStack> getDrops(BlockState state, LootParams.Builder loot) {
        var be=loot.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (be instanceof JarController jar && jar.stored()>0) return List.of(RetainedCore.filledItem(jar.tank().kind(),jar.stored()));
        return LargeJar.original(be,state.getValue(INDEX)).getDrops(loot);
    }
    @Override protected void onRemove(BlockState old, Level level, BlockPos pos, BlockState next, boolean piston) {
        if (!level.restoringBlockSnapshots && !old.is(next.getBlock()) && level instanceof ServerLevel server)
            LargeJar.dismantle(server,pos,old.getValue(INDEX));
        super.onRemove(old,level,pos,next,piston);
    }
    @Override protected int getLightBlock(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos) { return 0; }
    @Override protected boolean propagatesSkylightDown(BlockState state,net.minecraft.world.level.BlockGetter level,BlockPos pos) { return true; }
    @Override protected boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        var base=pos.subtract(LargeJar.offset(state.getValue(INDEX)));
        if (!level.hasChunkAt(base) || !(level.getBlockEntity(base) instanceof JarController)) return 0;
        return com.hollingsworth.arsnouveau.setup.registry.BlockRegistry.SOURCE_JAR.get().defaultBlockState().getAnalogOutputSignal(level,base);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        var base=pos.subtract(LargeJar.offset(state.getValue(INDEX)));
        if (!level.hasChunkAt(base)) return InteractionResult.PASS;
        var ordinary=com.hollingsworth.arsnouveau.setup.registry.BlockRegistry.SOURCE_JAR.get().defaultBlockState();
        ordinary.useWithoutItem(level,player,hit.withPosition(base));
        if (!level.isClientSide && level.getBlockEntity(base) instanceof JarController jar)
            player.displayClientMessage(Component.translatable("message.eotp_core.large_source_jar",jar.stored(),LargeJar.CAPACITY),true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
