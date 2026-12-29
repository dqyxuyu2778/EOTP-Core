package dev.eotp.core.compat.largejar;

import com.hollingsworth.arsnouveau.setup.registry.BlockRegistry;
import com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry;
import dev.eotp.core.EOTPCore;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import java.util.function.Supplier;

public final class LargeJar {
    public static final int CAPACITY = 10_000 * 1024;
    static final int COUNT = 36, CENTER = 4;
    public static final DeferredBlock<JarPartBlock> BLOCK = EOTPCore.BLOCKS.register("large_source_jar",
            () -> new JarPartBlock(Block.Properties.of().requiresCorrectToolForDrops().strength(3).noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final Supplier<BlockItem> ITEM = EOTPCore.ITEMS.register("large_source_jar", JarItem::new);
    static final Supplier<BlockEntityType<JarController>> CONTROLLER = EOTPCore.ENTITIES.register("large_source_jar",
            () -> BlockEntityType.Builder.of(JarController::new, BLOCK.get()).build(null));
    static final Supplier<BlockEntityType<JarPart>> PART = EOTPCore.ENTITIES.register("large_source_jar_part",
            () -> BlockEntityType.Builder.of(JarPart::new, BLOCK.get()).build(null));
    private static final ThreadLocal<Set<GlobalPos>> CHANGING = ThreadLocal.withInitial(HashSet::new);
    public static void register(IEventBus bus) {
        RetainedCore.register();
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) event.accept(ITEM.get());
        });
        bus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, CONTROLLER.get(), (be, side) -> be.getSourceStorage());
            event.registerBlockEntity(CapabilityRegistry.SOURCE_CAPABILITY, PART.get(), (be, side) -> be.sourcePort());
        });
        if (net.neoforged.fml.ModList.get().isLoaded("immersiveengineering")) ZaniteHammer.register(bus);
    }

    public static BlockPos offset(int i) { return new BlockPos(i % 3 - 1, i / 9, i / 3 % 3 - 1); }
    public static BlockState formedPart(int index) {
        return BLOCK.get().defaultBlockState().setValue(JarPartBlock.INDEX, index);
    }
    public static BlockState example(int i) {
        return (i < 27 ? BlockRegistry.SOURCE_GEM_BLOCK.get() : Blocks.OAK_PLANKS).defaultBlockState();
    }
    private static boolean material(BlockState state, int i) {
        if (i==CENTER && state.is(RetainedCore.BLOCK.get())) return true;
        return !state.hasBlockEntity() && (i < 27 ? state.is(BlockRegistry.SOURCE_GEM_BLOCK.get()) : state.is(BlockTags.PLANKS));
    }
    static BlockPos find(UseOnContext ctx) {
        var level = ctx.getLevel();
        var hit = ctx.getClickedPos();
        var clicked = level.getBlockState(hit);
        for (int i = 0; i < COUNT; i++) {
            if (!material(clicked, i)) continue;
            var base = hit.subtract(offset(i));
            if (!level.hasChunksAt(base.offset(-1,0,-1), base.offset(1,3,1))) continue;
            boolean valid = true;
            for (int n = 0; n < COUNT && valid; n++) {
                var pos = base.offset(offset(n));
                valid = !level.isOutsideBuildHeight(pos) && level.getWorldBorder().isWithinBounds(pos)
                        && material(level.getBlockState(pos), n);
            }
            if (valid) return base;
        }
        return null;
    }
    static boolean form(ServerLevel level, BlockPos base, UseOnContext ctx) {
        return assemble(level, base, ctx, false);
    }

    private static final class JarItem extends BlockItem {
        JarItem() { super(BLOCK.get(), new Item.Properties().stacksTo(1)); }

        @Override public InteractionResult place(BlockPlaceContext context) {
            // The server commits all 36 cells together; never predict just the center on the client.
            if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
            return super.place(context);
        }

        @Override protected boolean placeBlock(BlockPlaceContext context, BlockState state) {
            return assemble((ServerLevel) context.getLevel(), context.getClickedPos(), context, true);
        }
    }

    private static boolean assemble(ServerLevel level, BlockPos base, UseOnContext ctx, boolean fromItem) {
        if (!level.hasChunksAt(base.offset(-1,0,-1), base.offset(1,3,1))) return false;
        Player player = ctx.getPlayer();
        if (player == null) return false;
        var old = new ArrayList<BlockState>(COUNT);
        for (int i = 0; i < COUNT; i++) {
            var pos = base.offset(offset(i));
            if (level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)
                    || !level.mayInteract(player,pos)
                    || !player.mayUseItemAt(pos,ctx.getClickedFace(),ctx.getItemInHand())) return false;
            var state = level.getBlockState(pos);
            if (fromItem) {
                if (!state.canBeReplaced() || state.hasBlockEntity() || !state.getFluidState().isEmpty()
                        || !level.isUnobstructed(BLOCK.get().defaultBlockState(),pos,CollisionContext.of(player))) return false;
            } else if (!material(state,i)) return false;
            old.add(state);
        }
        var key = GlobalPos.of(level.dimension(),base);
        if (!CHANGING.get().add(key)) return false;
        int retained = level.getBlockEntity(base) instanceof RetainedCore.Stored core ? core.amount : 0;
        var retainedKind=level.getBlockEntity(base) instanceof RetainedCore.Stored core ? core.kind : null;
        int placed = 0;
        boolean complete = false;
        try {
            for (int i = 0; i < COUNT; i++) {
                var pos = base.offset(offset(i));
                if (!level.setBlock(pos, formedPart(i), Block.UPDATE_CLIENTS)) return false;
                placed++;
                if (level.getBlockEntity(pos) instanceof JarPart part) part.remember(fromItem ? example(i) : old.get(i));
                else if (!(level.getBlockEntity(pos) instanceof JarController)) return false;
            }
            if (retained>0) ((JarController)level.getBlockEntity(base)).restore(retainedKind,retained);
            complete = true;
        } finally {
            try {
                if (!complete) for (int i = placed-1; i >= 0; i--) level.setBlock(base.offset(offset(i)), old.get(i), Block.UPDATE_CLIENTS);
                if (!complete && retained>0 && level.getBlockEntity(base) instanceof RetainedCore.Stored core) core.remember(retainedKind,retained);
                for (int i = 0; i < placed; i++) {
                    var pos = base.offset(offset(i));
                    level.updateNeighborsAt(pos,level.getBlockState(pos).getBlock());
                }
            } finally { CHANGING.get().remove(key); }
        }
        return true;
    }
    static void dismantle(ServerLevel level, BlockPos broken, int index) {
        var base = broken.subtract(offset(index));
        var key = GlobalPos.of(level.dimension(),base);
        if (!CHANGING.get().add(key)) return;
        try {
            for (int i = 0; i < COUNT; i++) {
                if (i == index) continue;
                var pos = base.offset(offset(i));
                var state = level.getBlockState(pos);
                if (state.is(BLOCK.get()) && state.getValue(JarPartBlock.INDEX)==i) {
                    var be=level.getBlockEntity(pos);
                    if (i==CENTER && be instanceof JarController jar && jar.stored()>0) {
                        int amount=jar.stored();
                        var kind=jar.tank().kind();
                        level.setBlockAndUpdate(pos,RetainedCore.BLOCK.get().defaultBlockState());
                        if (level.getBlockEntity(pos) instanceof RetainedCore.Stored core) core.remember(kind,amount);
                    } else {
                        level.setBlockAndUpdate(pos,original(be,i));
                    }
                }
            }
        } finally { CHANGING.get().remove(key); }
    }
    static BlockState original(net.minecraft.world.level.block.entity.BlockEntity be, int i) {
        return be instanceof JarPart part && part.original != null ? part.original : example(i);
    }
    private LargeJar() {}
}
