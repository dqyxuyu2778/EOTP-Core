package dev.eotp.core.fusion;

import com.lowdragmc.lowdraglib2.gui.factory.BlockUIMenuType;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.eotp.core.EOTPCore;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.*;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** A core is untyped. Only the injector and the individual recipe ingredients carry a type. */
public final class FusionMachines {
    private FusionMachines() {}
    public static final DeferredBlock<Core> CORE = EOTPCore.BLOCKS.register("fusion_core", () -> new Core(props()));
    private static final List<DeferredBlock<Emitter>> INJECTORS = new java.util.ArrayList<>();
    public static final DeferredItem<BlockItem> CORE_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(CORE);
    public static final DeferredItem<Item> LIGHT_SOUL_INGOT = EOTPCore.ITEMS.registerSimpleItem("light_soul_ingot");
    public static final DeferredBlock<Block> LIGHT_SOUL_BLOCK = EOTPCore.BLOCKS.register("light_soul_block",
            () -> new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)));
    public static final DeferredItem<BlockItem> LIGHT_SOUL_BLOCK_ITEM = EOTPCore.ITEMS.registerSimpleBlockItem(LIGHT_SOUL_BLOCK);
    public static final DeferredItem<Item> QUEEN_SHARD = EOTPCore.ITEMS.registerSimpleItem("queen_shard");
    public static final Supplier<BlockEntityType<FusionCore>> CORES = EOTPCore.ENTITIES.register("fusion_core",
            () -> BlockEntityType.Builder.of(FusionCore::new, CORE.get()).build(null));
    public static final Supplier<BlockEntityType<FusionInjector>> EMITTERS = EOTPCore.ENTITIES.register("aurora_injector",
            // The original block entity id stays valid for all old saves.
            () -> BlockEntityType.Builder.of(FusionInjector::new, INJECTORS.stream().map(Supplier::get)
                    .toArray(Block[]::new)).build(null));
    public static void display(net.minecraft.world.item.CreativeModeTab.Output out) {
        INJECTORS.forEach(injector -> out.accept(injector.get()));
        out.accept(LIGHT_SOUL_INGOT.get());
        out.accept(LIGHT_SOUL_BLOCK_ITEM.get());
    }
    private static BlockBehaviour.Properties props() {
        return BlockBehaviour.Properties.of().noOcclusion().requiresCorrectToolForDrops().strength(4f, 8f)
                .sound(SoundType.METAL).lightLevel(s -> 4)
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK);
    }
    public static void register(IEventBus bus) {
        FusionRecipe.register(bus);
        bus.addListener((net.neoforged.neoforge.registries.NewRegistryEvent event) -> {
            INJECTORS.addAll(FusionTypes.registerBlocks(FusionTypes.freeze(), EOTPCore.BLOCKS, EOTPCore.ITEMS, FusionMachines::props));
        });
        bus.addListener(FusionPack::add);
        bus.addListener((RegisterCapabilitiesEvent e) -> {
            e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CORES.get(), (be, dir) -> be.automation);
            e.registerBlockEntity(Capabilities.ItemHandler.BLOCK, EMITTERS.get(), (be, dir) -> be.items);
            e.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, EMITTERS.get(), (be, dir) -> be);
        });
    }

    public static final class Core extends FusionSignalBlock implements BlockUIMenuType.BlockUI {
        private static final MapCodec<Core> CODEC = simpleCodec(Core::new);
        Core(Properties properties) { super(properties); }
        @Override protected MapCodec<? extends Block> codec() { return CODEC; }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FusionCore(pos, state); }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            if (level.isClientSide || type != CORES.get()) return null;
            return (world, pos, block, tile) -> ((FusionCore) tile).serverTick();
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player p, BlockHitResult hit) {
            if (p instanceof ServerPlayer player && level.getBlockEntity(pos) instanceof FusionCore core) {
                core.refresh();
                BlockUIMenuType.openUI(player, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        @Override public boolean stillValid(BlockUIMenuType.BlockUIHolder holder) {
            return holder.player.level().isLoaded(holder.pos)
                    && holder.player.level().getBlockState(holder.pos).is(this)
                    && holder.player.distanceToSqr(Vec3.atCenterOf(holder.pos)) <= 64;
        }
        @Override public ModularUI createUI(BlockUIMenuType.BlockUIHolder holder) {
            return FusionScreen.open(holder);
        }
        @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
            if (!level.isClientSide && !state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof FusionCore core) {
                core.destroy();
            }
            super.onRemove(state, level, pos, next, moving);
        }
    }

    public static final class Emitter extends BaseEntityBlock {
        private static final MapCodec<Emitter> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                propertiesCodec(),
                ResourceLocation.CODEC.optionalFieldOf("injector", FusionRecipe.AURORA).forGetter(e -> e.type)
        ).apply(i, Emitter::new));
        final ResourceLocation type;
        Emitter(Properties properties, ResourceLocation type) {
            super(properties);
            this.type = type;
            registerDefaultState(stateDefinition.any().setValue(BlockStateProperties.FACING, Direction.UP));
        }
        @Override public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(stack, context, lines, flag);
            lines.add(FusionTypes.supportedTypes(type));
        }
        @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.FACING); }
        @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
        @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(BlockStateProperties.FACING, ctx.getClickedFace());
        }
        @Override protected BlockState rotate(BlockState s, Rotation rotation) {
            return s.setValue(BlockStateProperties.FACING, rotation.rotate(s.getValue(BlockStateProperties.FACING)));
        }
        @Override protected BlockState mirror(BlockState s, Mirror mirror) {
            return s.rotate(mirror.getRotation(s.getValue(BlockStateProperties.FACING)));
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext context) {
            return switch(s.getValue(BlockStateProperties.FACING)) {
                case UP -> box(1, 0, 1, 15, 12, 15);
                case DOWN -> box(1, 4, 1, 15, 16, 15);
                case NORTH -> box(1, 1, 4, 15, 15, 16);
                case SOUTH -> box(1, 1, 0, 15, 15, 12);
                case WEST -> box(4, 1, 1, 16, 15, 15);
                case EAST -> box(0, 1, 1, 12, 15, 15);
            };
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FusionInjector(pos,state); }
        @Override protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level world, BlockPos pos,
                                                            Player player, InteractionHand hand, BlockHitResult hit) {
            if (held.isEmpty()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            if (!world.isClientSide && world.getBlockEntity(pos) instanceof FusionInjector injector
                    && injector.items.insertItem(0, held.copyWithCount(1), false).isEmpty()) {
                held.consume(1, player);
            }
            return ItemInteractionResult.sidedSuccess(world.isClientSide);
        }
        @Override protected InteractionResult useWithoutItem(BlockState state, Level world, BlockPos pos,
                                                             Player player, BlockHitResult hit) {
            if (!world.isClientSide && world.getBlockEntity(pos) instanceof FusionInjector injector) {
                var item = injector.items.extractItem(0, Integer.MAX_VALUE, false);
                if (!item.isEmpty() && !player.addItem(item)) player.drop(item, false);
            }
            return InteractionResult.sidedSuccess(world.isClientSide);
        }
        @Override protected void onRemove(BlockState state, Level world, BlockPos pos, BlockState next, boolean moving) {
            if (!world.isClientSide && !state.is(next.getBlock()) && world.getBlockEntity(pos) instanceof FusionInjector injector) {
                injector.destroy();
            }
            super.onRemove(state, world, pos, next, moving);
        }
    }
}
