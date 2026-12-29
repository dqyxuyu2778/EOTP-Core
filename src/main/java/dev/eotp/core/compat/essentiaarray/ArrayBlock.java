package dev.eotp.core.compat.essentiaarray;

import appeng.api.orientation.IOrientationStrategy;
import appeng.api.orientation.OrientationStrategies;
import cn.dancingsnow.neoecoae.blocks.NEBlock;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;

public final class ArrayBlock<T extends ArrayMember<T>> extends NEBlock<T> {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty SKIN = IntegerProperty.create("skin", 0, 8);
    public static final BooleanProperty CONNECTED = BooleanProperty.create("connected");
    public final EssentiaArray.Tier tier;
    public final EssentiaArray.Part part;

    ArrayBlock(EssentiaArray.Tier tier, EssentiaArray.Part part) {
        super(metalProps().strength(4).requiresCorrectToolForDrops().pushReaction(PushReaction.BLOCK));
        this.tier = tier;
        this.part = part;
        registerDefaultState(defaultBlockState().setValue(FACING, net.minecraft.core.Direction.SOUTH).setValue(SKIN, 0).setValue(CONNECTED, false));
    }
    @Override
    protected net.minecraft.world.InteractionResult useWithoutItem(BlockState state, net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.BlockHitResult hit) {
        if (part == EssentiaArray.Part.CONTROLLER || part == EssentiaArray.Part.ME_PORT) {
            if (player instanceof net.minecraft.server.level.ServerPlayer server && level.getBlockEntity(pos) instanceof ArrayMember<?> member)
                server.openMenu(new net.minecraft.world.SimpleMenuProvider((id,inv,owner) -> new NexusMenu(id,inv,member,tier),
                        tier.blocks.get(EssentiaArray.Part.CONTROLLER).get().getName()), buf -> buf.writeEnum(tier));
            return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (part != EssentiaArray.Part.DRIVE) return super.useWithoutItem(state, level, pos, player, hit);
        if (player instanceof net.minecraft.server.level.ServerPlayer server && level.getBlockEntity(pos) instanceof ArrayDrive drive) {
            drive.returnLegacyCells(server);
            server.openMenu(new net.minecraft.world.SimpleMenuProvider(
                    (id, inventory, owner) -> new ArrayDriveMenu(id, inventory, drive, tier), state.getBlock().getName()), data -> data.writeEnum(tier));
        }
        return net.minecraft.world.InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public IOrientationStrategy getOrientationStrategy() { return OrientationStrategies.horizontalFacing(); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(SKIN, CONNECTED);
    }
}
