package dev.eotp.core.dimension.end;


import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.minecraft.world.level.block.state.BlockBehaviour;

import com.google.common.collect.Lists;

import java.util.List;
import org.jetbrains.annotations.Nullable;

public class RespawnObeliskBlock extends Block {
    private static final VoxelShape VOXEL_SHAPE_BOTTOM = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape VOXEL_SHAPE_MIDDLE_TOP = Block.box(2, 0, 2, 14, 16, 14);

    public static final EnumProperty<TripleShape> SHAPE = EnumProperty.create("shape",TripleShape.class);

    public enum TripleShape implements net.minecraft.util.StringRepresentable {
        BOTTOM,MIDDLE,TOP;
        public String getSerializedName(){return name().toLowerCase(java.util.Locale.ROOT);}
    }
    public RespawnObeliskBlock() {
        super(BlockBehaviour.Properties.ofFullCopy(Blocks.END_STONE).lightLevel((state) -> {
            return (state.getValue(SHAPE) == TripleShape.BOTTOM) ? 0 : 15;
        }));
    }

    @Override
    @SuppressWarnings("deprecation")
    public VoxelShape getShape(BlockState state, BlockGetter view, BlockPos pos, CollisionContext ePos) {
        return (state.getValue(SHAPE) == TripleShape.BOTTOM) ? VOXEL_SHAPE_BOTTOM : VOXEL_SHAPE_MIDDLE_TOP;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> stateManager) {
        stateManager.add(SHAPE);
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean canSurvive(BlockState state, LevelReader world, BlockPos pos) {
        for (int i = 0; i < 3; i++) {
            if (!world.getBlockState(pos.above(i)).canBeReplaced()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public void setPlacedBy(
            Level world,
            BlockPos pos,
            BlockState state,
            @Nullable LivingEntity placer,
            ItemStack itemStack
    ) {
        state = this.defaultBlockState();
        world.setBlock(pos, state.setValue(SHAPE,TripleShape.BOTTOM),2);
        world.setBlock(pos.above(),state.setValue(SHAPE,TripleShape.MIDDLE),2);
        world.setBlockAndUpdate(pos.above(2), state.setValue(SHAPE, TripleShape.TOP));
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockState updateShape(
            BlockState state,
            Direction facing,
            BlockState neighborState,
            LevelAccessor world,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        TripleShape shape = state.getValue(SHAPE);
        if (shape == TripleShape.BOTTOM) {
            if (world.getBlockState(pos.above()).is(this)) {
                return state;
            } else {
                return Blocks.AIR.defaultBlockState();
            }
        } else if (shape == TripleShape.MIDDLE) {
            if (world.getBlockState(pos.above()).is(this) && world.getBlockState(pos.below()).is(this)) {
                return state;
            } else {
                return Blocks.AIR.defaultBlockState();
            }
        } else {
            if (world.getBlockState(pos.below()).is(this)) {
                return state;
            } else {
                return Blocks.AIR.defaultBlockState();
            }
        }
    }

    @Override
    public BlockState playerWillDestroy(Level world, BlockPos pos, BlockState state, Player player) {
        if (player.isCreative()) {
            TripleShape shape = state.getValue(SHAPE);
            if (shape == TripleShape.MIDDLE) {
                world.setBlockAndUpdate( pos.below(), Blocks.AIR.defaultBlockState());
            } else if (shape == TripleShape.TOP) {
                world.setBlockAndUpdate( pos.below(2), Blocks.AIR.defaultBlockState());
            }
        }
        return super.playerWillDestroy(world, pos, state, player);
    }

    @Override
    protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!newState.is(this) && world instanceof ServerLevel serverLevel) {
            clearRespawnPoints(serverLevel, getBottomPos(pos, state.getValue(SHAPE)));
        }
        super.onRemove(state, world, pos, newState, movedByPiston);
    }

    private static BlockPos getBottomPos(BlockPos pos, TripleShape shape) {
        return switch (shape) {
            case BOTTOM -> pos;
            case MIDDLE -> pos.below();
            case TOP -> pos.below(2);
        };
    }

    private static boolean belongsToObelisk(BlockPos respawnPos, BlockPos bottomPos) {
        return respawnPos.getX() == bottomPos.getX()
                && respawnPos.getZ() == bottomPos.getZ()
                && respawnPos.getY() >= bottomPos.getY()
                && respawnPos.getY() <= bottomPos.getY() + 2;
    }

    private static void clearRespawnPoints(ServerLevel world, BlockPos bottomPos) {
        for (ServerPlayer player : world.getServer().getPlayerList().getPlayers()) {
            BlockPos respawnPos = player.getRespawnPosition();
            if (respawnPos != null
                    && player.getRespawnDimension().equals(world.dimension())
                    && belongsToObelisk(respawnPos, bottomPos)) {
                player.setRespawnPosition(null, null, 0.0F, false, false);
            }
        }
    }

    @Override public java.util.Optional<ServerPlayer.RespawnPosAngle> getRespawnPosition(BlockState state,net.minecraft.world.entity.EntityType<?> type,LevelReader level,BlockPos pos,float angle) {
        BlockPos bottom=getBottomPos(pos,state.getValue(SHAPE));
        var sides=new java.util.ArrayList<>(List.of(Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST));
        if(level instanceof ServerLevel server) net.minecraft.Util.shuffle(sides,server.random);
        for (var dir:sides) {
            var candidate=bottom.relative(dir);
            if(level.getBlockState(candidate).getCollisionShape(level,candidate).isEmpty() && level.getBlockState(candidate.above()).getCollisionShape(level,candidate.above()).isEmpty())
                return java.util.Optional.of(new ServerPlayer.RespawnPosAngle(net.minecraft.world.phys.Vec3.atBottomCenterOf(candidate),angle));
        }
        return java.util.Optional.empty();
    }
    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
        if (state.getValue(SHAPE) == TripleShape.BOTTOM) {
            return Lists.newArrayList(new ItemStack(this));
        } else {
            return Lists.newArrayList();
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public ItemInteractionResult useItemOn(
            ItemStack itemStack,
            BlockState state,
            Level world,
            BlockPos pos,
            Player player,
            InteractionHand hand,
            BlockHitResult hit
    ) {
        boolean canActivate = itemStack.getItem() == net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/amber_gem")) && itemStack.getCount() > 5;
        if (hand != InteractionHand.MAIN_HAND || !canActivate) {
            if (!world.isClientSide && !(itemStack.getItem() instanceof BlockItem) && !player.isCreative()) {
                ServerPlayer serverPlayerEntity = (ServerPlayer) player;
                serverPlayerEntity.displayClientMessage(
                        Component.translatable("message.betterend.betterend/fail_spawn"),
                        true
                );
            }
            return ItemInteractionResult.FAIL;
        } else if (!world.isClientSide) {
            ServerPlayer serverPlayerEntity = (ServerPlayer) player;
            serverPlayerEntity.setRespawnPosition(world.dimension(), pos, 0.0F, false, false);
            serverPlayerEntity.displayClientMessage(Component.translatable("message.betterend.betterend/set_spawn"), true);
            double px = pos.getX() + 0.5;
            double py = pos.getY() + 0.5;
            double pz = pos.getZ() + 0.5;
            var particle = new net.minecraft.core.particles.ItemParticleOption(net.minecraft.core.particles.ParticleTypes.ITEM,new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(net.minecraft.resources.ResourceLocation.parse("betterend:betterend/basic/amber_gem"))));
            if (world instanceof ServerLevel) {
                double py1 = py;
                double py2 = py - 0.2;
                if (state.getValue(SHAPE) == TripleShape.BOTTOM) {
                    py1 += 1;
                    py2 += 2;
                } else if (state.getValue(SHAPE) == TripleShape.MIDDLE) {
                    py1 += 0;
                    py2 += 1;
                } else {
                    py1 -= 2;
                }
                ((ServerLevel) world).sendParticles(particle, px, py1, pz, 20, 0.14, 0.5, 0.14, 0.1);
                ((ServerLevel) world).sendParticles(particle, px, py2, pz, 20, 0.14, 0.3, 0.14, 0.1);
            }
            world.playSound(null, px, py, pz, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 1F, 1F);
            if (!player.isCreative()) {
                itemStack.shrink(6);
            }
        }
        return player.isCreative()
                ? ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION
                : ItemInteractionResult.sidedSuccess(world.isClientSide);
    }
}
