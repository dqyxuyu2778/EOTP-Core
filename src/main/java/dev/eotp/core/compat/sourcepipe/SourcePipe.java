package dev.eotp.core.compat.sourcepipe;

import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.EOTPCore;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.function.Supplier;

public final class SourcePipe extends Block implements EntityBlock {
    public static final int CAPACITY = 10_000;
    public static final int PULL = 1_000;
    private static final String ID = "source_pipe";
    private static final BooleanProperty[] FACES = {
            BlockStateProperties.DOWN, BlockStateProperties.UP, BlockStateProperties.NORTH,
            BlockStateProperties.SOUTH, BlockStateProperties.WEST, BlockStateProperties.EAST
    };
    public static final DeferredBlock<SourcePipe> BLOCK = EOTPCore.BLOCKS.register(ID, SourcePipe::new);
    public static final Supplier<BlockEntityType<SourcePipeEntity>> ENTITY = EOTPCore.ENTITIES.register(ID,
            () -> BlockEntityType.Builder.of(SourcePipeEntity::new, BLOCK.get()).build(null));

    public static void register(IEventBus bus) {
        EOTPCore.ITEMS.registerSimpleBlockItem(BLOCK);
        bus.addListener((RegisterCapabilitiesEvent event) -> event.registerBlockEntity(
                CapabilityRegistry.SOURCE_CAPABILITY, ENTITY.get(), SourcePipeEntity::capability));
    }

    private SourcePipe() {
        super(Properties.of().strength(1.5f, 5).noOcclusion().dynamicShape().pushReaction(PushReaction.BLOCK));
        registerDefaultState(withMask(defaultBlockState(), 0));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACES);
    }

    static boolean connected(BlockState state, Direction side) {
        return state.getValue(FACES[side.ordinal()]);
    }

    static int mask(BlockState state) {
        int mask = 0;
        for (int i = 0; i < FACES.length; i++) if (state.getValue(FACES[i])) mask |= 1 << i;
        return mask;
    }

    static BlockState withMask(BlockState state, int mask) {
        for (int i = 0; i < FACES.length; i++) {
            boolean on = (mask & (1 << i)) != 0;
            if (state.getValue(FACES[i]) != on) state = state.setValue(FACES[i], on);
        }
        return state;
    }

    private static VoxelShape shape(BlockState state, BlockGetter world, BlockPos pos) {
        int mask = mask(state);
        if (mask != 0 && world.getBlockEntity(pos) instanceof SourcePipeEntity pipe) {
            return PipeShapes.forKey(pipe.appearance(mask));
        }
        return PipeShapes.ALL[mask];
    }
    @Override protected VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return shape(state, world, pos);
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext ctx) {
        return shape(state, world, pos);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new SourcePipeEntity(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level world, BlockState state, BlockEntityType<T> type) {
        if (world.isClientSide || type != ENTITY.get()) return null;
        return (level, pos, block, entity) -> ((SourcePipeEntity) entity).serverTick();
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof SourcePipeEntity pipe) {
            Direction side = PipeShapes.hitSide(hit.getLocation().subtract(Vec3.atCenterOf(pos)), hit.getDirection());
            pipe.inspect(player, side, player.isShiftKeyDown() && player.mayBuild());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
