package dev.eotp.core.integration.voidschool;

import java.util.function.BooleanSupplier;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.level.BlockEvent;

/** One exact block, at the direct contact point only. No item spawning and no tag-wide replacement. */
final class NebulaFlareConversion {
    static final ResourceLocation INPUT = ResourceLocation.parse("eternal_starlight:grimstone");
    static final ResourceLocation OUTPUT = ResourceLocation.parse("kubejs:nebula_fragment_stone");
    private static final int QUIET = Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
    private NebulaFlareConversion() {}

    @EventBusSubscriber(modid = "eotp_core")
    public static final class Setup {
        private Setup() {}

        @SubscribeEvent
        public static void setup(FMLCommonSetupEvent event) {
            if (ModList.get().isLoaded("lychee")) event.enqueueWork(NebulaFlareContact::register);
        }
    }

    static boolean loaded(ServerLevel world, net.minecraft.core.BlockPos pos) {
        return world.getChunkSource().hasChunk(pos.getX() >> 4, pos.getZ() >> 4);
    }

    static boolean matches(BlockState before) {
        return !before.isAir() && !before.hasBlockEntity() && before.getFluidState().isEmpty()
                && INPUT.equals(BuiltInRegistries.BLOCK.getKey(before.getBlock()));
    }

    static boolean convert(ServerLevel world, ServerPlayer actor, BlockHitResult hit) {
        var pos = hit.getBlockPos();
        if (actor.level() != world || !actor.isAlive() || actor.isSpectator() || !actor.mayBuild()
                || world.isOutsideBuildHeight(pos) || !world.getWorldBorder().isWithinBounds(pos)
                || !loaded(world, pos) || !loaded(world, pos.relative(hit.getDirection().getOpposite()))
                || !world.mayInteract(actor, pos)
                || world.captureBlockSnapshots || world.restoringBlockSnapshots) return false;

        var before = world.getBlockState(pos);
        if (!matches(before) || before.getDestroySpeed(world, pos) < 0
                || !actor.mayUseItemAt(pos, hit.getDirection(), actor.getMainHandItem())) return false;
        // A missing, rejected or disabled recipe must not fall through to the no-Lychee path.
        if (ModList.get().isLoaded("lychee"))
            return NebulaFlareContact.process(world, pos, output -> place(world, actor, hit, before, output));
        return place(world, actor, hit, before, OUTPUT);
    }

    private static boolean place(ServerLevel world, ServerPlayer actor, BlockHitResult hit,
                                 BlockState before, ResourceLocation output) {
        var pos = hit.getBlockPos();
        if (world.getBlockState(pos) != before) return false;
        // The KubeJS block belongs to the pack. Its absence must leave the world untouched.
        var result = BuiltInRegistries.BLOCK.getOptional(output).orElse(null);
        if (result == null || result == before.getBlock()) return false;
        var after = result.defaultBlockState();
        if (after.isAir() || after.hasBlockEntity() || !after.getFluidState().isEmpty()
                || !after.canSurvive(world, pos)) return false;

        // Both hooks receive the actual caster, including the per-port FakePlayer used by MMCR Extra.
        if (NeoForge.EVENT_BUS.post(new BlockEvent.BreakEvent(world, pos, before, actor)).isCanceled()
                || world.getBlockState(pos) != before) return false;
        var snapshot = BlockSnapshot.create(world.dimension(), world, pos);
        if (!world.setBlock(pos, after, QUIET)) return false;
        boolean accepted = authorize(
                () -> !EventHooks.onBlockPlace(actor, snapshot, hit.getDirection()),
                () -> world.getBlockState(pos) == after,
                () -> snapshot.restore(QUIET));
        if (!accepted) return false;
        world.sendBlockUpdated(pos, before, after, Block.UPDATE_CLIENTS);
        world.updateNeighborsAt(pos, after.getBlock());
        world.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(actor, after));
        return true;
    }

    // NeoForge's place event reads the live replacement. Restore only our own write, even if a
    // listener throws. An intervening listener's replacement must never be overwritten.
    static boolean authorize(BooleanSupplier allowed, BooleanSupplier unchanged, Runnable restore) {
        boolean accepted = false;
        try {
            accepted = allowed.getAsBoolean() && unchanged.getAsBoolean();
            return accepted;
        } finally {
            if (!accepted && unchanged.getAsBoolean()) restore.run();
        }
    }
}
